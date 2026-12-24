# CampusVibe — Developer Documentation

> **Last updated:** 24 December 2026  
> **Note:** Existing docs ([DEVELOPMENT_STATUS.md](DEVELOPMENT_STATUS.md), [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)) are preserved unchanged. This file reflects the **actual verified state** of the codebase, local environment, and working tree as of today.

Status legend: **COMPLETED** · **IN PROGRESS** · **PENDING** · **BLOCKED**

---

## 1. Project Overview

**CampusVibe** is a social networking web application designed as a modular monolith backend with a React single-page application (SPA) frontend.

- **Purpose:** Campus-oriented social network for users aged 18+ with email verification, profiles, search, follow/unfollow relationships, and planned feeds, posts, stories, chat, communities, challenges, and moderation.
- **Architecture:** React SPA (`/api/v1` via Vite dev proxy or planned Vercel rewrite) → Spring Boot modular monolith → PostgreSQL (+ Mailpit locally for SMTP testing).
- **Development Environment (Verified Locally):**
  - OS: Fedora 44 (`x86_64`)
  - Runtime/Build: Eclipse Temurin JDK `21.0.13.1` (`/usr/lib/jvm/temurin-21-jdk`), default `java`/`javac` on PATH is OpenJDK `25.0.4.1`, Apache Maven `3.9.11`
  - Frontend: Node `v22.23.1`, npm `10.9.8`
  - Database: PostgreSQL `18.6` (`active`, `localhost:5432`)
  - Local Email Catcher: Mailpit `v1.35.1` running via **Podman** `5.8.7` (`campusvibe-mailpit`, SMTP `:1025`, Web UI `:8025`)
  - Container runtime: `docker` is **NOT installed** (`podman` is installed)

---

## 2. Technology Stack (Verified Dependencies Only)

### Backend ([backend/pom.xml](backend/pom.xml))
| Layer | Technology / Dependency | Version / Scope |
|---|---|---|
| Language | Java | `21` (`java.version`) |
| Framework | Spring Boot (`spring-boot-starter-parent`) | `4.1.2` |
| Build Tool | Apache Maven | `3.9.11` (no `mvnw` wrapper) |
| Web & Validation | `spring-boot-starter-webmvc`, `spring-boot-starter-validation` | managed |
| Security / JWT | `spring-boot-starter-security-oauth2-resource-server` (Nimbus HS256 JWT + BCrypt cost 12) | managed |
| Persistence | `spring-boot-starter-data-jpa`, Spring `JdbcClient`, HikariCP (`max=10`) | managed |
| Database | PostgreSQL (`org.postgresql:postgresql`) | `42.7.14` (`runtime`) |
| Migrations | `spring-boot-starter-flyway`, `flyway-database-postgresql` | `12.4.0` |
| Email | `spring-boot-starter-mail` (`JavaMailSender`) | managed |
| Observability | `spring-boot-starter-actuator` (`/actuator/health` only) | managed |
| Testing | `spring-boot-starter-webmvc-test`, `spring-boot-starter-security-test`, `spring-boot-testcontainers`, `testcontainers-junit-jupiter`, `testcontainers-postgresql` | `test` |

### Frontend ([frontend/package.json](frontend/package.json))
| Layer | Dependency | Version |
|---|---|---|
| UI Library | `react`, `react-dom` | `^19.3.1` |
| Language & Build | `typescript`, `vite`, `@vitejs/plugin-react` | `^7.1.2`, `^8.4.5`, `^6.4.0` |
| Routing | `react-router` | `^8.5.5` |
| Styling & Icons | `tailwindcss`, `@tailwindcss/vite`, `lucide-react` | `^4.3.5`, `^4.3.5`, `^1.96.0` |
| State Management | `zustand` | `^5.1.1` |
| HTTP Client | `axios` | `^1.23.0` |
| Forms & Validation | `react-hook-form`, `@hookform/resolvers`, `zod` | `^7.94.0`, `^7.0.27`, `^4.6.7` |
| Testing | `vitest`, `@testing-library/react`, `@testing-library/dom`, `jsdom` | `^5.1.2`, `^16.3.3`, `^10.4.2`, `^31.3.0` |

> **Packaging note:** Dev/test packages (`typescript`, `vite`, `vitest`, `jsdom`, `@testing-library/*`, `@types/*`, `tailwindcss`) are currently listed under `dependencies` instead of `devDependencies` in `frontend/package.json`.

---

## 3. Phase-wise Development Progress

### Phase 1 – Database Foundation — **COMPLETED**
- [x] PostgreSQL configured in `backend/src/main/resources/application.yml` (`ddl-auto: validate`, `open-in-view: false`, Hikari max pool `10`, timeout `5000ms`)
- [x] Local database `campusvibe` and user `campusvibe` connected on PostgreSQL `18.6` (originally tested on `16.16` per `DEVELOPMENT_STATUS.md`)
- [x] `public` schema and database ownership assigned to `campusvibe` (`campusvibe=UC/campusvibe`)
- [x] `pg_trgm` (`1.6`) extension installed in `public` schema
- [x] Flyway `V1__init.sql` applied successfully (`flyway_schema_history`: version `1`, `success = t`)

### Phase 2 – Backend Foundation — **COMPLETED** *(Pending extras listed below)*
- [x] Application config ([application.yml](backend/src/main/resources/application.yml)) with environment variable placeholders
- [x] Security config ([SecurityConfig.java](backend/src/main/java/app/campusvibe/config/SecurityConfig.java)): stateless HS256 JWT resource server (15-min access tokens, ≥32-byte secret check), `BCryptPasswordEncoder(12)`, SPA CSRF (`c.spa()`), single-origin CORS (`allowCredentials=true`), `@EnableMethodSecurity`
- [x] Error handling ([ApiExceptionHandler.java](backend/src/main/java/app/campusvibe/common/ApiExceptionHandler.java)): `ProblemDetail` responses for `DataIntegrityViolationException` (`409`) and `ResponseStatusException` *(local uncommitted update)*
- [x] Health check: `GET /actuator/health` (public, mail health disabled)
- [x] JPA entities and repositories defined (currently unused by services, which use `JdbcClient`):
  - `College` / `CollegeRepository`
  - `User` / `UserRepository`
  - `RefreshToken` / `RefreshTokenRepository`
  - `Post` / `PostRepository` (`Post` and `RefreshToken` currently have fields only, no getters/setters)
- [x] Integration tests written: `FoundationTest.java`, `AuthTest.java`, `SocialNetworkingTest.java` *(execution locally blocked on Docker — see Section 7)*
- [x] GitHub Actions workflows: [backend.yml](.github/workflows/backend.yml) and [frontend.yml](.github/workflows/frontend.yml)

**Phase 2 Pending Items:**
- [ ] **PENDING:** Redis (caching / distributed rate limiting / pub-sub)
- [ ] **PENDING:** Swagger / OpenAPI (SpringDoc)
- [ ] **PENDING:** Distributed / per-IP rate limiting (currently only an in-memory per-email/token map in `AuthService`)
- [ ] **PENDING:** Field-level `MethodArgumentNotValidException` details in `ApiExceptionHandler`

### Phase 3 – Frontend Foundation — **COMPLETED** *(Tooling gaps remain)*
- [x] React 19 + Vite 8 + TypeScript 7 + Tailwind CSS v4 setup with `@/*` path alias
- [x] Responsive `AppShell` (bottom navigation on mobile, fixed left sidebar on desktop)
- [x] Theme palette (`plum`, `violet`, `lavender`, `charcoal`, `pink`, `Bricolage Grotesque` font) + dark mode toggle (`localStorage`-persisted)
- [x] TypeScript check (`tsc --noEmit`), production build (`vite build`), and component tests (`vitest`) passing
- [x] Axios (`api` client with `Authorization: Bearer` interceptor), `react-hook-form` + `zod` auth forms, and `Protected` route guard are **already installed and implemented**

**Phase 3 Remaining Work:**
- [ ] **PENDING:** ESLint / Prettier configuration and `lint` script
- [ ] **PENDING:** shadcn/ui CLI setup (only minimal custom `src/components/ui/button.tsx` exists)
- [ ] **PENDING:** TanStack Query
- [ ] **PENDING:** Visual browser layout audit (only jsdom component tests + class inspection done)
- [ ] **PENDING:** `frontend/vercel.json` `/api` proxy rewrite above the SPA fallback
- [ ] **PENDING:** Move dev/test dependencies into `devDependencies` in `frontend/package.json`

### Phase 4 – Social Networking — **IN PROGRESS** *(Implemented locally; uncommitted)*
Implemented in the local working tree (not yet committed/pushed to `origin/main`):

- [x] **Follow / Unfollow:** `POST` & `DELETE /api/v1/users/{username}/follow` — prevents self-follow (`400` + DB `CHECK`), prevents duplicates (`409` + DB `PRIMARY KEY`), enforces college scope and mutual blocks (`404`)
- [x] **User Search:** `GET /api/v1/users/search?q=&page=0&size=20` — case-insensitive search by name or username, escaped SQL wildcards, pagination, zero private fields exposed
- [x] **User Profiles:** `GET /api/v1/users/me`, `GET /api/v1/users/{username}`, `GET /api/v1/users/{username}/posts` — profile info, active posts with like/comment counts, privacy respect (`PRIVATE`/`FOLLOWERS`/`COLLEGE`), follower/following counts, `isFollowing` flag
- [x] **Followers & Following Lists:** `GET /api/v1/users/{username}/followers` & `/following` with pagination
- [x] **Flyway Migration:** `V2__social_networking.sql` (applied locally) — trigram GIN indexes & ordered follow-list indexes
- [x] **Frontend Pages & Components:**
  - `/explore` → `UserSearchPage.tsx` (search, pagination, inline `FollowButton`, loading/empty/error/`401` states)
  - `/profile` & `/users/:username` → `ProfilePage.tsx` (header, interests, counters, tabbed Posts / Followers / Following lists)
  - `FollowButton.tsx`, `social-api.ts`, `social.test.tsx` (4/4 Vitest tests passing)
- [ ] **BLOCKED:** `SocialNetworkingTest.java` execution via `mvn -f backend/pom.xml verify` (requires Docker)

*(Note: `/home`, `/chat`, and `/notifications` remain `ComingSoon` placeholders for Phase 5+.)*

### Signup, Login & Local Email Verification — **IN PROGRESS** *(Implemented locally; uncommitted)*
- [x] Renamed `"College email"` → `"Email address"` on both **Create an account** and **Log in** pages ([auth-pages.tsx](frontend/src/app/auth-pages.tsx))
- [x] Removed `"Use your college email address"` rejection in [AuthService.java](backend/src/main/java/app/campusvibe/auth/AuthService.java)
- [x] Added `V3__default_college.sql` (applied locally) seeding default `CampusVibe` row (`email_domains = '{}'`) so any valid email (Gmail, Outlook, college domains) is accepted while keeping `users.college_id` FK and college scoping intact
- [x] Known college domains still match case-insensitively first; other valid emails assign to `CampusVibe`
- [x] Duplicate non-pending email registration returns `409 Conflict` (`"An account with this email already exists"`) instead of silent `202`
- [x] Email format validation (`@Email @NotBlank @Size(max=254)`, frontend `z.email(...)`) remains separate from email verification
- [x] BCrypt(12), HS256 JWT (15-min), rotating refresh cookie (14-day, SHA-256 hashed, reuse revokes family), CSRF, and email verification remain enabled
- [x] Local Mailpit (`v1.35.1` via Podman) configured in `backend/.env` and live E2E verified (register → Mailpit email → verify → login → JWT `/users/me`)
- [x] Mail delivery failure handling: `catch (MailException)` throws `503 Service Unavailable` inside `@Transactional`, rolling back the pending user and verification token cleanly
- [ ] **PENDING:** Forgot / reset password, resend verification email, per-IP rate limiting, session list, account deactivation/deletion, role-based routes, admin approval
- [ ] **PENDING:** Production SMTP configuration (keep separate from local Mailpit)

---

## 4. Database Documentation

- **Database Engine:** PostgreSQL `18.6` (local) / `postgres:16` (Testcontainers)
- **Database Name:** `campusvibe` (owner: `campusvibe`)
- **Required Extension:** `pg_trgm` (installed at `1.6` in `public` schema)

### Tables in `public` Schema (17 total: 16 app + Flyway history)
| Table | Purpose / Key Constraints | JPA Entity Exists? |
|---|---|---|
| `colleges` | College/community rows (`email_domains text[]`); seeded with `CampusVibe` by `V3` | Yes (`College`, unused) |
| `roles` | Seeded: `STUDENT` (1), `MODERATOR` (2), `ADMIN` (3) | No |
| `users` | Auth accounts; unique indexes on `lower(email)` & `lower(username)`, `status` CHECK | Yes (`User`, unused) |
| `student_profiles` | Profile data (`full_name`, `course`, `study_year` 1–6, `bio`, `interests`, `visibility`, `dm_policy`) | No |
| `refresh_tokens` | Rotating refresh token hashes (`family_id uuid`, `token_hash UNIQUE`) | Yes (`RefreshToken`, unused) |
| `user_tokens` | One-time SHA-256 tokens (`VERIFY` / `RESET`) | No |
| `posts` | User posts (`TEXT`/`IMAGE`/`POLL`/`MEME`/`QUESTION`), soft-delete + trigram GIN index | Yes (`Post`, unused) |
| `post_images` | Post image attachments | No |
| `poll_options` | Poll choices (`UNIQUE(post_id, id)`) | No |
| `poll_votes` | One vote per user per poll (composite FK) | No |
| `likes` | Post likes (`PK(post_id, user_id)`) | No |
| `saved_posts` | Saved/bookmarked posts | No |
| `comments` | Threaded comments (composite self-FK) | No |
| `comment_likes` | Comment likes | No |
| `follows` | Follow graph (`PK(follower_id, followee_id)`, `CHECK(follower_id <> followee_id)`) | No |
| `blocks` | User blocks/mutes (`CHECK(blocker_id <> blocked_id)`) | No |
| `flyway_schema_history` | Flyway migration tracking (`V1`, `V2`, `V3` applied) | N/A |

### Flyway Migration Files
| File | Status | Description |
|---|---|---|
| [V1__init.sql](backend/src/main/resources/db/migration/V1__init.sql) | Applied (`t`) | `pg_trgm`, 16 core tables, roles seed, feed/author/search/follow indexes |
| [V2__social_networking.sql](backend/src/main/resources/db/migration/V2__social_networking.sql) | Applied (`t`) | Trigram GIN indexes on `lower(username)` & `lower(full_name)`; ordered `follows` indexes *(uncommitted)* |
| [V3__default_college.sql](backend/src/main/resources/db/migration/V3__default_college.sql) | Applied (`t`) | Seeds default `CampusVibe` row (`ON CONFLICT DO NOTHING`) *(uncommitted)* |

### Environment Configuration Keys (No Values)
`DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` (≥32 UTF-8 bytes), `CORS_ORIGIN`, `PORT` (optional, default `8080`), `MAIL_HOST`, `MAIL_PORT`, `MAIL_USER`, `MAIL_PASSWORD`, `MAIL_FROM`, `MAIL_AUTH`, `MAIL_TLS`, `SECURE_COOKIE`.

### How Migrations Run
Flyway runs automatically on Spring Boot startup **before** Hibernate `ddl-auto: validate`. Never edit an already-applied migration (`V1`, `V2`, `V3`) — always add a new `V{N}__{description}.sql`.

First-time PostgreSQL setup (superuser):
```bash
sudo -u postgres psql -d campusvibe -c "ALTER DATABASE campusvibe OWNER TO campusvibe; ALTER SCHEMA public OWNER TO campusvibe; CREATE EXTENSION IF NOT EXISTS pg_trgm;"
```

---

## 5. How to Run the Project

### Prerequisites
- **JDK 21** (`/usr/lib/jvm/temurin-21-jdk` on this machine; default PATH Java 25 fails Maven `release 21`)
- **Maven** (`3.9+`; no `mvnw` wrapper)
- **PostgreSQL 16+** (local server is `18.6`)
- **Node 22+ / npm**
- **Podman or Docker** (for Mailpit locally; **Docker** is required for Testcontainers in `mvn verify`)

### 1. Start PostgreSQL & Mailpit
```bash
sudo systemctl start postgresql
# Mailpit (already created locally via Podman with persistent volume mailpit-data)
podman start campusvibe-mailpit
# Mailpit Web UI: http://localhost:8025 | SMTP: localhost:1025
```

### 2. Start Backend (`http://localhost:8080`)
Spring Boot does **not** automatically load `.env` files — source `backend/.env` first:
```bash
cd /home/sudhanshu/campus-vibe
export JAVA_HOME=/usr/lib/jvm/temurin-21-jdk
export PATH="$JAVA_HOME/bin:$PATH"
set -a && source backend/.env && set +a
export SECURE_COOKIE=false   # required for cookies over http://localhost
mvn -B -f backend/pom.xml spring-boot:run
```
Health check: `http://localhost:8080/actuator/health`

### 3. Start Frontend (`http://localhost:5173`)
```bash
cd /home/sudhanshu/campus-vibe/frontend
npm ci          # first time only
npm run dev
```
Vite proxies `/api` → `http://localhost:8080` ([frontend/vite.config.ts](frontend/vite.config.ts)).

### 4. Tests & Builds
```bash
# Backend compile check (no Docker required)
export JAVA_HOME=/usr/lib/jvm/temurin-21-jdk
export PATH="$JAVA_HOME/bin:$PATH"
mvn -B -f backend/pom.xml -DskipTests test-compile

# Backend full integration tests (REQUIRES JDK 21, Maven, Docker)
mvn -B -f backend/pom.xml verify

# Frontend type check + production build
npm --prefix frontend run build

# Frontend component tests
npm --prefix frontend test
```

---

## 6. Security Documentation

- **`.env` location:** `backend/.env` (`chmod 600` owner-only read/write, **not tracked** in Git).
- **`.env.example`:** [backend/.env.example](backend/.env.example) is tracked and contains placeholder/blank secret fields only.
- **`.gitignore`:** Root [`.gitignore`](.gitignore) ignores `node_modules/`, `dist/`, `target/`, and `.env`.
- **JWT secret handling:** Loaded via `${JWT_SECRET}`; startup fails if shorter than 32 UTF-8 bytes. Never logged or exposed.
- **Database credential handling:** Loaded via `${DB_URL}`, `${DB_USER}`, `${DB_PASSWORD}` with no defaults in `application.yml`.
- **Password handling:** `BCryptPasswordEncoder(12)` with 72-byte UTF-8 check; dummy BCrypt match on unknown login email to reduce timing differences; passwords and hashes are never returned in API responses or logged.
- **Refresh tokens:** 256-bit random tokens, SHA-256 hashed in DB, `HttpOnly`, `SameSite=Lax`, scoped to `/api/v1/auth`, rotated on refresh; reuse revokes the entire token family.
- **Local cookie setting:** Override `SECURE_COOKIE=false` when running on `http://localhost`; keep `SECURE_COOKIE=true` in production HTTPS.
- **Credential rotation status:** **COMPLETED.** Credentials accidentally pushed in commit `7693ff1` were rotated — `backend/.env` now holds a new `DB_PASSWORD` and new 64-char `JWT_SECRET` (verified different from `7693ff1`). `backend/.env.example` was cleaned in commit `737bb56`.
- **Git history cleanup status:** **PENDING.** Old (now rotated) values remain in historical commit `7693ff1`. Mirror backup + `git-filter-repo` (or interactive rebase) + force-push has **not** been executed and requires explicit approval before running.

---

## 7. Testing Status (Verified Results Only)

| Suite / Check | Status | Actual Result |
|---|---|---|
| Backend compile (`mvn -B -f backend/pom.xml -o -DskipTests test-compile`, JDK 21) | **COMPLETED (PASS)** | `BUILD SUCCESS` (23 main classes + 3 test classes compiled) |
| Backend Testcontainers suite (`mvn -f backend/pom.xml verify`) | **BLOCKED** | Not executed — `docker` is not installed (`podman` exists, not configured for Testcontainers) |
| Frontend type check + build (`npm --prefix frontend run build`) | **COMPLETED (PASS)** | `tsc --noEmit && vite build` passed (`1.65s`, 2490 modules) |
| Frontend Vitest suite (`npm --prefix frontend test`) | **COMPLETED (PASS)** | `3/3` test files, **`12/12` tests passed** (`App.test.tsx`: 3, `auth-pages.test.tsx`: 5, `social.test.tsx`: 4) |
| Live E2E Auth + PostgreSQL + Mock SMTP QA script | **COMPLETED (PASS)** | `22/22` assertions passed (Gmail/Outlook/College signup, BCrypt `$2a$12$`, verify, login, duplicate `409`, invalid `400`, empty fields `400`, JWT `/users/me`, no secret leaks); test rows cleaned up |
| Live Mailpit E2E via Vite proxy (`:5173` → `:8080` → PG + Mailpit) | **COMPLETED (PASS)** | `10/10` checks passed (email delivered to Mailpit, verified via token, DB `ACTIVE`, login + JWT `200`, duplicate `409`, invalid `400`); dummy DB user cleaned up |
| Mail-failure rollback (`catch (MailException)` → `503`) | **IN PROGRESS (NOT LIVE-TESTED)** | Implemented in `AuthService.java` and compiled; Mailpit was kept running rather than stopped to test failure path |
| Visual browser layout / responsive testing | **PENDING** | Verified via class inspection and jsdom tests only |

---

## 8. GitHub Development Status

- **Current Branch:** `main` (tracking `origin/main`)
- **Latest Verified Commit:** `737bb56` — `Remove exposed secrets from env example`
- **Recent History:**
  - `737bb56` *(HEAD, `origin/main`)* — `Remove exposed secrets from env example`
  - `7693ff1` — `Update backend env example` *(contains old, rotated credentials in history)*
  - `02b9021` — `Added sign in`
  - `d367469` — `Added Frontend`
  - `02a2830` — `Initial commit - Campus Vibe`
- **Remote Sync:** Local `HEAD` matches `origin/main`; **local working tree has uncommitted Phase 4 + email validation + MailException changes** (plus `MM backend/.env.example` staged/unstaged metadata; file contents match clean `HEAD`).
- **Pending Git Security Tasks:**
  1. Decide whether to purge commit `7693ff1` from GitHub history (backup mirror + `git-filter-repo`/rebase + `--force-with-lease`).
  2. Review and commit the verified local Phase 4, email validation (`V3`), and error-handling changes.

---

## 9. Next Development Steps (Ordered Roadmap)

1. **Commit & Stabilize Current Work**
   - Install Docker (or configure Podman Docker socket) and run `mvn -f backend/pom.xml verify` to verify `FoundationTest`, `AuthTest`, and `SocialNetworkingTest` via Testcontainers.
   - Commit the verified Phase 4 (`V2`), universal email (`V3`), `ApiExceptionHandler`, `MailException` rollback, and frontend social/auth test changes.
   - Decide on cleaning commit `7693ff1` from Git history.
   - Add ESLint/Prettier, move dev/test deps to `devDependencies`, add `spring.mvc.problemdetails.enabled: true` / field-level validation messages, and configure Vercel `/api` rewrite in `frontend/vercel.json`.
   - Complete remaining auth essentials: forgot/reset password, resend verification, per-IP rate limiting (Redis), session list, account deactivation/deletion, and role-based routes.
2. **Phase 5 – Core Social Content**
   - Posts CRUD (`TEXT`, `IMAGE`, `POLL`, `MEME`, `QUESTION`), Cloudinary image uploads, keyset-paginated home/college feed, trending formula, comments/replies, likes, saved posts, profile editing, and TanStack Query on frontend.
3. **Phase 6 – Real-Time & Engagement**
   - Stories, notifications, WebSocket/STOMP chat, communities, and challenges (one Flyway migration each).
4. **Phase 7 – Safety & Operations**
   - Reports, moderation tools, admin console, and audit logs.
5. **Phase 8 – Testing & Security Review**
   - Expand unit/integration tests, add Playwright E2E and k6 load tests, Redis caching/rate limiting, Swagger/OpenAPI docs, CSP/security headers, and multi-tab refresh token coordination.
6. **Phase 9 – Deployment & Verification**
   - Deploy frontend (Vercel with `/api` rewrite), backend (Render/Railway), managed PostgreSQL, Redis, Cloudinary, and production SMTP; verify end-to-end.
