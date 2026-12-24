// SEG3102 Project. Haojian Wang, 300411829

import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../core/api.service';
import {
  HikerDetails,
  HikerIdResult,
  HikerProfile,
  LeaderCertification,
  MembershipStatus,
  RegisterHikerRequest,
} from './hiker.models';

// Calls of Register Hiker and Update Hiker.
@Injectable({ providedIn: 'root' })
export class HikerService {
  private readonly api = inject(ApiService);

  register(request: RegisterHikerRequest): Observable<HikerIdResult> {
    return this.api.post<HikerIdResult>('hikers', request);
  }

  get(hikerId: string): Observable<HikerDetails> {
    return this.api.get<HikerDetails>('hikers/' + encodeURIComponent(hikerId));
  }

  // Administrator only.
  findByEmail(email: string): Observable<HikerDetails> {
    return this.api.get<HikerDetails>('hikers', { email: email });
  }

  updateProfile(hikerId: string, profile: HikerProfile): Observable<HikerIdResult> {
    return this.api.put<HikerIdResult>('hikers/' + encodeURIComponent(hikerId) + '/profile', profile);
  }

  // Administrator only.
  updateMembership(hikerId: string, status: MembershipStatus): Observable<HikerIdResult> {
    return this.api.put<HikerIdResult>('hikers/' + encodeURIComponent(hikerId) + '/membership', {
      membershipStatus: status,
    });
  }

  // Administrator only.
  recordCertification(hikerId: string, certification: LeaderCertification): Observable<HikerIdResult> {
    return this.api.put<HikerIdResult>('hikers/' + encodeURIComponent(hikerId) + '/certification', certification);
  }
}
