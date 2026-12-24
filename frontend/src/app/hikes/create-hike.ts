// SEG3102 Project. Mark Chen, 300354734

import { LowerCasePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { errorMessage } from '../core/api.service';
import { DIFFICULTY_LABELS, TrailSeason, TrailSummary } from '../core/models';
import { GeoPoint } from '../maps/map-provider';
import { TrailMap } from '../maps/trail-map';
import { formatDateTime, localInputToIso, toLocalInput } from './format';
import { HikeService } from './hike.service';

const DAY_MS = 24 * 60 * 60 * 1000;
const SEASON_LABELS: Record<TrailSeason, string> = { YEAR_ROUND: 'Year-round', SUMMER: 'Summer', WINTER: 'Winter' };

/** Values of the Create Hike form (strings and numbers, as the inputs bind them). */
interface HikeForm {
  trailId: string;
  title: string;
  description: string;
  startAt: string;
  durationHours: number;
  durationMinutes: number;
  registrationDeadline: string;
  capacity: number;
}

/** Default schedule: a week from now at 9:00, registration closing two days before. */
function defaultForm(): HikeForm {
  const start = new Date(Date.now() + 7 * DAY_MS);
  start.setHours(9, 0, 0, 0);
  const deadline = new Date(start.getTime() - 2 * DAY_MS);
  return {
    trailId: '',
    title: '',
    description: '',
    startAt: toLocalInput(start),
    durationHours: 3,
    durationMinutes: 0,
    registrationDeadline: toLocalInput(deadline),
    capacity: 12,
  };
}

/**
 * UC10 Create Hike: an organizer schedules a hike on an NCC trail. The form checks what it can
 * before sending (required fields, schedule order); the backend applies every business rule
 * (certification, organizer level, season, fresh trail data) and the page shows its answer.
 */
@Component({
  selector: 'app-create-hike',
  imports: [FormsModule, RouterLink, LowerCasePipe, TrailMap],
  templateUrl: './create-hike.html',
})
export class CreateHike implements OnInit {
  private readonly hikesApi = inject(HikeService);

  protected readonly difficultyLabels = DIFFICULTY_LABELS;
  protected readonly seasonLabels = SEASON_LABELS;
  protected readonly formatDateTime = formatDateTime;

  protected form: HikeForm = defaultForm();
  protected readonly trailFilter = signal('');

  protected readonly trails = signal<TrailSummary[]>([]);
  protected readonly trailsLoading = signal(true);
  protected readonly trailsError = signal<string | null>(null);
  protected readonly submitting = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly problems = signal<string[]>([]);
  /** D3 bonus (hiking map): chosen on the map; null means the trail's starting point. */
  protected readonly meetingPoint = signal<GeoPoint | null>(null);
  protected readonly created = signal<{ hikeId: string; title: string; startAt: string } | null>(null);

  protected readonly visibleTrails = computed(() => {
    const filter = this.trailFilter().trim().toLowerCase();
    const all = this.trails();
    if (!filter) return all;
    return all.filter((t) => `${t.name} ${t.sector} ${t.area}`.toLowerCase().includes(filter));
  });

  ngOnInit(): void {
    this.hikesApi.trails().subscribe({
      next: (trails) => {
        this.trails.set(trails);
        this.trailsLoading.set(false);
      },
      error: (failure) => {
        this.trailsError.set(errorMessage(failure));
        this.trailsLoading.set(false);
      },
    });
  }

  /** A new trail has another route: the meeting point chosen for the previous one no longer applies. */
  protected trailChanged(): void {
    this.meetingPoint.set(null);
  }

  protected formatPoint(point: GeoPoint): string {
    return `${point.latitude.toFixed(5)}, ${point.longitude.toFixed(5)}`;
  }

  protected selectedTrail(): TrailSummary | undefined {
    return this.trails().find((t) => t.trailId === this.form.trailId);
  }

  /** Problems the form can detect on its own; empty when the request is worth sending. */
  protected validate(form: HikeForm, now = new Date()): string[] {
    const problems: string[] = [];
    if (!form.trailId) problems.push('Choose a trail.');
    if (!form.title.trim()) problems.push('Enter a title.');
    if (!form.description.trim()) problems.push('Enter a description.');
    const minutes = (Number(form.durationHours) || 0) * 60 + (Number(form.durationMinutes) || 0);
    if (minutes <= 0) problems.push('The expected duration must be longer than zero.');
    if (!Number.isInteger(Number(form.capacity)) || Number(form.capacity) < 1) {
      problems.push('The capacity must be at least 1.');
    }
    const start = form.startAt ? new Date(form.startAt) : null;
    const deadline = form.registrationDeadline ? new Date(form.registrationDeadline) : null;
    if (!start || isNaN(start.getTime())) problems.push('Enter the start date and time.');
    if (!deadline || isNaN(deadline.getTime())) problems.push('Enter the registration deadline.');
    if (start && deadline && !isNaN(start.getTime()) && !isNaN(deadline.getTime())) {
      if (deadline <= now) problems.push('The registration deadline must be in the future.');
      if (deadline >= start) problems.push('The registration deadline must be before the start of the hike.');
      if (start.getTime() - deadline.getTime() > 14 * DAY_MS) {
        problems.push('The registration deadline must be at most 14 days before the start.');
      }
    }
    return problems;
  }

  protected submit(): void {
    this.error.set(null);
    const problems = this.validate(this.form);
    this.problems.set(problems);
    if (problems.length > 0) return;

    const form = this.form;
    this.submitting.set(true);
    this.hikesApi
      .create({
        title: form.title.trim(),
        description: form.description.trim(),
        trailId: form.trailId,
        startAt: localInputToIso(form.startAt),
        expectedDurationMinutes: Number(form.durationHours) * 60 + Number(form.durationMinutes),
        registrationDeadline: localInputToIso(form.registrationDeadline),
        capacity: Number(form.capacity),
        ...(this.meetingPoint() ? { meetingPoint: this.meetingPoint()! } : {}),
      })
      .subscribe({
        next: (result) => {
          this.submitting.set(false);
          this.created.set({ hikeId: result.hikeId, title: form.title.trim(), startAt: localInputToIso(form.startAt) });
        },
        error: (failure) => {
          this.submitting.set(false);
          this.error.set(errorMessage(failure));
        },
      });
  }

  protected createAnother(): void {
    this.form = defaultForm();
    this.meetingPoint.set(null);
    this.created.set(null);
    this.problems.set([]);
    this.error.set(null);
  }
}
