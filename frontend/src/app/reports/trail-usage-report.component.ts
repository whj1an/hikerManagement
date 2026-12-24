import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectorRef, Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
// SEG3102 Project. Mark Chen, 300354734 (D3 bonus: the report shows the route of its trail on a map)
import { TrailMap } from '../maps/trail-map';

interface TrailUsageReport {
  trailId: string;
  from: string;
  through: string;
  hikeCount: number;
  participantCount: number;
  cancelledHikeCount: number;
}

@Component({
  selector: 'app-trail-usage-report',
  standalone: true,
  imports: [FormsModule, TrailMap],
  template: `
    <h1>Trail usage report</h1>
    <form #form="ngForm" (ngSubmit)="generate()">
      <label for="report-trail">Trail ID</label>
      <input id="report-trail" name="trail" [(ngModel)]="trailId" required>
      <label for="report-from">Start date</label>
      <input id="report-from" name="from" type="date" [(ngModel)]="from" required>
      <label for="report-through">End date</label>
      <input id="report-through" name="through" type="date" [(ngModel)]="through" [min]="from" required>
      <button type="submit" [disabled]="form.invalid || loading">Generate report</button>
    </form>

    <div aria-live="polite">
      @if (loading) {
        <p>Generating report…</p>
      }
      @if (error) {
        <p>{{ error }}</p>
      }
      @if (report; as result) {
        <h2>{{ result.trailId }} · {{ result.from }} to {{ result.through }}</h2>
        <dl>
          <dt>Hikes</dt><dd>{{ result.hikeCount }}</dd>
          <dt>Confirmed participants</dt><dd>{{ result.participantCount }}</dd>
          <dt>Cancelled hikes</dt><dd>{{ result.cancelledHikeCount }}</dd>
        </dl>
        <app-trail-map [trailId]="result.trailId" [height]="300" />
      }
    </div>
  `,
})
export class TrailUsageReportComponent {
  private readonly http = inject(HttpClient);
  private readonly changeDetector = inject(ChangeDetectorRef);

  trailId = '';
  from = '';
  through = '';
  loading = false;
  error = '';
  report?: TrailUsageReport;

  generate(): void {
    if (this.loading) return;

    const trailId = this.trailId.trim();
    this.report = undefined;
    this.error = '';
    if (!trailId || !this.from || !this.through || this.from > this.through) {
      this.error = 'Enter a trail ID and a valid date range.';
      return;
    }

    this.loading = true;
    this.http.get<TrailUsageReport>('/api/reports/trail-usage', {
      params: { trailId, from: this.from, through: this.through },
    }).subscribe({
      next: (report) => {
        this.report = report;
        this.loading = false;
        this.changeDetector.markForCheck();
      },
      error: (failure: HttpErrorResponse) => {
        this.error = this.messageFor(failure.status);
        this.loading = false;
        this.changeDetector.markForCheck();
      },
    });
  }

  private messageFor(status: number): string {
    switch (status) {
      case 401: return 'Sign in to generate a report.';
      case 403: return 'An administrator account is required.';
      case 404: return 'The trail was not found.';
      case 400: return 'Check the trail ID and date range.';
      default: return 'The report could not be generated. Try again.';
    }
  }
}
