# DevGuard Auth — Frontend

Angular UI for the `devguard-auth` module. Three pages: **Register**, **Login**, **Dashboard**.

Everything on the dashboard is **button-driven**: nothing refreshes by itself, so when a counter
moves you know exactly which click caused it.

- DevGuard shared visual theme (warm linen, deep teal, terracotta accents)
- No WebSocket, **no polling** — the JWK cache counters are re-read right after each click
- Calls only endpoints that exist in the backend. Nothing is invented.

---

## 1. Requirements

| | |
|---|---|
| Node | 20.19+ (tested with Node 24) |
| Backend | `mvn spring-boot:run` on `http://localhost:8080` (context path `/api`) |
| Database | PostgreSQL on `localhost:5432` (required by the backend) |

## 2. Run

```bash
cd front
npm install
npm start          # http://localhost:4200
```

`npm start` already loads `proxy.conf.json` (declared in `angular.json`), so **every `/api` call is
proxied to `http://localhost:8080`** — no CORS setup, nothing to configure on the backend.

Production build:

```bash
npm run build      # output: front/dist/front
```

For a production build there is no dev proxy: either serve the app behind the same origin as the
API, or change the `API` constant in `src/app/core/auth.service.ts` to the full backend URL.

## 3. Pages

### Register — `/register`
Form `email`, `username`, `password`, `role` → `POST /api/auth/register`.

### Login — `/login`
Form `emailOrUsername`, `password` → `POST /api/auth/login`. Stores both tokens, then navigates
to the dashboard.

### Dashboard — `/dashboard` (protected by `authGuard`)

| UI element | Endpoint | Moves the cache counters? |
|---|---|---|
| **Show my details** | `GET /api/auth/me` | ✅ yes |
| **Refresh counters** | `GET /api/admin/cache/jwk/stats` | ✅ yes (it is authenticated too) |
| **Refresh tokens** | `POST /api/auth/refresh` | ✅ yes (+2 — the interceptor still sends the JWT) |
| **Change password** | `PUT /api/auth/password` | ✅ yes |
| **Clear JWK cache** | `POST /api/admin/cache/jwk/clear` | ✅ yes |
| **View JWKS** | `GET /api/.well-known/jwks.json` | ✅ yes (+1 — public route, but the JWT is attached) |
| **Delete account** | `DELETE /api/auth/account` | ✅ yes, but the session ends immediately |
| **Sign out** | `POST /auth/logout` | ✅ yes, but the session ends immediately |

### Why the numbers move

Every request that **carries a structurally valid JWT** passes through `JwtAuthenticationFilter`,
which resolves `kid → PublicKey` through the Caffeine JWK cache. That is a cache **hit** (or a
**miss** the first time). The dashboard re-reads the counters straight after the call and shows a
`+n` badge on the tile that changed.

> A request **without** a token never reaches the cache — that is the only case that leaves the
> counters untouched.

> The `GET /api/admin/cache/jwk/stats` call is itself authenticated, so it contributes one hit of
> its own — visible in the numbers, and documented rather than hidden.

**User details are behind a button** on purpose: `GET /api/auth/me` is an authenticated call, so
pressing it is itself a demonstration of the cache behaviour.

## 4. Response shapes

```jsonc
// POST /api/auth/login
{ "accessToken": "…", "refreshToken": "…", "tokenType": "Bearer",
  "expiresIn": 900000, "refreshExpiresIn": 604800000 }

// GET /api/auth/me
{ "id": 5, "email": "alice@devguard.test", "username": "alice",
  "role": "USER", "enabled": true, "createdAt": null }

// GET /api/admin/cache/jwk/stats
{ "hitCount": 44, "missCount": 4, "hitRate": 0.916,
  "loadCount": 4, "evictionCount": 1, "estimatedSize": 1 }

// GET /api/.well-known/jwks.json
{ "keys": [ { "kid": "…", "kty": "RSA", "alg": "RS256", "use": "sig", "n": "…", "e": "AQAB" } ] }
```

> **Note:** `/api/auth/me` returns `createdAt: null` — the JWT claims do not carry that field.
> The dashboard renders an empty value; this is expected, not a bug.

## 5. Files

```
src/app/
├── app.component.{ts,html,css}      # shell: top navigation + <router-outlet>
├── app.routes.ts                    # /login, /register, /dashboard (guarded)
├── app.config.ts                    # router + HttpClient + auth interceptor
├── core/                            # no UI here
│   ├── models.ts                    # 1:1 mirrors of the Java DTOs
│   ├── auth.service.ts              # register/login/refresh/me/password/delete/logout
│   ├── cache-stats.service.ts       # GET stats + POST clear
│   ├── jwks.service.ts              # GET the public JWKS document
│   ├── auth.interceptor.ts          # adds the Authorization header
│   ├── auth.guard.ts                # keeps anonymous users off /dashboard
│   └── http-error.ts                # HttpErrorResponse → displayable message
└── pages/
    ├── register/                    # POST /api/auth/register
    ├── login/                       # POST /api/auth/login
    └── dashboard/                   # every remaining API, as buttons
```

Rule of thumb: **one service per concern, one component per page.**

## 6. Things you should know

1. **Cache statistics require the ADMIN role.** `CacheStatsController` is annotated
   `@PreAuthorize("hasRole('ADMIN')")`, so a plain `USER` gets **403** → warning banner.
   → Register with the **ADMIN** role to see the counters.
2. **The role selector on registration mirrors the backend.** `RegisterRequest.role` is a real
   backend field that accepts `ADMIN`. Whether self-service admin registration should be allowed
   is a backend decision, not a frontend one.
3. **Session storage:** `localStorage` keys `devguard.accessToken` / `devguard.refreshToken`.
   The access token expires after **15 minutes**; the next request then returns 401.
4. **No automatic token refresh yet** — press **Refresh tokens** before the access token expires.
5. **Deleting the account or signing out** navigates away immediately, so the counters cannot be
   re-read afterwards (the token is dropped with the session).
6. **The backend was not modified.** Not a single Java file was touched.

## 7. Integration points (for other modules)

| Topic | Where |
|---|---|
| Auto-refresh the access token on 401 | `AuthService` — `// TODO(integration)` |
| Plug this UI into another module | change the `API` constant in `core/auth.service.ts` + `core/cache-stats.service.ts`, or point `proxy.conf.json` at it |
| Keep DTOs in sync | `core/models.ts` mirrors the Java records 1:1 |
| Lighter stats route for non-admin users | needs a new backend endpoint — none exists today |

Grep for `TODO(integration)` in `src/` to find every hook point.
