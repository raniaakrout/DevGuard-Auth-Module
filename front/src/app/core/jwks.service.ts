import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { JwkSet } from './models';

/**
 * Public JWKS discovery document.
 *
 *   GET /api/.well-known/jwks.json  ->  JwkSet   (no authentication)
 *
 * This is the list of public keys the backend uses to sign tokens. The
 * frontend only displays it — it never verifies JWTs by itself.
 */
@Injectable({ providedIn: 'root' })
export class JwksService {
  private readonly http = inject(HttpClient);

  getJwks(): Observable<JwkSet> {
    return this.http.get<JwkSet>('/api/.well-known/jwks.json');
  }
}
