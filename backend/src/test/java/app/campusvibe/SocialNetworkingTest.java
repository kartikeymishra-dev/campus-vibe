package app.campusvibe;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(properties = {
    "DB_URL=unused",
    "DB_USER=unused",
    "DB_PASSWORD=unused",
    "JWT_SECRET=test-only-secret-not-for-production-000"
})
@AutoConfigureMockMvc
@Testcontainers
class SocialNetworkingTest {
  @Container @ServiceConnection static PostgreSQLContainer db = new PostgreSQLContainer("postgres:16");

  @Autowired MockMvc mvc;
  @Autowired JdbcClient jdbc;

  long collegeA;
  long collegeB;
  long ashaId;
  long raviId;
  long mayaId;
  long outsiderId;
  long blockedId;

  @BeforeEach
  void setUp() {
    jdbc.sql("TRUNCATE blocks, follows, comment_likes, comments, saved_posts, likes, poll_votes, poll_options, post_images, posts, user_tokens, refresh_tokens, student_profiles, users, colleges RESTART IDENTITY CASCADE").update();
    collegeA = insertCollege("Alpha College", "{alpha.edu}");
    collegeB = insertCollege("Beta College", "{beta.edu}");

    ashaId = insertUser(collegeA, "asha@alpha.edu", "asha", "Asha Verma", "CS", 2, "COLLEGE", "ACTIVE");
    raviId = insertUser(collegeA, "ravi@alpha.edu", "ravi", "Ravi Kumar", "ECE", 3, "COLLEGE", "ACTIVE");
    mayaId = insertUser(collegeA, "maya@alpha.edu", "maya", "Maya Singh", "Math", 1, "PRIVATE", "ACTIVE");
    outsiderId = insertUser(collegeB, "leo@beta.edu", "leo", "Leo Roy", "CS", 4, "COLLEGE", "ACTIVE");
    blockedId = insertUser(collegeA, "zoe@alpha.edu", "zoe", "Zoe Patel", "Bio", 2, "COLLEGE", "ACTIVE");
    insertUser(collegeA, "pending@alpha.edu", "pendy", "Pending User", "CS", 1, "COLLEGE", "PENDING");

    jdbc.sql("INSERT INTO blocks(blocker_id, blocked_id, kind) VALUES (?, ?, 'BLOCK')")
        .params(ashaId, blockedId).update();
  }

  private RequestPostProcessor asUser(long userId) {
    return jwt().jwt(j -> j.subject(Long.toString(userId)).claim("role", "STUDENT"));
  }

  private long insertCollege(String name, String domains) {
    return jdbc.sql("INSERT INTO colleges(name, email_domains) VALUES (?, ?::text[]) RETURNING id")
        .params(name, domains).query(Long.class).single();
  }

  private long insertUser(
      long collegeId, String email, String username, String fullName,
      String course, int year, String visibility, String status) {
    long id = jdbc.sql("""
        INSERT INTO users(college_id, email, username, password_hash, age_confirmed_at, status)
        VALUES (?, ?, ?, 'hashed-pw-never-exposed', now(), ?)
        RETURNING id
        """)
        .params(collegeId, email, username, status).query(Long.class).single();
    jdbc.sql("""
        INSERT INTO student_profiles(user_id, full_name, course, study_year, bio, visibility)
        VALUES (?, ?, ?, ?, ?, ?)
        """)
        .params(id, fullName, course, year, "Bio of " + fullName, visibility).update();
    return id;
  }

  private long insertPost(long authorId, String type, String body, boolean deleted) {
    return jdbc.sql("""
        INSERT INTO posts(author_id, type, body, deleted_at)
        VALUES (?, ?, ?, CASE WHEN ? THEN now() ELSE NULL END)
        RETURNING id
        """)
        .params(authorId, type, body, deleted).query(Long.class).single();
  }

  @Test
  void endpointsRequireAuthentication() throws Exception {
    mvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized());
    mvc.perform(get("/api/v1/users/search")).andExpect(status().isUnauthorized());
    mvc.perform(get("/api/v1/users/ravi")).andExpect(status().isUnauthorized());
    mvc.perform(get("/api/v1/users/ravi/posts")).andExpect(status().isUnauthorized());
    mvc.perform(get("/api/v1/users/ravi/followers")).andExpect(status().isUnauthorized());
    mvc.perform(get("/api/v1/users/ravi/following")).andExpect(status().isUnauthorized());
    mvc.perform(post("/api/v1/users/ravi/follow").with(csrf())).andExpect(status().isUnauthorized());
    mvc.perform(delete("/api/v1/users/ravi/follow").with(csrf())).andExpect(status().isUnauthorized());
  }

  @Test
  void searchFiltersByNameOrUsernameAndExcludesPrivateData() throws Exception {
    mvc.perform(get("/api/v1/users/search").param("q", "rav").with(asUser(ashaId)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total", is(1)))
        .andExpect(jsonPath("$.items", hasSize(1)))
        .andExpect(jsonPath("$.items[0].username", is("ravi")))
        .andExpect(jsonPath("$.items[0].fullName", is("Ravi Kumar")))
        .andExpect(jsonPath("$.items[0].email").doesNotExist())
        .andExpect(jsonPath("$.items[0].passwordHash").doesNotExist())
        .andExpect(jsonPath("$.items[0].password_hash").doesNotExist());

    // Blank query returns active same-college non-blocked users (asha, maya, ravi)
    mvc.perform(get("/api/v1/users/search").param("page", "0").param("size", "2").with(asUser(ashaId)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total", is(3)))
        .andExpect(jsonPath("$.items", hasSize(2)))
        .andExpect(jsonPath("$.hasNext", is(true)));

    // Percent wildcard is escaped so it does not match every user
    mvc.perform(get("/api/v1/users/search").param("q", "%").with(asUser(ashaId)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total", is(0)));
  }

  @Test
  void followUnfollowPreventsSelfAndDuplicatesAndUpdatesCounts() throws Exception {
    // Cannot follow self
    mvc.perform(post("/api/v1/users/asha/follow").with(asUser(ashaId)).with(csrf()))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail", is("You cannot follow yourself")));

    // Follow Ravi
    mvc.perform(post("/api/v1/users/ravi/follow").with(asUser(ashaId)).with(csrf()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.username", is("ravi")))
        .andExpect(jsonPath("$.isFollowing", is(true)))
        .andExpect(jsonPath("$.followerCount", is(1)));

    // Duplicate follow rejected with 409 Conflict
    mvc.perform(post("/api/v1/users/ravi/follow").with(asUser(ashaId)).with(csrf()))
        .andExpect(status().isConflict());

    long followRows = jdbc.sql("SELECT count(*) FROM follows WHERE follower_id = ? AND followee_id = ?")
        .params(ashaId, raviId).query(Long.class).single();
    org.junit.jupiter.api.Assertions.assertEquals(1L, followRows);

    // Followers & following lists reflect the relationship
    mvc.perform(get("/api/v1/users/ravi/followers").with(asUser(ashaId)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total", is(1)))
        .andExpect(jsonPath("$.items[0].username", is("asha")))
        .andExpect(jsonPath("$.items[0].isSelf", is(true)));

    mvc.perform(get("/api/v1/users/asha/following").with(asUser(ashaId)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total", is(1)))
        .andExpect(jsonPath("$.items[0].username", is("ravi")))
        .andExpect(jsonPath("$.items[0].isFollowing", is(true)));

    // Unfollow Ravi
    mvc.perform(delete("/api/v1/users/ravi/follow").with(asUser(ashaId)).with(csrf()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.isFollowing", is(false)))
        .andExpect(jsonPath("$.followerCount", is(0)));
  }

  @Test
  void profileShowsPostsCountsAndRespectsPrivacyCollegeAndBlocks() throws Exception {
    long postId = insertPost(raviId, "TEXT", "Hello campus!", false);
    insertPost(raviId, "TEXT", "Deleted draft", true);
    jdbc.sql("INSERT INTO likes(post_id, user_id) VALUES (?, ?)").params(postId, ashaId).update();
    jdbc.sql("INSERT INTO comments(post_id, author_id, body) VALUES (?, ?, 'Nice!')").params(postId, ashaId).update();
    jdbc.sql("INSERT INTO follows(follower_id, followee_id) VALUES (?, ?)").params(ashaId, raviId).update();

    mvc.perform(get("/api/v1/users/ravi").with(asUser(ashaId)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.username", is("ravi")))
        .andExpect(jsonPath("$.followerCount", is(1)))
        .andExpect(jsonPath("$.followingCount", is(0)))
        .andExpect(jsonPath("$.postCount", is(1)))
        .andExpect(jsonPath("$.isFollowing", is(true)))
        .andExpect(jsonPath("$.postsVisible", is(true)))
        .andExpect(jsonPath("$.email").doesNotExist())
        .andExpect(jsonPath("$.passwordHash").doesNotExist());

    mvc.perform(get("/api/v1/users/ravi/posts").with(asUser(ashaId)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total", is(1)))
        .andExpect(jsonPath("$.items[0].body", is("Hello campus!")))
        .andExpect(jsonPath("$.items[0].likeCount", is(1)))
        .andExpect(jsonPath("$.items[0].commentCount", is(1)));

    // Private profile hides posts from other users, visible to self
    insertPost(mayaId, "TEXT", "Private note", false);
    mvc.perform(get("/api/v1/users/maya").with(asUser(ashaId)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.postsVisible", is(false)))
        .andExpect(jsonPath("$.postCount", is(0)));
    mvc.perform(get("/api/v1/users/maya/posts").with(asUser(ashaId)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total", is(0)))
        .andExpect(jsonPath("$.items", hasSize(0)));
    mvc.perform(get("/api/v1/users/me").with(asUser(mayaId)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.postsVisible", is(true)))
        .andExpect(jsonPath("$.postCount", is(1)));

    // Cross-college and blocked users return 404
    mvc.perform(get("/api/v1/users/leo").with(asUser(ashaId))).andExpect(status().isNotFound());
    mvc.perform(post("/api/v1/users/leo/follow").with(asUser(ashaId)).with(csrf())).andExpect(status().isNotFound());
    mvc.perform(get("/api/v1/users/zoe").with(asUser(ashaId))).andExpect(status().isNotFound());
    mvc.perform(post("/api/v1/users/zoe/follow").with(asUser(ashaId)).with(csrf())).andExpect(status().isNotFound());
  }
}
