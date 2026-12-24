// SEG3102 Project. Mark Chen, 300354734

import { Component, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { errorMessage } from '../core/api.service';
import { CancelHikeResult } from '../core/models';
import { formatDateTime } from './format';
import { HikeService } from './hike.service';

/** What the hike list passes in the navigation state, so the page can name the hike. */
interface HikeHint {
  title?: string;
  startAt?: string;
}

/**
 * UC11 Cancel Hike: the organizer of the hike, or an administrator, cancels it before it starts
 * and gives a reason. The backend cancels every sign-up and emails the reason to the hikers.
 */
@Component({
  selector: 'app-cancel-hike',
  imports: [FormsModule, RouterLink],
  templateUrl: './cancel-hike.html',
})
export class CancelHike {
  private readonly hikesApi = inject(HikeService);

  /** Route parameter :hikeId (bound by withComponentInputBinding). */
  readonly hikeId = input.required<string>();

  protected readonly hint: HikeHint = (history.state ?? {}) as HikeHint;
  protected readonly formatDateTime = formatDateTime;

  protected reason = '';
  protected confirmed = false;
  protected readonly submitting = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly result = signal<CancelHikeResult | null>(null);

  protected submit(): void {
    this.error.set(null);
    if (!this.reason.trim()) {
      this.error.set('Give the reason for the cancellation; it is sent to every registered hiker.');
      return;
    }
    if (!this.confirmed) {
      this.error.set('Confirm that you want to cancel the hike.');
      return;
    }
    this.submitting.set(true);
    this.hikesApi.cancel(this.hikeId(), this.reason.trim()).subscribe({
      next: (result) => {
        this.submitting.set(false);
        this.result.set(result);
      },
      error: (failure) => {
        this.submitting.set(false);
        this.error.set(errorMessage(failure));
      },
    });
  }
}
