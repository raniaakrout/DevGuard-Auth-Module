import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { readApiError } from '../../core/http-error';
import { redirectAfterLogin } from '../../core/login-redirect';

const EXPECTED_STATE = 'devguard-google';

/** Google redirects here with ?code=... ; we exchange it for our own JWTs. */
@Component({
  selector: 'app-oauth2-callback',
  imports: [RouterLink],
  templateUrl: './oauth2-callback.component.html',
})
export class Oauth2CallbackComponent {
  private readonly route = inject(ActivatedRoute);
  private readonly auth = inject(AuthService);

  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);

  constructor() {
    const params = this.route.snapshot.queryParamMap;
    const code = params.get('code');
    const error = params.get('error');

    if (error || !code) {
      this.loading.set(false);
      this.errorMessage.set(error ? `Google sign-in failed: ${error}` : 'Missing Google authorization code.');
      return;
    }
    if (params.get('state') !== EXPECTED_STATE) {
      this.loading.set(false);
      this.errorMessage.set('Invalid Google sign-in state.');
      return;
    }

    this.auth.googleLogin({ code }).subscribe({
      next: (tokens) => {
        this.loading.set(false);
        redirectAfterLogin(tokens);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(readApiError(err));
      },
    });
  }
}
