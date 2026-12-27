import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { clearRememberedDestination } from './login-redirect';
import {
  AuthResponse,
  AuthTokens,
  ChangePasswordRequest,
  ForgotPasswordRequest,
  GoogleConfig,
  GoogleLoginRequest,
  LoginRequest,
  RegisterRequest,
  ResetPasswordRequest,
} from './models';

/**
 * Base path of the backend. It is served by the Angular dev proxy
 * (see `proxy.conf.json` + `angular.json`), so no CORS configuration is
 * needed while developing.
 *
 * Integration point: for a production build, either serve this app behind
 * the same origin as the API or change this value to the full backend URL
 * (for example 'http://localhost:8080/api').
 */
const API = '/api';

/** localStorage keys used to keep the session between page reloads. */
const ACCESS_TOKEN_KEY = 'devguard.accessToken';
const REFRESH_TOKEN_KEY = 'devguard.refreshToken';

/**
 * Owns everything about the user session: registration, login, logout and
 * the currently stored JWT.
 *
 * It does NOT attach the token to outgoing requests — that is the job of
 * `auth.interceptor`. It does NOT poll the cache — that is `cache-stats.service`.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);

  /** Reactive copy of the access token; `null` means "not logged in". */
  readonly accessToken = signal<string | null>(localStorage.getItem(ACCESS_TOKEN_KEY));

  /** Reactive copy of the logged-in user, loaded by `loadCurrentUser()`. */
  readonly currentUser = signal<AuthResponse | null>(null);

  register(request: RegisterRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${API}/auth/register`, request);
  }

  /** Stores the returned tokens so every later request is authenticated. */
  login(request: LoginRequest): Observable<AuthTokens> {
    return this.http.post<AuthTokens>(`${API}/auth/login`, request).pipe(
      tap((tokens) => this.saveSession(tokens))
    );
  }

  /** POST /api/auth/forgot-password — always accepted (no account enumeration). */
  forgotPassword(request: ForgotPasswordRequest): Observable<void> {
    return this.http.post<void>(`${API}/auth/forgot-password`, request);
  }

  /** POST /api/auth/reset-password — single-use token from the email link. */
  resetPassword(request: ResetPasswordRequest): Observable<void> {
    return this.http.post<void>(`${API}/auth/reset-password`, request);
  }

  /** GET /api/auth/oauth2/google/config — tells the front if Google is set up. */
  googleConfig(): Observable<GoogleConfig> {
    return this.http.get<GoogleConfig>(`${API}/auth/oauth2/google/config`);
  }

  /** POST /api/auth/oauth2/google — returns our own JWTs, signed by auth_guard. */
  googleLogin(request: GoogleLoginRequest): Observable<AuthTokens> {
    return this.http.post<AuthTokens>(`${API}/auth/oauth2/google`, request).pipe(
      tap((tokens) => this.saveSession(tokens))
    );
  }

  /** GET /api/auth/me — used by the dashboard to display the current user. */
  loadCurrentUser(): Observable<AuthResponse> {
    return this.http.get<AuthResponse>(`${API}/auth/me`).pipe(
      tap((user) => this.currentUser.set(user))
    );
  }

  /**
   * POST /api/auth/logout — revokes the refresh tokens on the server.
   * The access token simply expires on its own (stateless design).
   */
  logout(): Observable<void> {
    return this.http.post<void>(`${API}/auth/logout`, null).pipe(
      tap(() => {
        this.clearSession();
        // The next sign-in asks for a destination again.
        clearRememberedDestination();
      })
    );
  }

  /**
   * POST /api/auth/refresh — public route, exchanges the stored refresh
   * token for a brand new pair. Saves the new tokens on success.
   */
  refreshTokens(): Observable<AuthTokens> {
    const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY);
    return this.http
      .post<AuthTokens>(`${API}/auth/refresh`, { refreshToken })
      .pipe(tap((tokens) => this.saveSession(tokens)));
  }

  /** PUT /api/auth/password — authenticated, revokes all refresh tokens. */
  changePassword(request: ChangePasswordRequest): Observable<void> {
    return this.http.put<void>(`${API}/auth/password`, request);
  }

  /** DELETE /api/auth/account — authenticated, closes the session too. */
  deleteAccount(): Observable<void> {
    return this.http.delete<void>(`${API}/auth/account`).pipe(
      tap(() => this.clearSession())
    );
  }

  /** True when a refresh token is available for POST /api/auth/refresh. */
  hasRefreshToken(): boolean {
    return localStorage.getItem(REFRESH_TOKEN_KEY) !== null;
  }

  isLoggedIn(): boolean {
    return this.accessToken() !== null;
  }

  /** Called when the API answers 401: the stored token is no longer valid. */
  clearSession(): void {
    localStorage.removeItem(ACCESS_TOKEN_KEY);
    localStorage.removeItem(REFRESH_TOKEN_KEY);
    this.accessToken.set(null);
    this.currentUser.set(null);
  }

  private saveSession(tokens: AuthTokens): void {
    localStorage.setItem(ACCESS_TOKEN_KEY, tokens.accessToken);
    localStorage.setItem(REFRESH_TOKEN_KEY, tokens.refreshToken);
    this.accessToken.set(tokens.accessToken);
  }
}
