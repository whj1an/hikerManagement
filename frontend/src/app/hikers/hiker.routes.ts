// SEG3102 Project. Haojian Wang, 300411829

import { Routes } from '@angular/router';
import { requireRole } from '../core/auth.guard';

// Pages of Register Hiker and Update Hiker.
// They are added to app.routes.ts with `...hikerRoutes,` before the '**' route.
export const hikerRoutes: Routes = [
  {
    // public
    path: 'register',
    title: 'Register · Cairn',
    loadComponent: () => import('./register-hiker').then((m) => m.RegisterHiker),
  },
  {
    // signed-in (the hiker, or an administrator)
    path: 'hikers/:hikerId',
    title: 'Profile · Cairn',
    canActivate: [requireRole('HIKER', 'ADMINISTRATOR')],
    loadComponent: () => import('./edit-profile').then((m) => m.EditProfile),
  },
  {
    // signed-in (administrator)
    path: 'admin/hikers',
    title: 'Manage hikers · Cairn',
    canActivate: [requireRole('ADMINISTRATOR')],
    loadComponent: () => import('./manage-hikers').then((m) => m.ManageHikers),
  },
];
