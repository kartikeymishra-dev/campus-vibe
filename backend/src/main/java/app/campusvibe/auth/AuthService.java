package app.campusvibe.auth;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
  record Account(long id, String passwordHash, String status, String role) {}
  record Owner(long userId, UUID familyId) {}
  record Session(String accessToken, String refreshToken) {}
  private final JdbcClient db; private final PasswordEncoder passwords; private final JwtEncoder jwt;
  private final JavaMailSender mail; private final String origin, from, dummyHash;
  private final Map<String, Integer> attempts = new ConcurrentHashMap<>();
  private long minute;

  AuthService(JdbcClient db, PasswordEncoder passwords, JwtEncoder jwt, JavaMailSender mail,
      @Value("${app.cors-origin}") String origin, @Value("${app.mail-from}") String from) {
    this.db = db; this.passwords = passwords; this.jwt = jwt; this.mail = mail;
    this.origin = origin; this.from = from; this.dummyHash = passwords.encode("dummy-password");
  }
  static ResponseStatusException error(HttpStatus s, String m) { return new ResponseStatusException(s, m); }

  private synchronized void limit(String key) {
    long now = System.currentTimeMillis() / 60000;
    if (now != minute) { minute = now; attempts.clear(); }
    if (attempts.merge(key, 1, Integer::sum) > 5) throw error(HttpStatus.TOO_MANY_REQUESTS, "Too many attempts. Wait a minute.");
  }
  @Transactional
  void register(AuthController.Register r) {
    String email = r.email().trim().toLowerCase(Locale.ROOT);
    limit("register:" + email);
    if (r.password().getBytes(StandardCharsets.UTF_8).length > 72) throw error(HttpStatus.BAD_REQUEST, "Password is too long");
    db.sql("DELETE FROM users WHERE lower(email)=? AND status='PENDING'").param(email).update();
    if (db.sql("SELECT count(*) FROM users WHERE lower(email)=?").param(email).query(Long.class).single() > 0) {
      throw error(HttpStatus.CONFLICT, "An account with this email already exists");
    }
    long college = resolveCollegeId(email);
    long id = db.sql("INSERT INTO users(college_id,email,username,password_hash,age_confirmed_at) VALUES(?,?,?,?,now()) RETURNING id")
      .params(college, email, r.username(), passwords.encode(r.password())).query(Long.class).single();
    db.sql("INSERT INTO student_profiles(user_id,full_name,course,study_year) VALUES(?,?,?,?)")
      .params(id, r.fullName(), r.course(), r.studyYear()).update();
    String token = random();
    db.sql("INSERT INTO user_tokens(token_hash,user_id,purpose,expires_at) VALUES(?,?,'VERIFY',now()+interval '1 day')")
      .params(hash(token), id).update();
    var message = new SimpleMailMessage();
    message.setFrom(from); message.setTo(email); message.setSubject("Verify your Campus Vibe account");
    message.setText("Open this link within 24 hours:\n" + origin + "/verify#" + token + "\nIf you did not sign up, ignore this email.");
    try {
      mail.send(message);
    } catch (MailException e) {
      // Throwing inside @Transactional rolls back the pending user and verification token.
      throw error(HttpStatus.SERVICE_UNAVAILABLE, "Could not send verification email. Please try again.");
    }
  }
  private long resolveCollegeId(String email) {
    String domain = email.substring(email.indexOf('@') + 1);
    var matched = db.sql("""
        SELECT id FROM colleges
        WHERE EXISTS (SELECT 1 FROM unnest(email_domains) AS d WHERE lower(d) = ?)
        ORDER BY id LIMIT 1
        """).param(domain).query(Long.class).optional();
    if (matched.isPresent()) return matched.get();
    db.sql("INSERT INTO colleges(name, email_domains) VALUES ('CampusVibe', '{}') ON CONFLICT (name) DO NOTHING").update();
    return db.sql("SELECT id FROM colleges WHERE name = 'CampusVibe'").query(Long.class).single();
  }
  // The password is required so that nobody can activate an account someone else made with their email.
  @Transactional
  void verify(String token, String password) {
    limit("verify:" + token);
    var row = db.sql("SELECT u.id,u.password_hash,u.status,'STUDENT' AS role FROM user_tokens t JOIN users u ON u.id=t.user_id WHERE t.token_hash=? AND t.purpose='VERIFY' AND t.used_at IS NULL AND t.expires_at>now()")
      .param(hash(token)).query(Account.class).optional();
    if (row.isEmpty() || !passwords.matches(password, row.get().passwordHash()))
      throw error(HttpStatus.BAD_REQUEST, "Wrong password, or the link has expired");
    db.sql("UPDATE users SET status='ACTIVE' WHERE id=? AND status='PENDING'").param(row.get().id()).update();
    db.sql("UPDATE user_tokens SET used_at=now() WHERE token_hash=?").param(hash(token)).update();
  }
  @Transactional
  Session login(String email, String password) {
    String key = email.trim().toLowerCase(Locale.ROOT);
    limit("login:" + key);
    var a = db.sql("SELECT u.id,u.password_hash,u.status,r.name AS role FROM users u JOIN roles r ON r.id=u.role_id WHERE lower(u.email)=?")
      .param(key).query(Account.class).optional();
    boolean ok = passwords.matches(password, a.map(Account::passwordHash).orElse(dummyHash));
    if (!ok || a.isEmpty() || !a.get().status().equals("ACTIVE")) throw error(HttpStatus.UNAUTHORIZED, "Wrong email or password, or the account is not verified");
    return issue(a.get().id(), a.get().role(), UUID.randomUUID());
  }
  // Returns null instead of throwing so that revoking a reused token family is committed.
  @Transactional
  Session refresh(String token) {
    var owner = db.sql("UPDATE refresh_tokens SET revoked_at=now() WHERE token_hash=? AND revoked_at IS NULL AND expires_at>now() RETURNING user_id,family_id")
      .param(hash(token)).query(Owner.class).optional();
    if (owner.isEmpty()) { logout(token); return null; }
    var role = db.sql("SELECT r.name FROM users u JOIN roles r ON r.id=u.role_id WHERE u.id=? AND u.status='ACTIVE'")
      .param(owner.get().userId()).query(String.class).optional();
    return role.map(x -> issue(owner.get().userId(), x, owner.get().familyId())).orElse(null);
  }
  @Transactional
  void logout(String token) {
    db.sql("UPDATE refresh_tokens SET revoked_at=now() WHERE revoked_at IS NULL AND family_id IN (SELECT family_id FROM refresh_tokens WHERE token_hash=?)")
      .param(hash(token)).update();
  }
  private Session issue(long id, String role, UUID family) {
    String refresh = random();
    db.sql("INSERT INTO refresh_tokens(user_id,family_id,token_hash,expires_at) VALUES(?,?,?,now()+interval '14 days')")
      .params(id, family, hash(refresh)).update();
    var claims = JwtClaimsSet.builder().subject(Long.toString(id)).claim("role", role)
      .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(900)).build();
    var header = JwsHeader.with(MacAlgorithm.HS256).build();
    return new Session(jwt.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(), refresh);
  }
  private static String random() {
    byte[] b = new byte[32]; new SecureRandom().nextBytes(b);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
  }
  private static String hash(String s) {
    try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8))); }
    catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
  }
}
