// SEG3102 Project. Haojian Wang, 300411829

import { Component, Input, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { DIFFICULTIES, DIFFICULTY_LABELS } from '../core/models';
import { errorMessage } from '../core/api.service';
import { HikerService } from './hiker.service';
import {
  HikerDetails,
  LeaderCertification,
  MEMBERSHIP_LABELS,
  MEMBERSHIP_STATUSES,
  MembershipStatus,
  SKILL_LABELS,
} from './hiker.models';
import { dateText } from './profile-form';

// A new, empty certification form: issued today.
function emptyCertification(): LeaderCertification {
  return { certificateNumber: '', issueDate: dateText(new Date()), expiryDate: '', organizerLevel: 'EASY' };
}

// UC07 Update Hiker, administrator part: find a hiker by email, then change their
// membership status or record their leader certification. The page is /admin/hikers.
@Component({
  selector: 'app-manage-hikers',
  imports: [FormsModule, RouterLink],
  templateUrl: './manage-hikers.html',
})
export class ManageHikers implements OnInit {
  // Set from ?email=... in the URL (link from the profile page).
  @Input() email = '';

  private readonly hikers = inject(HikerService);

  protected readonly statuses = MEMBERSHIP_STATUSES;
  protected readonly membershipLabels = MEMBERSHIP_LABELS;
  protected readonly skillLabels = SKILL_LABELS;
  protected readonly difficulties = DIFFICULTIES;
  protected readonly difficultyLabels = DIFFICULTY_LABELS;

  // Form fields.
  protected searchEmail = '';
  protected membershipStatus: MembershipStatus = 'ACTIVE';
  protected certification: LeaderCertification = emptyCertification();

  // Page state.
  protected readonly hiker = signal<HikerDetails | null>(null);
  protected readonly busy = signal(false);
  protected readonly searchError = signal<string | null>(null);
  protected readonly message = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly problems = signal<string[]>([]);

  ngOnInit(): void {
    if (this.email) {
      this.searchEmail = this.email;
      this.search();
    }
  }

  protected search(): void {
    this.clearMessages();
    this.searchError.set(null);
    this.hiker.set(null);
    if (this.searchEmail.trim() === '') {
      this.searchError.set('Enter the email of a hiker.');
      return;
    }

    this.busy.set(true);
    this.hikers.findByEmail(this.searchEmail.trim()).subscribe({
      next: (details) => {
        this.busy.set(false);
        this.membershipStatus = details.membershipStatus;
        this.certification = emptyCertification();
        this.hiker.set(details);
      },
      error: (failure) => {
        this.busy.set(false);
        this.searchError.set(errorMessage(failure));
      },
    });
  }

  protected saveMembership(): void {
    const hiker = this.hiker();
    if (hiker === null) {
      return;
    }
    this.clearMessages();
    this.busy.set(true);
    this.hikers.updateMembership(hiker.hikerId, this.membershipStatus).subscribe({
      next: () => {
        this.busy.set(false);
        this.message.set('Membership status saved.');
        this.reload(hiker.hikerId);
      },
      error: (failure) => {
        this.busy.set(false);
        this.error.set(errorMessage(failure));
      },
    });
  }

  // Checks the certification form. Returns the list of problems (empty if the form is OK).
  protected certificationProblems(today: Date = new Date()): string[] {
    const problems: string[] = [];
    const cert = this.certification;
    if (cert.certificateNumber.trim() === '') {
      problems.push('Enter the certificate number.');
    }
    if (cert.issueDate === '' || cert.expiryDate === '') {
      problems.push('Enter the issue date and the expiry date.');
    } else {
      const todayText = dateText(today);
      if (cert.issueDate > todayText) {
        problems.push('The issue date cannot be in the future.');
      }
      if (cert.expiryDate < todayText) {
        problems.push('The certificate has expired.');
      }
    }
    return problems;
  }

  protected saveCertification(): void {
    const hiker = this.hiker();
    if (hiker === null) {
      return;
    }
    this.clearMessages();
    const problems = this.certificationProblems();
    this.problems.set(problems);
    if (problems.length > 0) {
      return;
    }

    const cert: LeaderCertification = {
      certificateNumber: this.certification.certificateNumber.trim(),
      issueDate: this.certification.issueDate,
      expiryDate: this.certification.expiryDate,
      organizerLevel: this.certification.organizerLevel,
    };
    this.busy.set(true);
    this.hikers.recordCertification(hiker.hikerId, cert).subscribe({
      next: () => {
        this.busy.set(false);
        this.message.set('Leader certification recorded.');
        this.reload(hiker.hikerId);
      },
      error: (failure) => {
        this.busy.set(false);
        this.error.set(errorMessage(failure));
      },
    });
  }

  // Loads the hiker again so the page shows the saved values.
  private reload(hikerId: string): void {
    this.hikers.get(hikerId).subscribe({
      next: (details) => {
        this.hiker.set(details);
      },
    });
  }

  private clearMessages(): void {
    this.message.set(null);
    this.error.set(null);
    this.problems.set([]);
  }
}
