package app.campusvibe.auth;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name = "refresh_tokens")
public class RefreshToken {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
  private Long userId;
  private UUID familyId;
  private String tokenHash;
  private Instant expiresAt, revokedAt, createdAt = Instant.now();
}
