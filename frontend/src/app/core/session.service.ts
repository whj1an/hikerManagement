// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)

import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, firstValueFrom, tap } from 'rxjs';
import { ApiService } from './api.service';
import { AuthService, SessionUser } from './auth.service';

// What POST /api/session and GET /api/session return.
export interface SignedInUser extends SessionUser {
  sessionToken: string;
}

// The token is kept in sessionStorage: it survives a page refresh, and it is gone when the tab is closed.
const TOKEN_KEY = 'cairn.sessionToken';

export function readToken(): string | null {
  return sessionStorage.getItem(TOKEN_KEY);
}

export function clearToken(): void {
  sessionStorage.removeItem(TOKEN_KEY);
}

// Sign In and Sign Out. AuthService keeps the signed-in user for the rest of the pages.
@Injectable({ providedIn: 'root' })
export class SessionService {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);

  signIn(email: string, password: string): Observable<SignedInUser> {
    return this.api.post<SignedInUser>('session', { email, password }).pipe(tap((user) => this.start(user)));
  }

  // Forget the session once the server confirms it is closed or already invalid.
  async signOut(): Promise<void> {
    try {
      await firstValueFrom(this.api.delete<void>('session'));
    } catch (failure) {
      if (!(failure instanceof HttpErrorResponse) || failure.status !== 401) throw failure;
    }
    this.end();
  }

  // Called once when the app starts: if a token is saved, ask the server who it belongs to.
  async restore(): Promise<void> {
    if (readToken() === null) {
      return;
    }
    try {
      const user = await firstValueFrom(this.api.get<SignedInUser>('session'));
      this.start(user);
    } catch {
      this.end();
    }
  }

  private start(user: SignedInUser): void {
    sessionStorage.setItem(TOKEN_KEY, user.sessionToken);
    this.auth.setUser({ userId: user.userId, displayName: user.displayName, roles: user.roles });
  }

  private end(): void {
    clearToken();
    this.auth.setUser(null);
  }
}
