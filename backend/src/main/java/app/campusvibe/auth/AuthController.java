package app.campusvibe.auth;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
  record Register(@NotBlank @Size(max=80) String fullName, @Email @NotBlank @Size(max=254) String email, @Pattern(regexp="[A-Za-z0-9_]{3,20}") @NotNull String username,
    @Size(min=10, max=72) @NotNull String password, @NotBlank @Size(max=80) String course, @Min(1) @Max(6) int studyYear, @AssertTrue boolean adult) {}
  record Login(@Email @NotBlank @Size(max=254) String email, @NotBlank @Size(max=72) String password) {}
  record Verify(@NotBlank String token, @NotBlank @Size(max=72) String password) {}
  private final AuthService auth; private final boolean secure;
  AuthController(AuthService auth, @Value("${app.secure-cookie}") boolean secure) { this.auth = auth; this.secure = secure; }

  @GetMapping("/csrf") @ResponseStatus(HttpStatus.NO_CONTENT) void csrf() {}
  @PostMapping("/register") @ResponseStatus(HttpStatus.ACCEPTED) void register(@Valid @RequestBody Register r) { auth.register(r); }
  @PostMapping("/verify") @ResponseStatus(HttpStatus.NO_CONTENT) void verify(@Valid @RequestBody Verify v) { auth.verify(v.token(), v.password()); }
  @PostMapping("/login") ResponseEntity<?> login(@Valid @RequestBody Login l) { return session(auth.login(l.email(), l.password())); }
  @PostMapping("/refresh") ResponseEntity<?> refresh(@CookieValue(name="refresh", defaultValue="") String token) {
    var s = auth.refresh(token);
    if (s == null) throw AuthService.error(HttpStatus.UNAUTHORIZED, "Please log in");
    return session(s);
  }
  @PostMapping("/logout") ResponseEntity<Void> logout(@CookieValue(name="refresh", defaultValue="") String token) {
    auth.logout(token);
    return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", 0)).build();
  }
  private ResponseEntity<?> session(AuthService.Session s) {
    return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie(s.refreshToken(), 14 * 86400)).body(Map.of("accessToken", s.accessToken()));
  }
  private String cookie(String value, long age) {
    return ResponseCookie.from("refresh", value).httpOnly(true).secure(secure).sameSite("Lax").path("/api/v1/auth").maxAge(age).build().toString();
  }
}
