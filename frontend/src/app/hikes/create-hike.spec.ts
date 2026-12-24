// SEG3102 Project. Mark Chen, 300354734

import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { CreateHike } from './create-hike';
import { toLocalInput } from './format';

const DAY = 24 * 60 * 60 * 1000;

describe('CreateHike', () => {
  let page: CreateHike;
  let http: HttpTestingController;

  // validate() is protected: the test reaches it the way the template does.
  const validate = (form: object, now: Date) => (page as any).validate(form, now) as string[];

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [CreateHike],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    const fixture = TestBed.createComponent(CreateHike);
    page = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    http.expectOne('/api/trails').flush([
      { trailId: 'ncc-1', name: 'Wolf Trail', difficulty: 'MODERATE', openSeason: 'YEAR_ROUND', sector: 'Gatineau Park', area: 'Chelsea' },
    ]);
  });

  const now = new Date('2026-12-06T12:00:00');
  const valid = () => ({
    trailId: 'ncc-1', title: 'Sunrise', description: 'Loop', capacity: 10, durationHours: 2, durationMinutes: 30,
    startAt: toLocalInput(new Date(now.getTime() + 5 * DAY)),
    registrationDeadline: toLocalInput(new Date(now.getTime() + 3 * DAY)),
  });

  it('accepts a complete schedule', () => {
    expect(validate(valid(), now)).toEqual([]);
  });

  it('rejects a deadline after the start, in the past, or more than 14 days before the start', () => {
    expect(validate({ ...valid(), registrationDeadline: toLocalInput(new Date(now.getTime() + 6 * DAY)) }, now))
      .toContain('The registration deadline must be before the start of the hike.');
    expect(validate({ ...valid(), registrationDeadline: toLocalInput(new Date(now.getTime() - DAY)) }, now))
      .toContain('The registration deadline must be in the future.');
    expect(validate({ ...valid(), startAt: toLocalInput(new Date(now.getTime() + 20 * DAY)) }, now))
      .toContain('The registration deadline must be at most 14 days before the start.');
  });

  it('requires a trail, a title, a duration and a capacity', () => {
    const problems = validate({ ...valid(), trailId: '', title: ' ', durationHours: 0, durationMinutes: 0, capacity: 0 }, now);
    expect(problems).toEqual(expect.arrayContaining([
      'Choose a trail.', 'Enter a title.', 'The expected duration must be longer than zero.', 'The capacity must be at least 1.',
    ]));
  });

  it('lists the trails returned by the backend', () => {
    expect((page as any).trails().length).toBe(1);
  });
});
