// SEG3102 Project. Mark Chen, 300354734

import { Injectable, computed, signal } from '@angular/core';
import { Role } from './models';

/** The signed-in user, as the frontend needs it to show the right navigation and actions. */
export interface SessionUser {
  /** HikerId for hikers and organizers, AccountId for an administrator (same as the backend ActorContext). */
  userId: string;
  displayName: string;
  roles: Role[];
}

/**
 * Session state shared by the navigation bar, the pages and the route guards.
 *
 * Integration point for Member 1 (Sign In / Sign Out): call `setUser` after a successful sign-in
 * (and on start-up when the session is restored), and `setUser(null)` on sign-out. The rest of the
 * application only reads `user`, `signedIn` and `hasRole`, so the authentication mechanism
 * (cookie or token) can be chosen without changing the pages.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly current = signal<SessionUser | null>(null);

  readonly user = this.current.asReadonly();
  readonly signedIn = computed(() => this.current() !== null);
  readonly isHiker = computed(() => this.hasRole('HIKER'));
  readonly isOrganizer = computed(() => this.hasRole('ORGANIZER'));
  readonly isAdministrator = computed(() => this.hasRole('ADMINISTRATOR'));

  hasRole(role: Role): boolean {
    return this.current()?.roles.includes(role) ?? false;
  }

  setUser(user: SessionUser | null): void {
    this.current.set(user);
  }
}
