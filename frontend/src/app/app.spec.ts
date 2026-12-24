// SEG3102 Project. Mark Chen, 300354734

import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';
import { AuthService } from './core/auth.service';

describe('App layout', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
  });

  it('shows the navigation bar with a sign-in link for visitors', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;
    expect(page.querySelector('.brand')?.textContent).toContain('Cairn');
    expect(page.textContent).toContain('Sign in');
    expect(page.querySelector('[href="/register"]')?.textContent).toContain('Register');
    expect(page.textContent).not.toContain('Create hike');
    expect(page.querySelector('[href="/admin/reports/trail-usage"]')).toBeNull();
  });

  it('shows Create hike to a signed-in organizer', async () => {
    TestBed.inject(AuthService).setUser({ userId: 'b001', displayName: 'Olivia Organizer', roles: ['HIKER', 'ORGANIZER'] });
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;
    expect(page.textContent).toContain('Create hike');
    expect(page.textContent).toContain('Olivia Organizer');
    expect(page.textContent).not.toContain('Sign in');
  });

  it('links an administrator to the trail usage report', async () => {
    TestBed.inject(AuthService).setUser({
      userId: 'a001',
      displayName: 'Club administrator',
      roles: ['ADMINISTRATOR'],
    });
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;
    expect(page.querySelector('[href="/admin/reports/trail-usage"]')?.textContent)
      .toContain('Trail usage report');
  });
});
