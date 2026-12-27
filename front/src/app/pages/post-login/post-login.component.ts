import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import {
  ami1Url,
  goToAmi1,
  rememberDestination,
  takePendingTokens,
  type PostLoginDestination,
} from '../../core/login-redirect';

/**
 * Intermediate page shown right after a successful sign-in.
 *
 * The session is already stored by `AuthService` before we get here, so both
 * choices work without asking for the password again:
 *
 *   • DevGuard dashboard -> stay on this app (SPA navigation, no reload)
 *   • AMI 1               -> full navigation, JWTs forwarded in the fragment
 *
 * Ticking "don't ask me again" stores the choice; `redirectAfterLogin()` then
 * skips this page on the next sign-in. Signing out forgets the choice.
 */
@Component({
  selector: 'app-post-login',
  imports: [RouterLink],
  templateUrl: './post-login.component.html',
  styleUrl: './post-login.component.css',
})
export class PostLoginComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /** AMI 1 base URL, or null when the integration is switched off. */
  readonly amiUrl = ami1Url();

  /** Tokens parked by `redirectAfterLogin()`; null on a cold visit. */
  private readonly tokens = takePendingTokens();

  /** "Don't ask me again". */
  readonly remember = signal(false);

  /** True when AMI 1 is shown but cannot be reached from this tab. */
  readonly amiUnavailable = this.tokens === null;

  openDashboard(): void {
    this.rememberIfNeeded('dashboard');
    void this.router.navigate(['/dashboard']);
  }

  openAmi1(): void {
    if (this.tokens === null) {
      return;
    }
    this.rememberIfNeeded('ami');
    goToAmi1(this.tokens);
  }

  toggleRemember(event: Event): void {
    this.remember.set((event.target as HTMLInputElement).checked);
  }

  private rememberIfNeeded(destination: PostLoginDestination): void {
    if (this.remember()) {
      rememberDestination(destination);
    }
  }
}
