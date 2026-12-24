// SEG3102 Project. Mark Chen, 300354734

import { Routes } from '@angular/router';
// SEG3102 Project. Haojian Wang, 300411829 (Member 2: Register Hiker and Update Hiker pages)
import { hikerRoutes } from './hikers/hiker.routes';
// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part: sign-in page and guard)
import { requireRole } from './core/auth.guard';

/**
 * Routes of the single-page application. Each member adds the routes of their use cases here.
 *
 * Integration points:
 * - Member 2: Register Hiker and Update Hiker pages.
 * - Member 4: Sign Up / Cancel Sign Up actions (the hike cards have a slot for them) and the
 *   manual trigger buttons for Close Hike and Send Hike Reminder.
 * - Member 5: the administrator-only trail usage report.
 */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'hikes' },
  {
    path: 'hikes',
    title: 'Browse hikes · Cairn',
    loadComponent: () => import('./hikes/browse-hikes').then((m) => m.BrowseHikes),
  },
  {
    // signed-in (organizer)
    path: 'hikes/new',
    title: 'Create a hike · Cairn',
    canActivate: [requireRole('ORGANIZER')],
    loadComponent: () => import('./hikes/create-hike').then((m) => m.CreateHike),
  },
  {
    // signed-in (organizer of the hike or administrator)
    path: 'hikes/:hikeId/cancel',
    title: 'Cancel a hike · Cairn',
    canActivate: [requireRole('ORGANIZER', 'ADMINISTRATOR')],
    loadComponent: () => import('./hikes/cancel-hike').then((m) => m.CancelHike),
  },
  // Member 2: /register, /hikers/:hikerId, /admin/hikers
  ...hikerRoutes,
  {
    path: 'admin/reports/trail-usage',
    title: 'Trail usage report · Cairn',
    canActivate: [requireRole('ADMINISTRATOR')],
    loadComponent: () =>
      import('./reports/trail-usage-report.component').then((m) => m.TrailUsageReportComponent),
  },
  {
    // Member 1 part (Haojian Wang): Sign In. Sign Out is the button in the navigation bar.
    path: 'signin',
    title: 'Sign in · Cairn',
    loadComponent: () => import('./signin/sign-in').then((m) => m.SignIn),
  },
  { path: '**', redirectTo: 'hikes' },
];
