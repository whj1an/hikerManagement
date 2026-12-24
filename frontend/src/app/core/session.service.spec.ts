// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)

import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { AuthService } from './auth.service';
import { httpInterceptors } from './http-interceptors';
import { SessionService, readToken } from './session.service';

describe('SessionService', () => {
  let session: SessionService;
  let auth: AuthService;
  let http: HttpTestingController;

  const organizer = {
    sessionToken: 'token-1',
    userId: 'b001',
    displayName: 'Olivia Organizer',
    roles: ['HIKER', 'ORGANIZER'] as ('HIKER' | 'ORGANIZER')[],
  };

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(withInterceptors(httpInterceptors)), provideHttpClientTesting()],
    });
    session = TestBed.inject(SessionService);
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('signs in, keeps the token and sends it with the next calls', async () => {
    const signedIn = firstValueFrom(session.signIn('organizer@cairn.test', 'secret'));
    const request = http.expectOne('/api/session');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ email: 'organizer@cairn.test', password: 'secret' });
    request.flush(organizer);
    await signedIn;

    expect(readToken()).toBe('token-1');
    expect(auth.user()?.displayName).toBe('Olivia Organizer');
    expect(auth.isOrganizer()).toBe(true);

    // The interceptor adds the token to the next call.
    session.restore();
    const next = http.expectOne('/api/session');
    expect(next.request.headers.get('Authorization')).toBe('Bearer token-1');
    next.flush(organizer);
  });

  it('clears the token and user when signing out with an expired session', async () => {
    sessionStorage.setItem('cairn.sessionToken', 'token-1');
    auth.setUser({ userId: 'b001', displayName: 'Olivia Organizer', roles: ['HIKER'] });

    const done = session.signOut();
    http.expectOne('/api/session').flush({ code: 'UNAUTHENTICATED', message: 'x' }, { status: 401, statusText: 'Unauthorized' });
    await done;

    expect(readToken()).toBeNull();
    expect(auth.signedIn()).toBe(false);
  });
});
