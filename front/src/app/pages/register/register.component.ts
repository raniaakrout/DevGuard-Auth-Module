import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { readApiError } from '../../core/http-error';

/**
 * Registration page.
 *
 * Sends POST /api/auth/register with exactly the fields of the backend
 * `RegisterRequest` DTO: email, username, password. Role is never sent:
 * self-registration always creates a USER account.
 * The validation rules below mirror the Jakarta annotations
 * (@Email, @Size) so most errors are caught before the network call.
 */
@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './register.component.html',
})
export class RegisterComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  /** No role field: the backend always creates USER accounts. */
  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    username: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(50)]],
    password: ['', [Validators.required, Validators.minLength(8)]],
  });

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);

    this.auth.register(this.form.getRawValue()).subscribe({
      next: (user) => {
        this.submitting.set(false);
        this.successMessage.set(
          `Account created for ${user.username}. Redirecting to sign in...`
        );
        this.form.reset({ email: '', username: '', password: '' });
        setTimeout(() => void this.router.navigate(['/login']), 1200);
      },
      error: (err) => {
        this.submitting.set(false);
        this.errorMessage.set(readApiError(err));
      },
    });
  }
}
