package app.campusvibe;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(properties = {"DB_URL=unused","DB_USER=unused","DB_PASSWORD=unused","JWT_SECRET=test-only-secret-not-for-production-000"})
@AutoConfigureMockMvc
@Testcontainers
class FoundationTest {
  @Container @ServiceConnection static PostgreSQLContainer db = new PostgreSQLContainer("postgres:16");
  @Autowired MockMvc mvc;
  @Test void healthIsPublic() throws Exception { mvc.perform(get("/actuator/health")).andExpect(status().isOk()); }
  @Test void apiNeedsLogin() throws Exception { mvc.perform(get("/api/v1/posts")).andExpect(status().isUnauthorized()); }
}
