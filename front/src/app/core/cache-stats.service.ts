import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { CacheStatsSnapshot } from './models';

/**
 * Reads the Caffeine JWK cache statistics exposed by the backend.
 *
 *   GET  /api/admin/cache/jwk/stats  ->  CacheStatsSnapshot   (ADMIN only)
 *   POST /api/admin/cache/jwk/clear  ->  204                  (ADMIN only)
 *
 * Important: both routes are restricted to the ADMIN role, so a plain USER
 * receives 403. There is no lighter-weight endpoint today.
 *
 * // TODO(integration): if every user must see the counters, the backend
 * // needs a less restrictive route. Nothing is invented here on purpose.
 */
@Injectable({ providedIn: 'root' })
export class CacheStatsService {
  private readonly http = inject(HttpClient);

  getStats(): Observable<CacheStatsSnapshot> {
    return this.http.get<CacheStatsSnapshot>('/api/admin/cache/jwk/stats');
  }

  clear(): Observable<void> {
    return this.http.post<void>('/api/admin/cache/jwk/clear', null);
  }
}
