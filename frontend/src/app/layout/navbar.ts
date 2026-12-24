// SEG3102 Project. Mark Chen, 300354734

import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { errorMessage } from '../core/api.service';
import { SessionService } from '../core/session.service';

/**
 * Navigation bar. Links depend on the session: visitors only browse hikes; organizers can create
 * them. Other members add their links here (e.g. "My profile", "Reports" for administrators).
 */
@Component({
  selector: 'app-navbar',
  imports: [RouterLink, RouterLinkActive],
  template: `
    <header class="navbar">
      <a class="brand" routerLink="/hikes">
        <span class="brand-mark" aria-hidden="true">▲</span> Cairn
      </a>
      <nav aria-label="Main">
        <a routerLink="/hikes" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">Hikes</a>
        @if (auth.isOrganizer()) {
          <a routerLink="/hikes/new" routerLinkActive="active">Create hike</a>
        }
        <!-- Member 2 (Haojian Wang): hiker pages -->
        @if (auth.user(); as user) {
          @if (auth.isHiker()) {
            <a [routerLink]="['/hikers', user.userId]" routerLinkActive="active">My profile</a>
          }
          @if (auth.isAdministrator()) {
            <a routerLink="/admin/hikers" routerLinkActive="active">Manage hikers</a>
            <a routerLink="/admin/reports/trail-usage" routerLinkActive="active">Trail usage report</a>
          }
        } @else {
          <a routerLink="/register" routerLinkActive="active">Register</a>
        }
      </nav>
      <div class="session">
        @if (auth.user(); as user) {
          <span class="user">{{ user.displayName }}</span>
          <!-- Member 1 part (Haojian Wang): Sign Out -->
          <button type="button" class="button button-light" [disabled]="signingOut()" (click)="signOut()">Sign out</button>
          @if (signOutError(); as message) {
            <span role="alert">{{ message }}</span>
          }
        } @else {
          <a routerLink="/signin" class="button button-light">Sign in</a>
        }
      </div>
    </header>
  `,
})
export class Navbar {
  protected readonly auth = inject(AuthService);
  private readonly session = inject(SessionService);
  private readonly router = inject(Router);
  protected readonly signingOut = signal(false);
  protected readonly signOutError = signal<string | null>(null);

  // Member 1 part (Haojian Wang): close the session, then show the public hike list.
  protected async signOut(): Promise<void> {
    if (this.signingOut()) return;
    this.signingOut.set(true);
    this.signOutError.set(null);
    try {
      await this.session.signOut();
      await this.router.navigateByUrl('/hikes');
    } catch (failure) {
      this.signOutError.set(errorMessage(failure));
    } finally {
      this.signingOut.set(false);
    }
  }
}
