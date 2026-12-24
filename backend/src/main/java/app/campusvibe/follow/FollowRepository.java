package app.campusvibe.follow;

import app.campusvibe.follow.FollowDtos.FollowUserItem;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class FollowRepository {
  private final JdbcClient db;

  public FollowRepository(JdbcClient db) {
    this.db = db;
  }

  public boolean exists(long followerId, long followeeId) {
    return Boolean.TRUE.equals(db.sql("""
        SELECT EXISTS (
          SELECT 1 FROM follows
          WHERE follower_id = :followerId AND followee_id = :followeeId
        )
        """)
        .param("followerId", followerId)
        .param("followeeId", followeeId)
        .query(Boolean.class)
        .single());
  }

  public int insert(long followerId, long followeeId) {
    return db.sql("INSERT INTO follows(follower_id, followee_id) VALUES (:followerId, :followeeId)")
        .param("followerId", followerId)
        .param("followeeId", followeeId)
        .update();
  }

  public int delete(long followerId, long followeeId) {
    return db.sql("DELETE FROM follows WHERE follower_id = :followerId AND followee_id = :followeeId")
        .param("followerId", followerId)
        .param("followeeId", followeeId)
        .update();
  }

  public long countVisibleFollowers(long targetId, long viewerId, long viewerCollegeId) {
    return db.sql("""
        SELECT count(*)
        FROM follows f
        JOIN users u ON u.id = f.follower_id
        WHERE f.followee_id = :targetId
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
        .query(Long.class)
        .single();
  }

  public long countVisibleFollowing(long targetId, long viewerId, long viewerCollegeId) {
    return db.sql("""
        SELECT count(*)
        FROM follows f
        JOIN users u ON u.id = f.followee_id
        WHERE f.follower_id = :targetId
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
        .query(Long.class)
        .single();
  }

  public List<FollowUserItem> findVisibleFollowers(long targetId, long viewerId, long viewerCollegeId, int limit, int offset) {
    return db.sql("""
        SELECT u.username, p.full_name, p.course, p.study_year, p.avatar_url,
               EXISTS (
                 SELECT 1 FROM follows vf
                 WHERE vf.follower_id = :viewerId AND vf.followee_id = u.id
               ) AS is_following,
               (u.id = :viewerId) AS is_self
        FROM follows f
        JOIN users u ON u.id = f.follower_id
        JOIN student_profiles p ON p.user_id = u.id
        WHERE f.followee_id = :targetId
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
        ORDER BY f.created_at DESC, u.id DESC
        LIMIT :limit OFFSET :offset
        """)
        .param("targetId", targetId)
        .param("viewerId", viewerId)
        .param("collegeId", viewerCollegeId)
        .param("limit", limit)
        .param("offset", offset)
        .query((rs, rowNum) -> new FollowUserItem(
            rs.getString("username"),
            rs.getString("full_name"),
            rs.getString("course"),
            rs.getInt("study_year"),
            rs.getString("avatar_url"),
            rs.getBoolean("is_following"),
            rs.getBoolean("is_self")))
        .list();
  }

  public List<FollowUserItem> findVisibleFollowing(long targetId, long viewerId, long viewerCollegeId, int limit, int offset) {
    return db.sql("""
        SELECT u.username, p.full_name, p.course, p.study_year, p.avatar_url,
               EXISTS (
                 SELECT 1 FROM follows vf
                 WHERE vf.follower_id = :viewerId AND vf.followee_id = u.id
               ) AS is_following,
               (u.id = :viewerId) AS is_self
        FROM follows f
        JOIN users u ON u.id = f.followee_id
        JOIN student_profiles p ON p.user_id = u.id
        WHERE f.follower_id = :targetId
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
        ORDER BY f.created_at DESC, u.id DESC
        LIMIT :limit OFFSET :offset
        """)
        .param("targetId", targetId)
        .param("viewerId", viewerId)
        .param("collegeId", viewerCollegeId)
        .param("limit", limit)
        .param("offset", offset)
        .query((rs, rowNum) -> new FollowUserItem(
            rs.getString("username"),
            rs.getString("full_name"),
            rs.getString("course"),
            rs.getInt("study_year"),
            rs.getString("avatar_url"),
            rs.getBoolean("is_following"),
            rs.getBoolean("is_self")))
        .list();
  }
}
