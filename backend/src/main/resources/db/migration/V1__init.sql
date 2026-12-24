CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE TABLE colleges(id bigserial PRIMARY KEY, name text NOT NULL UNIQUE, email_domains text[] NOT NULL DEFAULT '{}', created_at timestamptz NOT NULL DEFAULT now());
CREATE TABLE roles(id smallint PRIMARY KEY, name text NOT NULL UNIQUE);
INSERT INTO roles VALUES (1,'STUDENT'),(2,'MODERATOR'),(3,'ADMIN');
CREATE TABLE users(id bigserial PRIMARY KEY, college_id bigint NOT NULL REFERENCES colleges, role_id smallint NOT NULL DEFAULT 1 REFERENCES roles,
 email text NOT NULL, username text NOT NULL, password_hash text NOT NULL, age_confirmed_at timestamptz NOT NULL,
 status text NOT NULL DEFAULT 'PENDING' CHECK(status IN('PENDING','ACTIVE','SUSPENDED','DEACTIVATED','DELETED')),
 created_at timestamptz NOT NULL DEFAULT now(), updated_at timestamptz NOT NULL DEFAULT now());
CREATE UNIQUE INDEX ux_users_email ON users(lower(email));
CREATE UNIQUE INDEX ux_users_username ON users(lower(username));
CREATE TABLE student_profiles(user_id bigint PRIMARY KEY REFERENCES users ON DELETE CASCADE, full_name text NOT NULL, course text NOT NULL, study_year smallint NOT NULL CHECK(study_year BETWEEN 1 AND 6), bio varchar(300), avatar_url text, cover_url text, interests text[] NOT NULL DEFAULT '{}', visibility text NOT NULL DEFAULT 'COLLEGE', dm_policy text NOT NULL DEFAULT 'FOLLOWING', updated_at timestamptz NOT NULL DEFAULT now());
CREATE TABLE refresh_tokens(id bigserial PRIMARY KEY, user_id bigint NOT NULL REFERENCES users ON DELETE CASCADE, family_id uuid NOT NULL, token_hash text NOT NULL UNIQUE, expires_at timestamptz NOT NULL, revoked_at timestamptz, created_at timestamptz NOT NULL DEFAULT now());
CREATE TABLE user_tokens(token_hash text PRIMARY KEY, user_id bigint NOT NULL REFERENCES users ON DELETE CASCADE, purpose text NOT NULL CHECK(purpose IN('VERIFY','RESET')), expires_at timestamptz NOT NULL, used_at timestamptz);
CREATE TABLE posts(id bigserial PRIMARY KEY, author_id bigint NOT NULL REFERENCES users ON DELETE CASCADE, type text NOT NULL CHECK(type IN('TEXT','IMAGE','POLL','MEME','QUESTION')), body varchar(5000), created_at timestamptz NOT NULL DEFAULT now(), updated_at timestamptz NOT NULL DEFAULT now(), deleted_at timestamptz);
CREATE INDEX ix_posts_feed ON posts(created_at DESC,id DESC) WHERE deleted_at IS NULL;
CREATE INDEX ix_posts_author ON posts(author_id,created_at DESC,id DESC) WHERE deleted_at IS NULL;
CREATE INDEX ix_posts_search ON posts USING gin(body gin_trgm_ops);
CREATE TABLE post_images(post_id bigint REFERENCES posts ON DELETE CASCADE, position smallint, public_id text NOT NULL, url text NOT NULL, PRIMARY KEY(post_id,position));
CREATE TABLE poll_options(id bigserial PRIMARY KEY, post_id bigint NOT NULL REFERENCES posts ON DELETE CASCADE, label varchar(100) NOT NULL, UNIQUE(post_id,id));
CREATE TABLE poll_votes(post_id bigint, option_id bigint NOT NULL, user_id bigint REFERENCES users ON DELETE CASCADE, PRIMARY KEY(post_id,user_id), FOREIGN KEY(post_id,option_id) REFERENCES poll_options(post_id,id) ON DELETE CASCADE);
CREATE TABLE likes(post_id bigint REFERENCES posts ON DELETE CASCADE, user_id bigint REFERENCES users ON DELETE CASCADE, created_at timestamptz NOT NULL DEFAULT now(), PRIMARY KEY(post_id,user_id));
CREATE TABLE saved_posts(user_id bigint REFERENCES users ON DELETE CASCADE, post_id bigint REFERENCES posts ON DELETE CASCADE, created_at timestamptz NOT NULL DEFAULT now(), PRIMARY KEY(user_id,post_id));
CREATE TABLE comments(id bigserial PRIMARY KEY, post_id bigint NOT NULL REFERENCES posts ON DELETE CASCADE, author_id bigint NOT NULL REFERENCES users ON DELETE CASCADE, parent_id bigint, body varchar(2000) NOT NULL, created_at timestamptz NOT NULL DEFAULT now(), updated_at timestamptz NOT NULL DEFAULT now(), deleted_at timestamptz, UNIQUE(post_id,id), FOREIGN KEY(post_id,parent_id) REFERENCES comments(post_id,id));
CREATE TABLE comment_likes(comment_id bigint REFERENCES comments ON DELETE CASCADE, user_id bigint REFERENCES users ON DELETE CASCADE, PRIMARY KEY(comment_id,user_id));
CREATE TABLE follows(follower_id bigint REFERENCES users ON DELETE CASCADE, followee_id bigint REFERENCES users ON DELETE CASCADE, created_at timestamptz NOT NULL DEFAULT now(), PRIMARY KEY(follower_id,followee_id), CHECK(follower_id<>followee_id));
CREATE INDEX ix_follows_followee ON follows(followee_id);
CREATE TABLE blocks(blocker_id bigint REFERENCES users ON DELETE CASCADE, blocked_id bigint REFERENCES users ON DELETE CASCADE, kind text NOT NULL DEFAULT 'BLOCK' CHECK(kind IN('BLOCK','MUTE')), PRIMARY KEY(blocker_id,blocked_id,kind), CHECK(blocker_id<>blocked_id));
