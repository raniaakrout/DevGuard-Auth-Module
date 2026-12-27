import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe, JsonPipe, UpperCasePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { Observable } from 'rxjs';
import { AuthService } from '../../core/auth.service';
import { CacheStatsService } from '../../core/cache-stats.service';
import { JwksService } from '../../core/jwks.service';
import { readApiError } from '../../core/http-error';
import { CacheStatsSnapshot, JwkSet } from '../../core/models';

/**
 * Protected page.
 *
 * Nothing runs automatically here: every number on the screen moves because
 * the user pressed a button.
 *
 *   • "Show my details"  -> GET  /api/auth/me
 *   • "Refresh tokens"   -> POST /api/auth/refresh      (public, no JWK lookup)
 *   • "Change password"  -> PUT  /api/auth/password
 *   • "Clear JWK cache"  -> POST /api/admin/cache/jwk/clear
 *   • "View JWKS"        -> GET  /api/.well-known/jwks.json  (public, no JWK lookup)
 *   • "Delete account"   -> DELETE /api/auth/account
 *   • "Sign out"         -> POST /api/auth/logout
 *
 * Every AUTHENTICATED call resolves `kid -> PublicKey` through the Caffeine
 * JWK cache, so hit/miss move. The counters are re-read straight after, so
 * the change is visible on the same click.
 */
@Component({
  selector: 'app-dashboard',
  imports: [ReactiveFormsModule, DatePipe, DecimalPipe, JsonPipe, UpperCasePipe],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.css',
})
export class DashboardComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly cacheStats = inject(CacheStatsService);
  private readonly jwksService = inject(JwksService);
  private readonly router = inject(Router);

  /** Loaded on demand only, through the "Show my details" button. */
  readonly user = this.auth.currentUser;
  readonly showDetails = signal(false);
  readonly loadingUser = signal(false);
  readonly userError = signal<string | null>(null);

  /** JWK cache counters. */
  readonly stats = signal<CacheStatsSnapshot | null>(null);
  readonly statsError = signal<string | null>(null);
  readonly lastUpdated = signal<Date | null>(null);
  /** Difference caused by the previous refresh, so the change is visible. */
  readonly hitDelta = signal(0);
  readonly missDelta = signal(0);

  /** Feedback for the action buttons. */
  readonly busy = signal<string | null>(null);
  readonly message = signal<string | null>(null);
  readonly actionError = signal<string | null>(null);

  /** Panels opened by buttons. */
  readonly showPasswordForm = signal(false);
  readonly showJwks = signal(false);
  readonly jwks = signal<JwkSet | null>(null);

  readonly passwordForm = this.fb.nonNullable.group({
    currentPassword: ['', [Validators.required, Validators.minLength(8)]],
    newPassword: ['', [Validators.required, Validators.minLength(8)]],
  });

  ngOnInit(): void {
    // One initial sample; after that the counters only move on a button click.
    this.refreshStats();
  }

  /* ------------------------------------------------------------------ */
  /* Cache counters                                                      */
  /* ------------------------------------------------------------------ */

  refreshStats(): void {
    this.cacheStats.getStats().subscribe({
      next: (snapshot) => {
        const previous = this.stats();
        this.hitDelta.set(previous ? snapshot.hitCount - previous.hitCount : 0);
        this.missDelta.set(previous ? snapshot.missCount - previous.missCount : 0);
        this.stats.set(snapshot);
        this.statsError.set(null);
        this.lastUpdated.set(new Date());
      },
      error: (err) => {
        this.stats.set(null);
        this.statsError.set(readApiError(err));
      },
    });
  }

  /* ------------------------------------------------------------------ */
  /* User details (button)                                               */
  /* ------------------------------------------------------------------ */

  toggleDetails(): void {
    const opening = !this.showDetails();
    this.showDetails.set(opening);
    if (!opening) {
      return;
    }

    this.loadingUser.set(true);
    this.userError.set(null);

    this.authenticated('details', this.auth.loadCurrentUser(), () => {
      this.loadingUser.set(false);
    }, (err) => {
      this.loadingUser.set(false);
      this.userError.set(readApiError(err));
    });
  }

  /* ------------------------------------------------------------------ */
  /* Action buttons                                                      */
  /* ------------------------------------------------------------------ */

  /** POST /api/auth/refresh — public route, so the JWK cache is NOT touched. */
  refreshTokens(): void {
    if (!this.auth.hasRefreshToken()) {
      this.actionError.set('No refresh token stored. Please sign in again.');
      return;
    }

    this.authenticated(
      'refresh',
      this.auth.refreshTokens(),
      (tokens) => {
        const minutes = Math.round(tokens.expiresIn / 60000);
        this.message.set(`New access token issued, valid ${minutes} minutes.`);
      },
      undefined,
      false // public endpoint: no `kid` lookup, counters must not move
    );
  }

  /** PUT /api/auth/password — authenticated. */
  submitPassword(): void {
    if (this.passwordForm.invalid) {
      this.passwordForm.markAllAsTouched();
      return;
    }

    this.authenticated('password', this.auth.changePassword(this.passwordForm.getRawValue()), () => {
      this.showPasswordForm.set(false);
      this.passwordForm.reset({ currentPassword: '', newPassword: '' });
      this.message.set('Password changed. All refresh tokens were revoked.');
    });
  }

  /** POST /api/admin/cache/jwk/clear — authenticated, ADMIN only. */
  clearCache(): void {
    this.authenticated('clear', this.cacheStats.clear(), () => {
      this.message.set('JWK cache cleared. The next token check reloads the key from the database.');
    });
  }

  /** GET /api/.well-known/jwks.json — public route, so no JWK lookup. */
  loadJwks(): void {
    this.showJwks.set(true);
    this.jwks.set(null);

    this.authenticated('jwks', this.jwksService.getJwks(), (document) => {
      this.jwks.set(document);
    }, (err) => {
      this.showJwks.set(false);
      this.actionError.set(readApiError(err));
    }, false); // public endpoint: counters must not move
  }

  /** DELETE /api/auth/account — authenticated, but ends the session. */
  deleteAccount(): void {
    if (!window.confirm('Delete your account permanently? This cannot be undone.')) {
      return;
    }

    // No counter refresh afterwards: the token is dropped with the session.
    this.authenticated('delete', this.auth.deleteAccount(), () => {
      this.router.navigate(['/login']);
    }, undefined, false);
  }

  /** POST /api/auth/logout — authenticated, but ends the session. */
  logout(): void {
    this.authenticated('logout', this.auth.logout(), () => {
      this.router.navigate(['/login']);
    }, undefined, false);
  }

  togglePasswordForm(): void {
    this.showPasswordForm.set(!this.showPasswordForm());
    this.message.set(null);
    this.actionError.set(null);
  }

  /* ------------------------------------------------------------------ */

  /**
   * Runs a request that may need a valid JWT, shows feedback, and — unless
   * `refreshAfter` is false — re-reads the cache counters right away.
   *
   * The counters are refreshed even on failure: `JwtAuthenticationFilter`
   * already resolved the key through the cache before rejecting the call.
   */
  private authenticated<T>(
    label: string,
    request$: Observable<T>,
    onDone: (value: T) => void,
    onError?: (err: unknown) => void,
    refreshAfter = true
  ): void {
    this.busy.set(label);
    this.message.set(null);
    this.actionError.set(null);

    request$.subscribe({
      next: (value) => {
        this.busy.set(null);
        onDone(value);
        if (refreshAfter) {
          this.refreshStats();
        }
      },
      error: (err) => {
        this.busy.set(null);
        if (onError) {
          onError(err);
        } else {
          this.actionError.set(readApiError(err));
        }
        if (refreshAfter) {
          this.refreshStats();
        }
      },
    });
  }
}
