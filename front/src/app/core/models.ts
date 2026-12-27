/**
 * TypeScript mirrors of the backend DTOs.
 *
 * Every interface below corresponds 1:1 to a Java record used by a REST
 * endpoint of the `devguard-auth` module. Field names are identical on
 * purpose: the JSON produced by Spring is consumed as-is, no mapping layer.
 *
 * Source files (do not change the backend, keep this file in sync instead):
 *   infra/.../RegisterRequest.java
 *   infra/.../LoginRequest.java
 *   infra/.../AuthTokens.java
 *   infra/.../CacheStatsSnapshot.java
 *   ws-rest/.../dto/AuthResponse.java
 *   infra/.../exception/... (see ApiError)
 */

/** Mirrors `net.devguard.auth.infra.Role`. */
export type Role = 'USER' | 'ADMIN';

/** POST /api/auth/register  ->  AuthResponse (201). No role: always USER. */
export interface RegisterRequest {
  email: string;
  username: string;
  password: string;
}

/** POST /api/auth/login  ->  AuthTokens (200) */
export interface LoginRequest {
  /** Either the email or the username. */
  emailOrUsername: string;
  password: string;
}

/** POST /api/auth/login and POST /api/auth/refresh response body. */
export interface AuthTokens {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  /** Access token lifetime in milliseconds. */
  expiresIn: number;
  /** Refresh token lifetime in milliseconds. */
  refreshExpiresIn: number;
}

/** GET /api/auth/me and POST /api/auth/register response body. */
export interface AuthResponse {
  id: number;
  email: string;
  username: string;
  role: Role;
  enabled: boolean;
  createdAt: string;
}

/** GET /api/admin/cache/jwk/stats response body (requires the ADMIN role). */
export interface CacheStatsSnapshot {
  hitCount: number;
  missCount: number;
  hitRate: number;
  loadCount: number;
  evictionCount: number;
  estimatedSize: number;
}

/** One public key of GET /api/.well-known/jwks.json (never any private part). */
export interface Jwk {
  kid: string;
  kty: string;
  alg: string;
  use: string;
  /** Base64URL-encoded RSA modulus. */
  n: string;
  /** Base64URL-encoded RSA public exponent. */
  e: string;
}

/** Response of GET /api/.well-known/jwks.json. */
export interface JwkSet {
  keys: Jwk[];
}

/** Body of PUT /api/auth/password (ws-rest `ChangePasswordRequest`). */
export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

/** Body of POST /api/auth/refresh (infra `RefreshTokenRequest`). */
export interface RefreshTokenRequest {
  refreshToken: string;
}

/** Body of POST /api/auth/forgot-password. */
export interface ForgotPasswordRequest {
  email: string;
}

/** Body of POST /api/auth/reset-password. */
export interface ResetPasswordRequest {
  token: string;
  newPassword: string;
}

/** GET /api/auth/oauth2/google/config — public, never contains the secret. */
export interface GoogleConfig {
  clientId: string;
  redirectUri: string;
  configured: boolean;
}

/** Body of POST /api/auth/oauth2/google. */
export interface GoogleLoginRequest {
  code: string;
}

/**
 * Error body returned by the backend's GlobalExceptionHandler.
 * Only the fields below are read by this application.
 */
export interface ApiError {
  status?: number;
  message?: string;
  errorCode?: string;
  /** Present for bean-validation failures: { fieldName: message }. */
  details?: Record<string, string>;
}
