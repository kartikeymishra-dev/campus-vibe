package app.campusvibe.user;

import app.campusvibe.user.UserProfileDtos.UserPostItem;
import app.campusvibe.user.UserProfileDtos.UserSummary;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class UserProfileRepository {
  public record Viewer(long id, long collegeId) {}

  public record ProfileRecord(
      long id,
      String username,
      String fullName,
      String course,
      int studyYear,
      String bio,
      String avatarUrl,
      String coverUrl,
      List<String> interests,
      String visibility,
      Instant joinedAt,
      boolean isFollowing) {}

  private final JdbcClient db;

  public UserProfileRepository(JdbcClient db) {
    this.db = db;
  }

  public Optional<Viewer> findActiveViewer(long userId) {
    return db.sql("SELECT id, college_id FROM users WHERE id = :id AND status = 'ACTIVE'")
        .param("id", userId)
        .query((rs, rowNum) -> new Viewer(rs.getLong("id"), rs.getLong("college_id")))
        .optional();
  }

  public Optional<ProfileRecord> findVisibleTargetById(long targetId, long viewerId, long viewerCollegeId) {
    return db.sql("""
        SELECT u.id, u.username, p.full_name, p.course, p.study_year, p.bio,
               p.avatar_url, p.cover_url, p.interests, p.visibility, u.created_at,
               EXISTS (
                 SELECT 1 FROM follows f
                 WHERE f.follower_id = :viewerId AND f.followee_id = u.id
               ) AS is_following
        FROM users u
        JOIN student_profiles p ON p.user_id = u.id
        WHERE u.id = :targetId
          AND u.status = 'ACTIVE'
          AND (u.id = :viewerId OR (
            u.college_id = :collegeId
            AND NOT EXISTS (
              SELECT 1 FROM blocks b
              WHERE b.kind = 'BLOCK'
                AND ((b.blocker_id = :viewerId AND b.blocked_id = u.id)
                  OR (b.blocker_id = u.id AND b.blocked_id = :viewerId))
            )
          ))
        """)
        .param("targetId", targetId)
        .param("viewerId", viewerId)
        .param("collegeId", viewerCollegeId)
        .query(this::mapProfile)
        .optional();
  }

  public Optional<ProfileRecord> findVisibleTargetByUsername(String username, long viewerId, long viewerCollegeId) {
    return db.sql("""
        SELECT u.id, u.username, p.full_name, p.course, p.study_year, p.bio,
               p.avatar_url, p.cover_url, p.interests, p.visibility, u.created_at,
               EXISTS (
                 SELECT 1 FROM follows f
                 WHERE f.follower_id = :viewerId AND f.followee_id = u.id
               ) AS is_following
        FROM users u
        JOIN student_profiles p ON p.user_id = u.id
        WHERE lower(u.username) = lower(:username)
          AND u.status = 'ACTIVE'
          AND (u.id = :viewerId OR (
            u.college_id = :collegeId
            AND NOT EXISTS (
              SELECT 1 FROM blocks b
              WHERE b.kind = 'BLOCK'
                AND ((b.blocker_id = :viewerId AND b.blocked_id = u.id)
                  OR (b.blocker_id = u.id AND b.blocked_id = :viewerId))
            )
          ))
        """)
        .param("username", username)
        .param("viewerId", viewerId)
        .param("collegeId", viewerCollegeId)
        .query(this::mapProfile)
        .optional();
  }

  public List<UserSummary> searchUsers(String pattern, String prefixPattern, long viewerId, long viewerCollegeId, int limit, int offset) {
    return db.sql("""
        SELECT u.username, p.full_name, p.course, p.study_year, p.bio, p.avatar_url,
               EXISTS (
                 SELECT 1 FROM follows f
                 WHERE f.follower_id = :viewerId AND f.followee_id = u.id
               ) AS is_following,
               (u.id = :viewerId) AS is_self
        FROM users u
        JOIN student_profiles p ON p.user_id = u.id
        WHERE u.status = 'ACTIVE'
          AND u.college_id = :collegeId
          AND NOT EXISTS (
            SELECT 1 FROM blocks b
            WHERE b.kind = 'BLOCK'
              AND ((b.blocker_id = :viewerId AND b.blocked_id = u.id)
                OR (b.blocker_id = u.id AND b.blocked_id = :viewerId))
          )
          AND (lower(u.username) LIKE :pattern ESCAPE '\\'
            OR lower(p.full_name) LIKE :pattern ESCAPE '\\')
        ORDER BY
          CASE
            WHEN :prefixPattern <> '%' AND lower(u.username) LIKE :prefixPattern ESCAPE '\\' THEN 0
            WHEN :prefixPattern <> '%' AND lower(p.full_name) LIKE :prefixPattern ESCAPE '\\' THEN 1
            ELSE 2
          END,
          lower(p.full_name) ASC,
          lower(u.username) ASC
        LIMIT :limit OFFSET :offset
        """)
        .param("viewerId", viewerId)
        .param("collegeId", viewerCollegeId)
        .param("pattern", pattern)
        .param("prefixPattern", prefixPattern)
        .param("limit", limit)
        .param("offset", offset)
        .query((rs, rowNum) -> new UserSummary(
            rs.getString("username"),
            rs.getString("full_name"),
            rs.getString("course"),
            rs.getInt("study_year"),
            rs.getString("bio"),
            rs.getString("avatar_url"),
            rs.getBoolean("is_following"),
            rs.getBoolean("is_self")))
        .list();
  }

  public long countSearchUsers(String pattern, long viewerId, long viewerCollegeId) {
    return db.sql("""
        SELECT count(*)
        FROM users u
        JOIN student_profiles p ON p.user_id = u.id
        WHERE u.status = 'ACTIVE'
          AND u.college_id = :collegeId
          AND NOT EXISTS (
            SELECT 1 FROM blocks b
            WHERE b.kind = 'BLOCK'
              AND ((b.blocker_id = :viewerId AND b.blocked_id = u.id)
                OR (b.blocker_id = u.id AND b.blocked_id = :viewerId))
          )
          AND (lower(u.username) LIKE :pattern ESCAPE '\\'
            OR lower(p.full_name) LIKE :pattern ESCAPE '\\')
        """)
        .param("viewerId", viewerId)
        .param("collegeId", viewerCollegeId)
        .param("pattern", pattern)
        .query(Long.class)
        .single();
  }

  public List<UserPostItem> findUserPosts(long authorId, int limit, int offset) {
    return db.sql("""
        SELECT po.id, po.type, po.body, po.created_at,
               (SELECT count(*) FROM likes l WHERE l.post_id = po.id) AS like_count,
               (SELECT count(*) FROM comments c WHERE c.post_id = po.id AND c.deleted_at IS NULL) AS comment_count
        FROM posts po
        WHERE po.author_id = :authorId
          AND po.deleted_at IS NULL
        ORDER BY po.created_at DESC, po.id DESC
        LIMIT :limit OFFSET :offset
        """)
        .param("authorId", authorId)
        .param("limit", limit)
        .param("offset", offset)
        .query((rs, rowNum) -> new UserPostItem(
            rs.getLong("id"),
            rs.getString("type"),
            rs.getString("body"),
            rs.getTimestamp("created_at").toInstant(),
            rs.getLong("like_count"),
            rs.getLong("comment_count")))
        .list();
  }

  public long countUserPosts(long authorId) {
    return db.sql("SELECT count(*) FROM posts WHERE author_id = :authorId AND deleted_at IS NULL")
        .param("authorId", authorId)
        .query(Long.class)
        .single();
  }

  private ProfileRecord mapProfile(ResultSet rs, int rowNum) throws SQLException {
    return new ProfileRecord(
        rs.getLong("id"),
        rs.getString("username"),
        rs.getString("full_name"),
        rs.getString("course"),
        rs.getInt("study_year"),
        rs.getString("bio"),
        rs.getString("avatar_url"),
        rs.getString("cover_url"),
        readStringArray(rs.getArray("interests")),
        rs.getString("visibility"),
        rs.getTimestamp("created_at").toInstant(),
        rs.getBoolean("is_following"));
  }

  private static List<String> readStringArray(Array sqlArray) throws SQLException {
    if (sqlArray == null) {
      return List.of();
    }
    try {
      Object raw = sqlArray.getArray();
      if (raw instanceof String[] values) {
        return List.of(values);
      }
      return List.of();
    } finally {
      sqlArray.free();
    }
  }
}
