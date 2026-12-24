// SEG3102 Project. Mark Chen, 300354734

import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { tap } from 'rxjs';
import { AuthService } from './auth.service';
import { clearToken, readToken } from './session.service';

// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)
// Adds "Authorization: Bearer <token>" to authenticated API calls.
// If the server answers 401 (session expired or closed), the user is signed out here too.
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const isSignIn = request.method === 'POST' && request.url === '/api/session';
  if (!request.url.startsWith('/api/') || isSignIn || request.headers.has('Authorization')) {
    return next(request);
  }
  const token = readToken();
  if (token === null) return next(request);
  const auth = inject(AuthService);
  const sent = request.clone({ setHeaders: { Authorization: `Bearer ${token}` } });

  return next(sent).pipe(
    tap({
      error: (error: unknown) => {
        if (error instanceof HttpErrorResponse && error.status === 401 && readToken() === token) {
          clearToken();
          auth.setUser(null);
        }
      },
    }),
  );
};

/**
 * Interceptors applied to every call made through HttpClient (see app.config.ts).
 */
export const httpInterceptors: HttpInterceptorFn[] = [authInterceptor];
