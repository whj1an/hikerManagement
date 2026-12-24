<!-- SEG3102 Project. Mark Chen, 300354734 -->

# CAR-HMS frontend (Angular)

Single page application of the Cairn Hiking Event Management System. It calls the Spring Boot backend through the JSON web API under `/api`.

## Run for development

Requires Node.js 20.19+, 22.12+ or 24+. Start the database and the backend first, so the backend listens on `localhost:8080`. Then run:

```bash
cd frontend
npm ci
npm start
```

Open <http://localhost:4200>. `proxy.conf.json` forwards `/api` to `http://localhost:8080`, so the browser sees one origin, as it does behind nginx in Docker Compose.

## Build and test

```bash
npm run build                # production build in dist/frontend/browser
npx ng test --watch=false    # unit tests (Vitest)
```

In Docker Compose, `deployment/frontend.Dockerfile` builds this folder with `npm ci` and `npm run build`, and nginx serves it.

## Structure

| Folder | Contents |
|---|---|
| `src/app/core` | Shared by every feature. `ApiService` makes every backend call under `/api` and extracts error messages. `AuthService` holds the session state (who is signed in, and their roles). `http-interceptors.ts` is the interceptor list. `models.ts` has the API types. |
| `src/app/layout` | Navigation bar. |
| `src/app/hikes` | Browse Hikes, Create Hike and Cancel Hike, and `HikeService`. |
| `src/styles.css` | Shared look: cards, forms, buttons, alerts, badges. New pages can use these classes without their own CSS. |

## Adding a feature

1. Create a folder such as `src/app/signups` with a service that injects `ApiService`, and standalone components.
2. Add the routes in `src/app/app.routes.ts` with `loadComponent`, and a link in `layout/navbar.ts` if needed.
3. Use `AuthService` (`signedIn()`, `isHiker()`, `isOrganizer()`, `isAdministrator()`) to show actions for a role only. The backend enforces the rule anyway.

## Web API used by the hike pages

| Method and path | Use case | Access |
|---|---|---|
| `GET /api/hikes?trailName&date&difficulty&includeFull&matchingSkillOnly` | Browse Hikes | Public for open hikes. Full hikes require sign-in and skill filtering requires a hiker account. |
| `POST /api/hikes/{hikeId}/sign-ups` | Sign Up for Hike | Hiker |
| `DELETE /api/sign-ups/{signUpId}` | Cancel Sign-Up | Sign-up owner |
| `POST /api/admin/hike-jobs/close` | Run Close Hike for due hikes | Administrator |
| `POST /api/admin/hike-jobs/remind` | Run Send Hike Reminder for tomorrow’s hikes | Administrator |
| `POST /api/hikes` | Create Hike | Signed in (certified organizer) |
| `POST /api/hikes/{hikeId}/cancellation` with `{"reason": "..."}` | Cancel Hike | Organizer of the hike or administrator |
| `GET /api/trails` | Trails for the Create Hike form | Signed in |

A rejected request returns `{"code": "<RejectionCode>", "message": "..."}`. `errorMessage()` in `core/api.service.ts` shows the message. The backend maps the codes in `adapters/web/CommandResponses.kt`: 401 unauthenticated, 403 forbidden, 404 not found, 409 conflict, 400 invalid input, and 422 for any other business rule. Other controllers can reuse that mapping.

## Integration points

The places other members plug in are marked in the code.

- **Sign In / Sign Out (Task 1)**
  - Frontend:
    - add the `signin` route and guards to `app.routes.ts`;
    - add the auth interceptor to `core/http-interceptors.ts`;
    - call `AuthService.setUser(...)` after signing in and `setUser(null)` after signing out;
    - add the Sign Out button in `layout/navbar.ts`.
  - Backend:
    - set the verified `ActorContext` in the `actorContext` request attribute;
    - provide the `DomainOperations`, `Clock` and `AuthenticatedActorResolver` beans;
    - permit `GET /api/hikes` without signing in.
- **Hikers (Task 2):** provide the `HikersFacade` bean (Browse Hikes shows the organizer's name), and add the Register Hiker and Update Hiker pages.
- **Sign-ups (Task 4):** the hike cards show the signed-in hiker’s own registration and actions. The administrator job buttons appear above the hike list.
- **Trails and notifications (Task 5):** supply `TrailsFacade`, `SendHikeReminder` and the notification repository and factory beans. Register `TrailUsageReportComponent` as an administrator-only route with a link in the navbar.

`adapters/configuration/HikesConfiguration.kt` wires the hike use cases from those beans.

There is no seeded hike data, because trail IDs come from the live NCC import. To test, sign in as `organizer@cairn.test` and create a hike.
