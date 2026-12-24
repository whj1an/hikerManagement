// SEG3102 Project. Mark Chen, 300354734

import { HttpErrorResponse, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { errorMessage } from '../core/api.service';
import { HikeService } from './hike.service';

describe('HikeService', () => {
  let service: HikeService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(HikeService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('sends only the filters that are set', () => {
    service.browse({ trailName: 'Wolf', date: '', difficulty: 'EASY', includeFull: true, matchingSkillOnly: false }).subscribe();
    const request = http.expectOne((r) => r.url === '/api/hikes');
    expect(request.request.method).toBe('GET');
    expect(request.request.params.keys().sort()).toEqual(['difficulty', 'includeFull', 'trailName']);
    expect(request.request.params.get('includeFull')).toBe('true');
    request.flush([]);
  });

  it('posts a new hike and a cancellation', () => {
    service.create({
      title: 'T', description: 'D', trailId: 'ncc-1', startAt: '2026-12-20T14:00:00.000Z',
      expectedDurationMinutes: 90, registrationDeadline: '2026-12-18T14:00:00.000Z', capacity: 5,
    }).subscribe();
    const create = http.expectOne('/api/hikes');
    expect(create.request.method).toBe('POST');
    expect(create.request.body.trailId).toBe('ncc-1');
    create.flush({ hikeId: 'h1', status: 'OPEN' });

    service.cancel('h1', 'Storm').subscribe();
    const cancel = http.expectOne('/api/hikes/h1/cancellation');
    expect(cancel.request.method).toBe('POST');
    expect(cancel.request.body).toEqual({ reason: 'Storm' });
    cancel.flush({ hikeId: 'h1', status: 'CANCELLED', cancelledSignUpCount: 0 });
  });

  it('shows the backend rejection message', () => {
    const rejected = new HttpErrorResponse({ status: 422, error: { code: 'TRAIL_OUT_OF_SEASON', message: 'Trail out of season' } });
    expect(errorMessage(rejected)).toBe('Trail out of season');
    expect(errorMessage(new HttpErrorResponse({ status: 0 }))).toContain('cannot be reached');
    expect(errorMessage(new HttpErrorResponse({ status: 401 }))).toContain('sign in');
  });
});
