package app.campusvibe.user;
import jakarta.persistence.*;
@Entity @Table(name = "colleges")
public class College {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
  private String name;
  private String[] emailDomains;
  public Long getId() { return id; }
  public String getName() { return name; }
  public String[] getEmailDomains() { return emailDomains.clone(); }
}
