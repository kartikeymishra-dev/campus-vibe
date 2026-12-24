package app.campusvibe.post;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name = "posts")
public class Post {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
  private Long authorId;
  private String type, body;
  private Instant createdAt = Instant.now(), updatedAt = Instant.now(), deletedAt;
}
