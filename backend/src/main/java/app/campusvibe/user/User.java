package app.campusvibe.user;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name = "users")
public class User {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
  private Long collegeId;
  private short roleId = 1;
  private String email, username, passwordHash, status = "PENDING";
  private Instant ageConfirmedAt, createdAt = Instant.now(), updatedAt = Instant.now();
  protected User() {}
  public User(Long collegeId, String email, String username, String passwordHash, Instant ageConfirmedAt) {
    this.collegeId = collegeId; this.email = email; this.username = username;
    this.passwordHash = passwordHash; this.ageConfirmedAt = ageConfirmedAt;
  }
  @PreUpdate void touch() { updatedAt = Instant.now(); }
  public Long getId() { return id; }
  public String getUsername() { return username; }
  public String getPasswordHash() { return passwordHash; }
  public String getStatus() { return status; }
}
