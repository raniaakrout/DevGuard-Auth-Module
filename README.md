# DevGuard Auth Module

Authentication module of the **DevGuard** vulnerability detection platform: register, login,
RS256 JWT, refresh tokens, password reset, Google OAuth, JWKS.

Built with the **Pyramid Architecture** (Maven multi-module, Spring Boot + Angular).

## Architecture

```
        app  ──────────────►  ws-rest        (HTTP layer: controllers)
         │                        │
         │                        ▼
         │                   service-api     (service interfaces)
         │                        │
         ▼                        ▼
      dal-api  ◄────────────  service-impl    (business logic, JWT, Caffeine cache)
         │
         ▼
       infra                   (entities, DTOs, enums, exceptions — no dependencies)
```

Modules only point **downward**; nothing below ever imports something above.
`dal-jpa` implements `dal-api` against PostgreSQL. `dal-mongodb`, `dal-messaging`,
`ws-grpc`, `service-rest-cli` and `service-grpc-cli` are reserved slots.
ArchUnit tests enforce these boundaries.

## How a request travels

```
HTTP  →  JwtAuthenticationFilter (kid → PublicKey via Caffeine)
      →  ws-rest controller
      →  service-impl (business rules, signs/verifies JWT)
      →  dal-api interface  →  dal-jpa  →  PostgreSQL
      →  DTO from infra back up to the client
```

`front/` (Angular) talks only to `/api/**`; the cache counters shown on the dashboard come from
`GET /api/admin/cache/jwk/stats`.

## Build & run

```bash
mvn clean verify                                   # build + tests
cp .env.example .env                               # then fill your values
. .\env.local.ps1                                  # load .env into the terminal
java -jar app/target/devguard-auth-app-1.0.0-SNAPSHOT.jar
npm --prefix front start                           # front on :4201
```

Configuration lives in `.env` (never committed) — database, JWT key id, Google OAuth, SMTP.
Swagger UI: `http://localhost:8080/api/swagger-ui.html`
