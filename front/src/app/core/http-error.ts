import { HttpErrorResponse } from '@angular/common/http';
import { ApiError } from './models';

/**
 * Turns any HTTP failure into a message that can be shown to the user.
 *
 * The backend answers with an `ApiError` JSON body for every domain
 * exception (see `GlobalExceptionHandler` in the `app` module), so we
 * simply surface `message` plus the per-field validation details.
 */
export function readApiError(error: unknown): string {
  if (!(error instanceof HttpErrorResponse)) {
    return 'Unexpected error, please try again.';
  }

  // Network failure: the backend is not reachable.
  if (error.status === 0) {
    return 'Cannot reach the authentication server. Is the backend running on http://localhost:8080 ?';
  }

  const body = error.error as ApiError | undefined;

  if (body?.details) {
    return Object.values(body.details).join(' ');
  }

  if (body?.message) {
    return body.message;
  }

  return `Request failed with status ${error.status}.`;
}
