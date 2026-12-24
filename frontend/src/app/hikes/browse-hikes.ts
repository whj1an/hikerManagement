// SEG3102 Project. Mark Chen, 300354734

import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { RouterLink } from '@angular/router';
import { errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { DIFFICULTIES, DIFFICULTY_LABELS, HikeSearch, HikeSummary } from '../core/models';
import { formatDateTime, formatDuration } from './format';
import { HikeService } from './hike.service';
import { TrailMap } from '../maps/trail-map';

/** UC01 Browse Hikes: public list of open hikes, with filters. */
@Component({
  selector: 'app-browse-hikes',
  imports: [FormsModule, RouterLink, TrailMap],
  templateUrl: './browse-hikes.html',
})
export class BrowseHikes implements OnInit {
  private readonly hikesApi = inject(HikeService);
  protected readonly auth = inject(AuthService);

  protected readonly difficulties = DIFFICULTIES;
  protected readonly difficultyLabels = DIFFICULTY_LABELS;
  protected readonly formatDateTime = formatDateTime;
  protected readonly formatDuration = formatDuration;

  protected search: HikeSearch = { trailName: '', date: '', difficulty: '', matchingSkillOnly: false, includeFull: false };

  protected readonly hikes = signal<HikeSummary[]>([]);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly notice = signal<string | null>(null);
  protected readonly actionError = signal<string | null>(null);
  protected readonly busy = signal(false);

  protected signUp(hike: HikeSummary): void {
    this.startAction();
    this.hikesApi.signUp(hike.hikeId).pipe(finalize(() => this.busy.set(false))).subscribe({
      next: (entry) => {
        this.notice.set(entry.status === 'CONFIRMED'
          ? 'Your place is confirmed.'
          : `You joined the waitlist at position ${entry.waitlistPosition}.`);
        this.search.includeFull = true;
        this.load();
      },
      error: (failure) => this.actionError.set(errorMessage(failure)),
    });
  }

  protected cancelSignUp(signUpId: string): void {
    this.startAction();
    this.hikesApi.cancelSignUp(signUpId).pipe(finalize(() => this.busy.set(false))).subscribe({
      next: () => {
        this.notice.set('Your sign-up was cancelled.');
        this.load();
      },
      error: (failure) => this.actionError.set(errorMessage(failure)),
    });
  }

  protected runJob(job: 'close' | 'remind'): void {
    this.startAction();
    this.hikesApi.runJob(job).pipe(finalize(() => this.busy.set(false))).subscribe({
      next: ({ eligible, changed, rejected }) => {
        const outcome = job === 'close' ? `Hikes closed: ${changed}.` : `Reminders queued: ${changed}.`;
        this.notice.set(`Eligible hikes: ${eligible}. ${outcome}${rejected ? ` Rejected: ${rejected}.` : ''}`);
        this.load();
      },
      error: (failure) => this.actionError.set(errorMessage(failure)),
    });
  }

  private startAction(): void {
    this.busy.set(true);
    this.notice.set(null);
    this.actionError.set(null);
  }

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    const search = {
      ...this.search,
      includeFull: this.search.includeFull && this.auth.signedIn(),
      matchingSkillOnly: this.search.matchingSkillOnly && this.auth.isHiker(),
    };
    this.hikesApi.browse(search).subscribe({
      next: (hikes) => {
        this.hikes.set(hikes);
        this.loading.set(false);
      },
      error: (failure) => {
        this.error.set(errorMessage(failure));
        this.loading.set(false);
      },
    });
  }

  protected reset(): void {
    this.search = { trailName: '', date: '', difficulty: '', matchingSkillOnly: false, includeFull: false };
    this.load();
  }

  /** The organizer of the hike or an administrator may cancel; the backend checks which one. */
  protected canCancel(): boolean {
    return this.auth.isOrganizer() || this.auth.isAdministrator();
  }
}
