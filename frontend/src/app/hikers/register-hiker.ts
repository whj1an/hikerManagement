// SEG3102 Project. Haojian Wang, 300411829

import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { errorMessage } from '../core/api.service';
import { HikerService } from './hiker.service';
import { SKILL_LABELS, SKILL_LEVELS } from './hiker.models';
import { ProfileForm, ageOn, emptyProfileForm, profileProblems, toProfile } from './profile-form';

// UC02 Register Hiker: a new member signs up with an invitation code from the club.
// The page checks the simple things first; the backend checks the invitation, the email and the age rules.
@Component({
  selector: 'app-register-hiker',
  imports: [FormsModule, RouterLink],
  templateUrl: './register-hiker.html',
})
export class RegisterHiker {
  private readonly hikers = inject(HikerService);

  protected readonly skillLevels = SKILL_LEVELS;
  protected readonly skillLabels = SKILL_LABELS;

  // Form fields.
  protected invitationCode = '';
  protected password = '';
  protected confirmPassword = '';
  protected profile: ProfileForm = emptyProfileForm();
  protected waiverAccepted = false;
  protected guardianName = '';

  // Page state.
  protected readonly submitting = signal(false);
  protected readonly problems = signal<string[]>([]);
  protected readonly error = signal<string | null>(null);
  protected readonly registered = signal(false);

  // True when the hiker is under 18, so a guardian must accept the waiver.
  protected isMinor(today: Date = new Date()): boolean {
    if (this.profile.dateOfBirth === '') {
      return false;
    }
    return ageOn(this.profile.dateOfBirth, today) < 18;
  }

  // Checks the form. Returns the list of problems (empty if the form is OK).
  protected validate(today: Date = new Date()): string[] {
    const problems: string[] = [];
    if (this.invitationCode.trim() === '') {
      problems.push('Enter your invitation code.');
    }
    if (this.password.length < 8) {
      problems.push('The password must have at least 8 characters.');
    }
    if (this.password !== this.confirmPassword) {
      problems.push('The two passwords are different.');
    }
    for (const problem of profileProblems(this.profile, today)) {
      problems.push(problem);
    }
    if (!this.waiverAccepted) {
      problems.push('You must accept the waiver.');
    }
    if (this.isMinor(today) && this.guardianName.trim() === '') {
      problems.push('A hiker under 18 needs a parent or guardian to accept the waiver.');
    }
    return problems;
  }

  protected submit(): void {
    this.error.set(null);
    const problems = this.validate();
    this.problems.set(problems);
    if (problems.length > 0) {
      return;
    }

    // The guardian is sent only for a minor (the backend refuses it for an adult).
    let guardian: string | null = null;
    if (this.isMinor()) {
      guardian = this.guardianName.trim();
    }

    this.submitting.set(true);
    this.hikers
      .register({
        invitationCode: this.invitationCode.trim(),
        password: this.password,
        profile: toProfile(this.profile),
        waiver: { accepted: this.waiverAccepted, guardianName: guardian },
      })
      .subscribe({
        next: () => {
          this.submitting.set(false);
          this.registered.set(true);
        },
        error: (failure) => {
          this.submitting.set(false);
          this.error.set(errorMessage(failure));
        },
      });
  }
}
