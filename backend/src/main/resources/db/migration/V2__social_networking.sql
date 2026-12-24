-- Phase 4: Social networking indexes (user search + ordered follow lists).
-- Note: follows table, PRIMARY KEY(follower_id, followee_id), and CHECK(follower_id <> followee_id)
-- already exist in V1__init.sql along with the pg_trgm extension.

CREATE INDEX IF NOT EXISTS ix_users_username_trgm
  ON users USING gin(lower(username) gin_trgm_ops);

CREATE INDEX IF NOT EXISTS ix_profiles_fullname_trgm
  ON student_profiles USING gin(lower(full_name) gin_trgm_ops);

CREATE INDEX IF NOT EXISTS ix_follows_follower_created
  ON follows(follower_id, created_at DESC, followee_id DESC);

CREATE INDEX IF NOT EXISTS ix_follows_followee_created
  ON follows(followee_id, created_at DESC, follower_id DESC);
