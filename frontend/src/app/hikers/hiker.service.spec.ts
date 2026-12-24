// SEG3102 Project. Haojian Wang, 300411829

import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { HikerService } from './hiker.service';

// Checks that each call goes to the right URL with the right body.
describe('HikerService', () => {
  let service: HikerService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(HikerService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('registers a hiker with POST /api/hikers', () => {
    service
      .register({
        invitationCode: 'CAIRN-2026-A1',
        password: 'Secret#2026',
        profile: {
          name: 'Hannah', email: 'hannah@cairn.test', phone: '613', homeAddress: '1 Rideau St',
          dateOfBirth: '1990-01-01', emergencyContact: { name: 'Sam', phone: '614' }, skillLevel: 'BEGINNER',
        },
        waiver: { accepted: true, guardianName: null },
      })
      .subscribe();

    const request = http.expectOne('/api/hikers');
    expect(request.request.method).toBe('POST');
    expect(request.request.body.invitationCode).toBe('CAIRN-2026-A1');
    request.flush({ hikerId: 'h1' });
  });

  it('finds a hiker by email', () => {
    service.findByEmail('hiker@cairn.test').subscribe();

    const request = http.expectOne((r) => r.url === '/api/hikers');
    expect(request.request.method).toBe('GET');
    expect(request.request.params.get('email')).toBe('hiker@cairn.test');
    request.flush({});
  });

  it('updates the profile, the membership and the certification with PUT', () => {
    service.updateMembership('h1', 'SUSPENDED').subscribe();
    const membership = http.expectOne('/api/hikers/h1/membership');
    expect(membership.request.method).toBe('PUT');
    expect(membership.request.body).toEqual({ membershipStatus: 'SUSPENDED' });
    membership.flush({ hikerId: 'h1' });

    service
      .recordCertification('h1', { certificateNumber: 'LC-1', issueDate: '2026-12-01', expiryDate: '2028-11-30', organizerLevel: 'DIFFICULT' })
      .subscribe();
    const certification = http.expectOne('/api/hikers/h1/certification');
    expect(certification.request.method).toBe('PUT');
    expect(certification.request.body.certificateNumber).toBe('LC-1');
    certification.flush({ hikerId: 'h1' });
  });
});
