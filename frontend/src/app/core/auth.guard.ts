// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)

import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';
import { Role } from './models';

// Pages that need a signed-in user send visitors to the sign-in page.
// This is only for the user's comfort: the backend still checks every call (401 / 403).
export function requireRole(...roles: Role[]): CanActivateFn {
  return (_route, state) => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.signedIn()) {
      return router.createUrlTree(['/signin'], { queryParams: { returnUrl: state.url } });
    }
    return roles.some(role => auth.hasRole(role)) || router.createUrlTree(['/hikes']);
  };
}
