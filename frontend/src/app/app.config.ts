// SEG3102 Project. Mark Chen, 300354734

import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, inject, provideAppInitializer, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withComponentInputBinding } from '@angular/router';

import { routes } from './app.routes';
import { httpInterceptors } from './core/http-interceptors';
import { SessionService } from './core/session.service';
import { LeafletMapProvider } from './maps/leaflet-map-provider';
import { MapProvider } from './maps/map-provider';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes, withComponentInputBinding()),
    provideHttpClient(withInterceptors(httpInterceptors)),
    // Member 1 part (Haojian Wang): after a page refresh, get the signed-in user back before the first page.
    provideAppInitializer(() => inject(SessionService).restore()),
    // D3 bonus (hiking map): the map provider adapter. Replacing the provider only changes this line.
    { provide: MapProvider, useClass: LeafletMapProvider },
  ],
};
