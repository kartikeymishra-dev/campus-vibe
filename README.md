# CampusVibe

**CampusVibe** is a college student social networking platform built as a **Spring Boot modular monolith** backend with a **React + Vite + TypeScript** frontend and **PostgreSQL** database.

> **Documentation:** [DEVELOPER.md](DEVELOPER.md) (detailed verified dev record) · [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) (architecture decisions) · [DEVELOPMENT_STATUS.md](DEVELOPMENT_STATUS.md) (historical phase notes)

---

## Development Progress Tracker

| Phase | Name | Status |
|---|---|---|
| **1** | Database Foundation | **Completed** |
| **2** | Backend Foundation | **Completed with pending items** |
| **3** | Frontend Foundation | **Completed with pending items** |
| **4** | Social Networking | **In Progress** *(implemented locally; uncommitted, Docker tests pending)* |
| **5** | Posts, Feed & Content Sharing | Planned |
| **6** | Stories, Notifications, Chat, Communities & Challenges | Planned |
| **7** | Moderation, Reports & Admin Dashboard | Planned |
| **8** | Testing, Performance & Security Review | Planned |
| **9** | Deployment & Production Readiness | Planned |

**What to do next:**
1. Install Docker (or configure Podman's Docker socket) to run `mvn -f backend/pom.xml verify` across `FoundationTest`, `AuthTest`, and `SocialNetworkingTest`.
2. Review and commit the verified local changes (Phase 4 social networking, universal email validation `V3`, Mailpit error handling, and `DEVELOPER.md` / `README.md`).
3. Finish the small Phase 2/3 tooling items (ESLint, shadcn/ui CLI, TanStack Query, field-level validation errors, visual UI review) and then begin **Phase 5 (Posts, Feed & Content Sharing)**.

---

## 1. Project Introduction

### Overview
CampusVibe brings students together in one modern, fast, responsive web app where they can sign up, build profiles, find and follow classmates, share posts and ideas, join campus communities, and chat in real time.

### Main Objectives
- Provide a secure, college-friendly social platform for students aged **18 and over**.
- Support reliable authentication (email verification, BCrypt password hashing, short-lived JWTs, rotating refresh cookies).
- Ship clean, maintainable features phase by phase with database migrations and automated tests.

### Target Users
- College and university students (18+)
- Student clubs, study groups, and community organizers
- Campus moderators and platform administrators

### Problems It Aims to Solve
- Scattered campus conversations across unrelated chat apps and generic feeds.
- Poor privacy controls and weak spam/account hygiene on ad-hoc student groups.
- Lack of a single space tailored for profiles, posts, polls, Q&A, communities, and campus challenges.

### Planned Key Features
- Account registration with any valid email (Gmail, Outlook, or college domain) and email verification
- Student profiles, user search, follow/unfollow, followers & following lists
- Posts (`TEXT`, `IMAGE`, `POLL`, `MEME`, `QUESTION`), likes, saved posts, threaded comments
- Personalized home/college feeds with keyset pagination and trending ranking
- Stories, notifications, real-time WebSocket/STOMP chat, communities, and challenges
- Blocking/muting, reporting, moderation tools, admin dashboard, and audit logs

---

## 2. Technology Stack (Verified in Repository)

| Area | Technologies |
|---|---|
| **Backend** | Java `21` (Temurin), Spring Boot `4.1.2`, Spring WebMVC, Spring Data JPA, Spring `JdbcClient`, Spring Validation, Spring Mail, Spring Actuator, HikariCP |
| **Frontend** | React `19`, TypeScript `7`, Vite `8`, React Router `8`, Tailwind CSS `4`, Lucide React, Zustand, Axios, React Hook Form, Zod |
| **Database** | PostgreSQL (`18.6` locally / `postgres:16` in Testcontainers), Flyway `12.4.0` (`flyway-database-postgresql`), `pg_trgm` extension |
| **Authentication** | Spring Security OAuth2 Resource Server, Nimbus HS256 JWT (15-min access tokens), BCrypt (cost `12`), HttpOnly rotating refresh cookies (14-day, SHA-256 hashed), SPA CSRF |
| **Local Email** | Mailpit `v1.35.1` (running locally via Podman on SMTP `:1025` and Web UI `:8025`) |
| **Testing** | JUnit 5, Spring Boot Test, Spring Security Test, Testcontainers PostgreSQL, Vitest `5`, React Testing Library, `jsdom` |
| **Dev & CI Tools** | Maven `3.9.11` (no `mvnw`), GitHub Actions ([backend.yml](.github/workflows/backend.yml), [frontend.yml](.github/workflows/frontend.yml)), Vercel config ([vercel.json](frontend/vercel.json)) |

> Full dependency versions are documented in [DEVELOPER.md](DEVELOPER.md#2-technology-stack-verified-dependencies-only).

---

## 3. Phase-wise Master Roadmap

Legend: `[x]` verified completed · `[/]` in progress (implemented locally, pending commit/final verification) · `[ ]` pending

### Phase 1 – Database Foundation *(Completed)*
- [x] PostgreSQL setup (`campusvibe` DB & user, `public` schema owned by `campusvibe`)
- [x] Initial database migration ([V1__init.sql](backend/src/main/resources/db/migration/V1__init.sql) — 16 core tables + roles seed)
- [x] Required database extension (`pg_trgm`)

### Phase 2 – Backend Foundation *(Completed with pending items)*
- [x] Spring Boot configuration ([application.yml](backend/src/main/resources/application.yml))
- [x] JWT authentication foundation (HS256, 15-min expiry, ≥32-byte secret guard)
- [x] BCrypt password hashing (cost `12`, 72-byte UTF-8 check, dummy hash on unknown login)
- [x] CORS configuration (single-origin via `CORS_ORIGIN`, `allowCredentials=true`)
- [x] Error handling ([ApiExceptionHandler.java](backend/src/main/java/app/campusvibe/common/ApiExceptionHandler.java) — `ProblemDetail` for conflicts & status errors)
- [x] Health check (`GET /actuator/health`)
- [x] Initial entities and repositories (`College`, `User`, `RefreshToken`, `Post` — currently unused stubs; services use `JdbcClient`)
- [x] Integration test foundation (`FoundationTest.java`, `AuthTest.java`, `SocialNetworkingTest.java`)
- [x] GitHub Actions workflow ([backend.yml](.github/workflows/backend.yml) & [frontend.yml](.github/workflows/frontend.yml))
- [ ] Redis (caching, distributed rate limiting, future pub/sub)
- [ ] Swagger / OpenAPI (SpringDoc)
- [ ] Distributed / per-IP rate limiting (currently in-memory per-email/token only)
- [ ] Field-level validation messages in `ApiExceptionHandler`

### Phase 3 – Frontend Foundation *(Completed with pending items)*
- [x] React and Vite setup ([vite.config.ts](frontend/vite.config.ts) with `/api` proxy to `:8080`)
- [x] TypeScript setup (`strict: true`, `@/*` path alias)
- [x] Initial frontend build (`tsc --noEmit && vite build`)
- [x] Initial component tests (`Vitest` + React Testing Library — `12/12` passing)
- [x] Responsive `AppShell` and dark mode toggle
- [x] Axios client with `Authorization: Bearer` request interceptor and CSRF helper ([auth.ts](frontend/src/lib/auth.ts))
- [x] Form validation (`react-hook-form` + `zod`)
- [x] Protected routes (`Protected` guard in [auth-pages.tsx](frontend/src/app/auth-pages.tsx))
- [ ] ESLint / Prettier configuration and `lint` script
- [ ] shadcn/ui CLI setup (only minimal custom `button.tsx` exists)
- [ ] TanStack Query
- [ ] Visual UI review in a real browser
- [ ] Move dev/test packages from `dependencies` to `devDependencies` in `frontend/package.json`

### Phase 4 – Social Networking *(In Progress — implemented locally, uncommitted)*
Backend code, Flyway migration `V2__social_networking.sql`, and frontend pages/tests exist locally and pass frontend tests (`social.test.tsx`: `4/4`). Marked `[/]` until committed and verified via Docker Testcontainers (`SocialNetworkingTest.java`).

- [/] Follow / Unfollow (`POST` & `DELETE /api/v1/users/{username}/follow`, self-follow `400`, duplicate `409`, DB constraints)
- [/] User search (`GET /api/v1/users/search?q=&page=0&size=20`, trigram indexes, wildcard escaping, no private data)
- [/] User profile (`GET /api/v1/users/me`, `GET /api/v1/users/{username}`, posts tab, privacy respect)
- [/] Followers list (`GET /api/v1/users/{username}/followers`, paginated)
- [/] Following list (`GET /api/v1/users/{username}/following`, paginated)
- [/] Follower and following counts (live-updated on toggle)
- [/] Frontend pages: `/explore` (`UserSearchPage.tsx`), `/profile` & `/users/:username` (`ProfilePage.tsx`), `FollowButton.tsx`
- [ ] Commit Phase 4 changes to Git and run `SocialNetworkingTest` via `mvn -f backend/pom.xml verify`

### Phase 5 – Posts, Feed & Content Sharing *(Planned)*
- [ ] Create/edit/soft-delete posts (`TEXT`, `IMAGE`, `POLL`, `MEME`, `QUESTION`)
- [ ] Image uploads via Cloudinary (`post_images`)
- [ ] Poll creation & voting (`poll_options`, `poll_votes`)
- [ ] Post likes & saved/bookmarked posts (`likes`, `saved_posts`)
- [ ] Threaded comments & comment likes (`comments`, `comment_likes`)
- [ ] Home & college feed with keyset pagination on `(created_at, id)`
- [ ] Trending score ranking: `(likes + 2×comments + 3×shares) / (age_hours + 2)^1.5` (last 72h)
- [ ] Profile editing (bio, avatar, cover, interests, visibility, DM policy)
- [ ] Block & mute management UI/API (`blocks`)
- [ ] Post search powered by existing `pg_trgm` GIN index
- [ ] Replace `/home` placeholder with real feed page using TanStack Query

### Phase 6 – Stories, Notifications, Chat, Communities & Challenges *(Planned — one migration each)*
- [ ] Ephemeral Stories (24h expiry, viewer list)
- [ ] In-app Notifications (likes, comments, follows, mentions; replace `/notifications` placeholder)
- [ ] Real-time 1:1 / group Messaging over WebSocket + STOMP (authenticated in `CONNECT` frame; replace `/chat` placeholder)
- [ ] College Communities (create/join/leave, community feeds, member roles)
- [ ] Campus Challenges (prompts, submissions, participation)

### Phase 7 – Moderation, Reports & Admin Dashboard *(Planned)*
- [ ] User & content reporting (`reports`)
- [ ] Moderation queue & actions (remove posts/comments, suspend/warn users)
- [ ] Admin dashboard (college/domain management, student verification approval, role management)
- [ ] Immutable audit logs (`audit_logs`)

### Phase 8 – Testing, Performance & Security Review *(Planned)*
- [ ] Comprehensive backend unit & integration test coverage
- [ ] Playwright end-to-end tests across core user journeys
- [ ] k6 load testing and Hikari pool tuning
- [ ] Multi-tab refresh token coordination (prevent concurrent refresh race revoking session)
- [ ] CSP / HSTS security headers and full security audit
- [ ] Swagger / OpenAPI documentation and Redis integration verification

### Phase 9 – Deployment & Production Readiness *(Planned)*
- [ ] Managed production PostgreSQL database & automated backups
- [ ] Backend deployment (Render / Railway) with production secrets
- [ ] Frontend deployment (Vercel) with `/api` rewrite **above** SPA catch-all in [vercel.json](frontend/vercel.json)
- [ ] Production SMTP provider (replacing local Mailpit) and Cloudinary credentials
- [ ] Custom domain, HTTPS, and `SECURE_COOKIE=true`
- [ ] CI/CD pipeline verification, logging, uptime checks, and error monitoring

---

## 4. Authentication Roadmap

- [x] Register with any valid email address (Gmail, Outlook, college domains) — *local uncommitted `V3`*
- [x] Login using the exact registered email address (case-insensitive, trimmed)
- [x] Rename UI labels from `"College email"` to `"Email address"` — *local uncommitted*
- [x] Email verification via 24h SHA-256-hashed token in URL fragment (`#token`) + password confirmation
- [x] Local email verification with Mailpit (live E2E verified)
- [x] Duplicate non-pending email rejection (`409 Conflict`: `"An account with this email already exists"`)
- [x] Mail delivery failure rollback (`503 Service Unavailable` via `catch (MailException)`) — *not yet live failure-tested*
- [x] BCrypt (cost `12`) password hashing
- [x] Stateless HS256 JWT access tokens (`15 min`) held in memory
- [x] Rotating refresh token in `HttpOnly`, `SameSite=Lax` cookie (family revocation on reuse)
- [ ] Forgot / reset password flow (table `user_tokens` already supports `'RESET'`)
- [ ] Resend verification email flow
- [ ] Separate student / college verification badge or approval workflow (if required)
- [ ] Active session list & remote sign-out ("log out all devices")
- [ ] Account deactivation & deletion
- [ ] Role-based route guards (`STUDENT`, `MODERATOR`, `ADMIN`)
- [ ] Per-IP & distributed rate limiting

---

## 5. Database Roadmap

### Existing Tables (in `V1__init.sql`, `V2__social_networking.sql`, `V3__default_college.sql`)
- **Identity & Auth:** `colleges` *(seeded with default `CampusVibe` row by `V3`)*, `roles` *(seeded: `STUDENT`, `MODERATOR`, `ADMIN`)*, `users`, `student_profiles`, `refresh_tokens`, `user_tokens`
- **Core Social (Schema Ready):** `posts`, `post_images`, `poll_options`, `poll_votes`, `likes`, `saved_posts`, `comments`, `comment_likes`, `follows`, `blocks`
- **System:** `flyway_schema_history`
- **Extensions:** `pg_trgm`

### Planned Future Tables (New Flyway Migrations — Never Edit Applied Migrations)
- `shares` (for trending formula `3×shares`)
- `stories`, `story_views`
- `notifications`
- `conversations`, `conversation_members`, `messages`
- `communities`, `community_members`
- `challenges`, `challenge_submissions`
- `reports`, `moderation_actions`, `audit_logs`

### Key Relationships
- `colleges 1──N users N──1 roles`
- `users 1──1 student_profiles`
- `users 1──N refresh_tokens` · `users 1──N user_tokens`
- `users 1──N posts` → `1──N post_images` · `1──N poll_options` → `1──N poll_votes`
- `posts 1──N comments` (composite self-FK keeps replies on the same post)
- Many-to-many: `likes`, `saved_posts`, `comment_likes`, `follows`, `blocks`

---

## 6. Testing Roadmap

- [ ] Backend unit tests (services, validation helpers, pagination edge cases)
- [/] Backend integration tests (`FoundationTest`, `AuthTest`, `SocialNetworkingTest` written & compiled; **blocked locally** because `docker` is not installed)
- [x] Frontend component tests (`Vitest`: `3/3` files, `12/12` tests passing — `App.test.tsx`, `auth-pages.test.tsx`, `social.test.tsx`)
- [x] Live API & Mailpit E2E auth testing (`22/22` QA checks + `10/10` Mailpit proxy checks passed)
- [x] Frontend type checking (`tsc --noEmit`) & production build (`vite build`)
- [ ] Security testing (authz matrix, CSRF negative tests without `.with(csrf())`, rate-limit stress, header checks)
- [ ] Automated end-to-end browser tests (Playwright)
- [ ] Load & performance tests (k6)
- [ ] Mail-failure rollback live test (verify `503` when SMTP is unreachable)

---

## 7. Security Roadmap

- [x] Environment variables kept in Git-ignored `backend/.env` (`chmod 600`); clean placeholders in [backend/.env.example](backend/.env.example)
- [x] Previously exposed credentials from commit `7693ff1` rotated (`DB_PASSWORD` & `JWT_SECRET`)
- [x] BCrypt (cost `12`) password hashing with 72-byte UTF-8 check
- [x] HS256 JWT secret minimum-length startup check (≥32 bytes)
- [x] Short-lived access JWT in memory + SHA-256-hashed rotating refresh cookie with family reuse revocation
- [x] No passwords, hashes, tokens, or emails exposed in social/profile DTOs or logs
- [x] Parameterized SQL (`JdbcClient`), escaped `LIKE` wildcards, college scope & block checks in social services
- [x] Local HTTP cookie override (`SECURE_COOKIE=false`) kept separate from default `true`
- [ ] Purge historical commit `7693ff1` from Git history (requires backup + explicit approval before force-push)
- [ ] Per-IP & Redis-backed rate limiting (replace unbounded in-memory map on `verify:` keys)
- [ ] Move SMTP sending outside `@Transactional` DB connection (e.g., `AFTER_COMMIT` event / outbox)
- [ ] Security headers (CSP, HSTS), stricter `@PreAuthorize` role rules, and `MethodArgumentNotValidException` field error sanitization
- [ ] Review `/api/v1/auth/**` `permitAll()` rule before adding authenticated auth routes (`/sessions`, `/deactivate`)

---

## 8. Deployment Roadmap

- [ ] Provision managed PostgreSQL 16+ with `pg_trgm` extension
- [ ] Provision Redis instance (rate limiting & caching)
- [ ] Deploy Spring Boot backend (Render / Railway) with production env vars
- [ ] Deploy React SPA (Vercel) and add `/api` rewrite above the SPA fallback in [frontend/vercel.json](frontend/vercel.json)
- [ ] Configure production SMTP provider (separate from Mailpit) and Cloudinary
- [ ] Configure custom domain, HTTPS, `CORS_ORIGIN`, and `SECURE_COOKIE=true`
- [ ] Verify GitHub Actions CI passes on `main` (backend Testcontainers + frontend build/tests)
- [ ] Add production monitoring, alerting, structured logging, and scheduled expired-token cleanup

---

## 9. Quick Start (Local Development)

See [DEVELOPER.md](DEVELOPER.md#5-how-to-run-the-project) for full prerequisites and setup commands:

```bash
# 1. Start PostgreSQL & Mailpit
sudo systemctl start postgresql
podman start campusvibe-mailpit          # Mailpit UI: http://localhost:8025

# 2. Start Backend (http://localhost:8080)
export JAVA_HOME=/usr/lib/jvm/temurin-21-jdk
export PATH="$JAVA_HOME/bin:$PATH"
set -a && source backend/.env && set +a
export SECURE_COOKIE=false
mvn -B -f backend/pom.xml spring-boot:run

# 3. Start Frontend (http://localhost:5173)
npm --prefix frontend ci                 # first time only
npm --prefix frontend run dev
```

*(Never commit `backend/.env` or print passwords, JWT secrets, or API keys.)*

---

## 10. Rules for Maintaining This README

- Use `[x]` for **verified completed** work only.
- Use `[/]` only for work **actually in progress** (e.g., implemented locally awaiting commit/final verification).
- Use `[ ]` for **pending** or planned work.
- Never mark planned features as completed.
- Update this `README.md` (and [DEVELOPER.md](DEVELOPER.md)) at the end of every development phase.
- Add newly requested features to the appropriate phase rather than duplicating existing items.
- Preserve development history and keep descriptions clear and beginner-friendly.
- Never include real passwords, tokens, JWT secrets, or private credentials.
