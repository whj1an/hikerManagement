// SEG3102 Project. Mark Chen, 300354734

import { Injectable, inject } from '@angular/core';
import { Observable, shareReplay } from 'rxjs';
import { ApiService } from '../core/api.service';
import { GeoPoint } from './map-provider';

/** GET /api/trails/{trailId}/route (D3 bonus, ViewTrailRoute). */
export interface TrailRoute {
  trailId: string;
  name: string;
  startingPoint: GeoPoint;
  route: GeoPoint[];
}

/** Loads trail routes once per trail: several hike cards often show the same trail. */
@Injectable({ providedIn: 'root' })
export class TrailRouteService {
  private readonly api = inject(ApiService);
  private readonly cache = new Map<string, Observable<TrailRoute>>();

  route(trailId: string): Observable<TrailRoute> {
    let route = this.cache.get(trailId);
    if (!route) {
      route = this.api.get<TrailRoute>(`trails/${encodeURIComponent(trailId)}/route`).pipe(shareReplay(1));
      this.cache.set(trailId, route);
    }
    return route;
  }
}
