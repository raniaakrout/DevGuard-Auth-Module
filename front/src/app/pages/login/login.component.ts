import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { readApiError } from '../../core/http-error';
import { redirectAfterLogin } from '../../core/login-redirect';
import { GoogleConfig } from '../../core/models';

/**
 * Sign-in page.
 *
 * Sends POST /api/auth/login with the backend `LoginRequest` DTO:
 * `{ emailOrUsername, password }`. On success the returned JWTs are stored
 * by `AuthService` and we move to the dashboard.
 */
@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './login.component.html',
})
export class LoginComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);

  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly googleConfig = signal<GoogleConfig | null>(null);

  constructor() {
    this.auth.googleConfig().subscribe({
      next: (config) => this.googleConfig.set(config),
      error: () => this.googleConfig.set(null),
    });
  }

  readonly form = this.fb.nonNullable.group({
    emailOrUsername: ['', Validators.required],
    password: ['', Validators.required],
  });

  /** Redirect to Google; the callback page exchanges the code for OUR JWTs. */
  signInWithGoogle(): void {
    const config = this.googleConfig();
    if (!config?.configured) {
      return;
    }

    const params = new URLSearchParams({
      client_id: config.clientId,
      redirect_uri: config.redirectUri,
      response_type: 'code',
      scope: 'openid email profile',
      access_type: 'online',
      state: 'devguard-google',
    });
    window.location.href = `https://accounts.google.com/o/oauth2/v2/auth?${params.toString()}`;
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting.set(true);
    this.errorMessage.set(null);

    this.auth.login(this.form.getRawValue()).subscribe({
      next: (tokens) => {
        this.submitting.set(false);

        redirectAfterLogin(tokens);
      },
      error: (err) => {
        this.submitting.set(false);
        this.errorMessage.set(readApiError(err));
      },
    });
  }
}
