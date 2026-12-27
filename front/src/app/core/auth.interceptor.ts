import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from './auth.service';

/**
 * Adds `Authorization: Bearer <jwt>` to every outgoing request as soon as
 * an access token is stored. Public endpoints (register, login) simply
 * receive no header because there is no token yet.
 *
 * Registered in `app.config.ts` via `provideHttpClient(withInterceptors(...))`.
 */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const token = inject(AuthService).accessToken();

  if (!token) {
    return next(request);
  }

  return next(
    request.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
  );
};
