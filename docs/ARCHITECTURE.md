# Campus Vibe architecture
React SPA (Vercel) → /api/v1 and /ws → Spring Boot modular monolith (Render/Railway) → PostgreSQL, Redis, Cloudinary, email.

## Stack
Java 21, Spring Boot 4.1 (3.x is past free support), Maven, Flyway. React 19, TypeScript, Vite, Tailwind, shadcn/ui.

## Layout
    backend/src/main/java/app/campusvibe/{auth,user,post,feed,comment,like,follow,story,chat,community,notification,challenge,moderation,admin,common,config}
    frontend/src/{app,features,components,lib}
Each module: controller → service → repository, with DTOs at the edge.

## Decisions
- Access JWT (15 min) held in memory; rotating refresh token in an HttpOnly cookie, stored hashed; reuse revokes the family.
- Proxy /api through Vercel so the cookie is first-party. WebSocket connects directly and authenticates in the STOMP CONNECT frame.
- CSRF token on cookie-authenticated endpoints.
- Keyset pagination on (created_at, id). Start Hikari at 10 connections and tune from load tests.
- Trending: (likes + 2×comments + 3×shares) / (age_hours + 2)^1.5, last 72 hours only.
- Authorization in services: college scope, ownership, blocks.
- One instance at first, so no Redis Pub/Sub yet.

## Roadmap
1. Design and core schema
2. Backend foundation
3. Frontend foundation
4. Authentication
5. Posts, feed, images, comments, follows, profiles, explore
6. Stories, notifications, chat, communities, challenges (a migration each)
7. Reports, moderation, admin, audit logs
8. Unit, integration, Playwright and k6 tests; security review
9. Deployment and verification
