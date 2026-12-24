package app.campusvibe;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import jakarta.servlet.http.Cookie;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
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
  @BeforeEach void setUp() {
    jdbc.sql("TRUNCATE blocks, follows, comment_likes, comments, saved_posts, likes, poll_votes, poll_options, post_images, posts, user_tokens, refresh_tokens, student_profiles, users, colleges RESTART IDENTITY CASCADE").update();
  }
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
  @Test void allowsGmailAndOutlookEmailsAndRejectsDuplicatesAndInvalidFormat() throws Exception {
    send("register", """
      {"fullName":"Bad","email":"not-an-email","username":"badmail","password":"long-password-1","course":"CS","studyYear":1,"adult":true}""")
      .andExpect(status().isBadRequest());

    send("register", """
      {"fullName":"Ravi","email":"ravi@gmail.com","username":"ravi","password":"long-password-1","course":"CS","studyYear":2,"adult":true}""")
      .andExpect(status().isAccepted());
    send("register", """
      {"fullName":"Maya","email":"maya@outlook.com","username":"maya","password":"long-password-2","course":"ECE","studyYear":3,"adult":true}""")
      .andExpect(status().isAccepted());

    var sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
    verify(mail, atLeastOnce()).send(sent.capture());
    List<SimpleMailMessage> messages = sent.getAllValues();
    String raviToken = messages.get(0).getText().split("#")[1].split("\n")[0];
    String mayaToken = messages.get(1).getText().split("#")[1].split("\n")[0];

    // Email verification remains separate from format validation
    send("login", """
      {"email":"ravi@gmail.com","password":"long-password-1"}""").andExpect(status().isUnauthorized());

    send("verify", "{\"token\":\"" + raviToken + "\",\"password\":\"long-password-1\"}").andExpect(status().isNoContent());
    send("verify", "{\"token\":\"" + mayaToken + "\",\"password\":\"long-password-2\"}").andExpect(status().isNoContent());

    send("login", """
      {"email":"ravi@gmail.com","password":"long-password-1"}""").andExpect(status().isOk());
    send("login", """
      {"email":"maya@outlook.com","password":"long-password-2"}""").andExpect(status().isOk());

    // Duplicate email rejected with clear conflict error
    send("register", """
      {"fullName":"Ravi Dup","email":"RAVI@gmail.com","username":"ravi_dup","password":"long-password-3","course":"CS","studyYear":2,"adult":true}""")
      .andExpect(status().isConflict())
      .andExpect(jsonPath("$.detail", is("An account with this email already exists")));
  }
}
