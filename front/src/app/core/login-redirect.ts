import { environment } from '../../environments/environment';
import { AuthTokens } from './models';

/**
 * Shared post-login navigation for the password form and the Google callback.
 *
 * After a successful sign-in the user picks a destination on `/post-login`
 * (DevGuard dashboard or AMI 1). The choice can be remembered, in which case
 * later sign-ins skip that page entirely. Signing out forgets it.
 *
 * The JWTs travel to AMI 1 in the URL fragment (never in the query string),
 * exactly as agreed in the integration contract.
 */

/** Where a signed-in user wants to land. */
export type PostLoginDestination = 'dashboard' | 'ami';

/** localStorage key of the remembered destination (survives sessions). */
const DESTINATION_KEY = 'devguard.postLoginDestination';

/**
 * sessionStorage key of the tokens awaiting the choice. The move to
 * `/post-login` is a full page load, so the pair cannot stay in memory.
 */
const PENDING_TOKENS_KEY = 'devguard.pendingTokens';

/** AMI 1 base URL, or null when the integration is switched off. */
export function ami1Url(): string | null {
  const url = environment.ami1RedirectUrl?.trim();
  return url ? url : null;
}

/** The destination remembered by an earlier sign-in, if any. */
export function rememberedDestination(): PostLoginDestination | null {
  const value = localStorage.getItem(DESTINATION_KEY);
  return value === 'dashboard' || value === 'ami' ? value : null;
}

/** Remembers the destination, or forgets it when `null` is given. */
export function rememberDestination(destination: PostLoginDestination | null): void {
  if (destination === null) {
    localStorage.removeItem(DESTINATION_KEY);
  } else {
    localStorage.setItem(DESTINATION_KEY, destination);
  }
}

/** Called on sign-out: the next sign-in asks for a destination again. */
export function clearRememberedDestination(): void {
  rememberDestination(null);
}

/** Parks the tokens for `/post-login`, which reads them after the reload. */
function parkTokens(tokens: AuthTokens): void {
  sessionStorage.setItem(PENDING_TOKENS_KEY, JSON.stringify(tokens));
}

/** The tokens parked by {@link redirectAfterLogin}, or null on a cold visit. */
export function takePendingTokens(): AuthTokens | null {
  const raw = sessionStorage.getItem(PENDING_TOKENS_KEY);
  if (raw === null) {
    return null;
  }
  try {
    return JSON.parse(raw) as AuthTokens;
  } catch {
    sessionStorage.removeItem(PENDING_TOKENS_KEY);
    return null;
  }
}

/** Hands the session over to AMI 1 in the URL fragment. */
export function goToAmi1(tokens: AuthTokens): void {
  const base = ami1Url();
  if (!base) {
    window.location.href = '/dashboard';
    return;
  }

  const fragment = new URLSearchParams({
    access_token: tokens.accessToken,
    refresh_token: tokens.refreshToken,
    expires_in: String(tokens.expiresIn ?? 900),
    token_type: tokens.tokenType || 'Bearer',
  });
  window.location.href = `${base.replace(/\/$/, '')}/#${fragment.toString()}`;
}

/**
 * Entry point called by the sign-in page and by the Google callback once
 * `AuthService` has stored the tokens.
 *
 *  • AMI 1 not configured   -> straight to the dashboard (previous behaviour)
 *  • destination remembered -> straight there, no question asked
 *  • otherwise              -> park the tokens and open the choice page
 */
export function redirectAfterLogin(tokens: AuthTokens): void {
  const destination = rememberedDestination();

  if (!ami1Url() || destination === 'dashboard') {
    window.location.href = '/dashboard';
    return;
  }

  if (destination === 'ami') {
    goToAmi1(tokens);
    return;
  }

  parkTokens(tokens);
  window.location.href = '/post-login';
}
