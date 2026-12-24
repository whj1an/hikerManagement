// SEG3102 Project. Mark Chen, 300354734

import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../core/api.service';
import {
  CancelHikeResult,
  CreateHikeRequest,
  CreateHikeResult,
  HikeJobResult,
  HikeSearch,
  HikeSummary,
  SignUpResult,
  TrailSummary,
} from '../core/models';

/** Calls of the hike use cases: Browse Hikes, Create Hike, Cancel Hike (and the trails for Create Hike). */
@Injectable({ providedIn: 'root' })
export class HikeService {
  private readonly api = inject(ApiService);

  browse(search: HikeSearch = {}): Observable<HikeSummary[]> {
    return this.api.get<HikeSummary[]>('hikes', { ...search });
  }

  create(request: CreateHikeRequest): Observable<CreateHikeResult> {
    return this.api.post<CreateHikeResult>('hikes', request);
  }

  cancel(hikeId: string, reason: string): Observable<CancelHikeResult> {
    return this.api.post<CancelHikeResult>(`hikes/${encodeURIComponent(hikeId)}/cancellation`, { reason });
  }

  signUp(hikeId: string): Observable<SignUpResult> {
    return this.api.post<SignUpResult>(`hikes/${encodeURIComponent(hikeId)}/sign-ups`);
  }

  cancelSignUp(signUpId: string): Observable<unknown> {
    return this.api.delete(`sign-ups/${encodeURIComponent(signUpId)}`);
  }

  runJob(job: 'close' | 'remind'): Observable<HikeJobResult> {
    return this.api.post<HikeJobResult>(`admin/hike-jobs/${job}`);
  }

  trails(): Observable<TrailSummary[]> {
    return this.api.get<TrailSummary[]>('trails');
  }
}
