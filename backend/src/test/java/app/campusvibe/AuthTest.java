package app.campusvibe;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(properties = {"DB_URL=unused","DB_USER=unused","DB_PASSWORD=unused","JWT_SECRET=test-only-secret-not-for-production-000"})
@AutoConfigureMockMvc
@Testcontainers
class AuthTest {
  @Container @ServiceConnection static PostgreSQLContainer db = new PostgreSQLContainer("postgres:16");
  @Autowired MockMvc mvc; @Autowired JdbcClient jdbc; @MockitoBean JavaMailSender mail;
  ResultActions send(String path, String json, Cookie... cookies) throws Exception {
    var request = post("/api/v1/auth/" + path).with(csrf()).contentType("application/json").content(json);
    if (cookies.length > 0) request.cookie(cookies);
    return mvc.perform(request);
  }
  @Test void signUpVerifyLoginAndRotate() throws Exception {
    jdbc.sql("INSERT INTO colleges(name,email_domains) VALUES('Test College','{test.edu}')").update();
    send("register", """
      {"fullName":"Asha","email":"asha@test.edu","username":"asha","password":"long-password-1","course":"CS","studyYear":2,"adult":true}""").andExpect(status().isAccepted());
    var sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
    verify(mail).send(sent.capture());
    String token = sent.getValue().getText().split("#")[1].split("\n")[0];
    String login = """
      {"email":"asha@test.edu","password":"long-password-1"}""";
    send("login", login).andExpect(status().isUnauthorized());
    send("verify", "{\"token\":\"" + token + "\",\"password\":\"long-password-1\"}").andExpect(status().isNoContent());
    Cookie first = send("login", login).andExpect(status().isOk()).andReturn().getResponse().getCookie("refresh");
    Cookie second = send("refresh", "{}", first).andExpect(status().isOk()).andReturn().getResponse().getCookie("refresh");
    send("refresh", "{}", first).andExpect(status().isUnauthorized());
    send("refresh", "{}", second).andExpect(status().isUnauthorized());
  }
}
