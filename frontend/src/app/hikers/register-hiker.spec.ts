// SEG3102 Project. Haojian Wang, 300411829

import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ageOn } from './profile-form';
import { RegisterHiker } from './register-hiker';

// Checks the form rules of the Register page, and what it sends to the backend.
describe('RegisterHiker', () => {
  let page: any; // `any` so the test can reach the protected fields, like the template does
  let http: HttpTestingController;
  const today = new Date('2026-12-06T12:00:00');

  // A complete form for an adult.
  function fillForm(): void {
    page.invitationCode = 'CAIRN-2026-A1';
    page.password = 'Secret#2026';
    page.confirmPassword = 'Secret#2026';
    page.profile = {
      name: 'Hannah Hiker', email: 'hannah@cairn.test', phone: '613-555-0101', homeAddress: '1 Rideau St',
      dateOfBirth: '1990-01-01', emergencyName: 'Sam', emergencyPhone: '613-555-0199', skillLevel: 'INTERMEDIATE',
    };
    page.waiverAccepted = true;
  }

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [RegisterHiker],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    page = TestBed.createComponent(RegisterHiker).componentInstance;
    http = TestBed.inject(HttpTestingController);
  });

  it('accepts a complete form', () => {
    fillForm();
    expect(page.validate(today)).toEqual([]);
  });

  it('needs the waiver and two equal passwords', () => {
    fillForm();
    page.waiverAccepted = false;
    page.confirmPassword = 'Other#2026';
    expect(page.validate(today)).toEqual(['The two passwords are different.', 'You must accept the waiver.']);
  });

  it('needs a guardian for a hiker under 18', () => {
    fillForm();
    page.profile.dateOfBirth = '2010-05-01';
    expect(page.validate(today)).toContain('A hiker under 18 needs a parent or guardian to accept the waiver.');

    page.guardianName = 'Pat Parent';
    expect(page.validate(today)).toEqual([]);
  });

  it('counts the age in full years', () => {
    expect(ageOn('2008-12-06', today)).toBe(18); // birthday today
    expect(ageOn('2008-12-07', today)).toBe(17); // birthday tomorrow
  });

  it('sends no guardian for an adult and shows the success message', () => {
    fillForm();
    page.guardianName = 'Should not be sent';
    page.submit();

    const request = http.expectOne('/api/hikers');
    expect(request.request.body.waiver).toEqual({ accepted: true, guardianName: null });
    expect(request.request.body.profile.emergencyContact).toEqual({ name: 'Sam', phone: '613-555-0199' });
    request.flush({ hikerId: 'h1' });

    expect(page.registered()).toBe(true);
  });

  it('shows the backend message when the invitation is refused', () => {
    fillForm();
    page.submit();

    http.expectOne('/api/hikers').flush(
      { code: 'INVALID_INVITATION', message: 'Invitation already used' },
      { status: 422, statusText: 'Unprocessable Entity' },
    );

    expect(page.error()).toBe('Invitation already used');
    expect(page.registered()).toBe(false);
  });
});
