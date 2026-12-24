# Status (24 Dec 2026)
Phase 1: done. V1 migration ran on PostgreSQL 16.16 with psql.
Phase 2: code written, NOT compiled or tested (Maven Central unreachable where it was written).
- Config, security (JWT, BCrypt, CORS), error handling, health check
- Entities/repositories: College, User, RefreshToken, Post. Others arrive with their features.
- 2 integration tests and GitHub Actions workflow
Pending: first CI run; Redis, Swagger, rate limits; Phases 3-9.
Not deployed.
Run tests: mvn -f backend/pom.xml verify (needs JDK 21, Maven, Docker)
