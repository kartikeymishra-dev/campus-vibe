# Status (24 Dec 2026)
Phase 1: done. V1 migration ran on PostgreSQL 16.16 with psql.
Phase 2: done. User reported no errors (not verified by the author).
- Config, security (JWT, BCrypt, CORS), error handling, health check
- Entities/repositories: College, User, RefreshToken, Post. Others arrive with their features.
- 2 integration tests and GitHub Actions workflow
Pending: Redis, Swagger, rate limits; Phases 4-9.
Phase 3: done. Type check, production build and 2 component tests pass. Layouts not visually checked. ESLint, shadcn CLI setup, TanStack Query, Axios, forms and protected routes still to add.
Not deployed.
Run tests: mvn -f backend/pom.xml verify (needs JDK 21, Maven, Docker)

## Phase 4 (authentication)
Frontend: type check, build and 3 tests pass. Backend: written, NOT compiled or tested here; run CI.
Done: register, email verification, login, logout, refresh rotation, CSRF, per-email rate limit, protected routes.
Pending: forgot/reset password, admin approval, per-IP rate limit, account deactivation/deletion, session list, role-based routes.
Before real use, add your college: INSERT INTO colleges(name,email_domains) VALUES ('Your College','{yourcollege.edu}');
Deployment: add an /api rewrite to the backend ABOVE the catch-all in frontend/vercel.json.
Local email: any SMTP catcher on port 1025 (for example Mailpit). Set SECURE_COOKIE=false if your browser drops the cookie on http://localhost.
