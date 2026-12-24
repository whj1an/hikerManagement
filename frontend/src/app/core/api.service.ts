// SEG3102 Project. Mark Chen, 300354734

import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ErrorResponse } from './models';

type QueryValue = string | number | boolean | null | undefined;

/**
 * Shared access to the backend web API. Every feature service (hikes, sign-ups, reports, ...)
 * goes through it, so the base URL is in one place and the authentication interceptor
 * (core/http-interceptors.ts) applies to every call.
 *
 * The backend is served from the same origin under /api: nginx proxies it in Docker Compose,
 * and proxy.conf.json does the same for `npm start`.
 */
@Injectable({ providedIn: 'root' })
export class ApiService {
  static readonly baseUrl = '/api';

  private readonly http = inject(HttpClient);

  get<T>(path: string, query: Record<string, QueryValue> = {}): Observable<T> {
    return this.http.get<T>(this.url(path), { params: toParams(query) });
  }

  post<T>(path: string, body: unknown = {}): Observable<T> {
    return this.http.post<T>(this.url(path), body);
  }

  put<T>(path: string, body: unknown = {}): Observable<T> {
    return this.http.put<T>(this.url(path), body);
  }

  delete<T>(path: string): Observable<T> {
    return this.http.delete<T>(this.url(path));
  }

  private url(path: string): string {
    return `${ApiService.baseUrl}/${path.replace(/^\/+/, '')}`;
  }
}

/** Drops empty values so that an unset filter is not sent at all. */
function toParams(query: Record<string, QueryValue>): HttpParams {
  let params = new HttpParams();
  for (const [key, value] of Object.entries(query)) {
    if (value === null || value === undefined || value === '' || value === false) continue;
    params = params.set(key, String(value));
  }
  return params;
}

/** A message to show the user for a failed call: the backend's rejection message when there is one. */
export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    const body = error.error as Partial<ErrorResponse> | null;
    if (body && typeof body.message === 'string' && body.message) return body.message;
    switch (error.status) {
      case 0:
        return 'The server cannot be reached. Please try again in a moment.';
      case 401:
        return 'Please sign in to continue.';
      case 403:
        return 'Your account is not allowed to do this.';
      case 404:
        return 'Not found.';
      default:
        return `The request failed (${error.status}).`;
    }
  }
  return 'Something went wrong.';
}
