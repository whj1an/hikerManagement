// SEG3102 Project. Haojian Wang, 300411829

import { Component, Input, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { DIFFICULTY_LABELS } from '../core/models';
import { errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { HikerService } from './hiker.service';
import { HikerDetails, MEMBERSHIP_LABELS, SKILL_LABELS, SKILL_LEVELS } from './hiker.models';
import { ProfileForm, emptyProfileForm, profileProblems, toProfile, toProfileForm } from './profile-form';

// UC07 Update Hiker: a hiker changes their own profile (an administrator can change anyone's).
// The page is /hikers/:hikerId. Membership and certification are shown here but changed on the admin page.
@Component({
  selector: 'app-edit-profile',
  imports: [FormsModule, RouterLink],
  templateUrl: './edit-profile.html',
})
export class EditProfile implements OnInit {
  // Set from the URL by the router.
  @Input() hikerId = '';

  private readonly hikers = inject(HikerService);
  protected readonly auth = inject(AuthService);

  protected readonly skillLevels = SKILL_LEVELS;
  protected readonly skillLabels = SKILL_LABELS;
  protected readonly membershipLabels = MEMBERSHIP_LABELS;
  protected readonly difficultyLabels = DIFFICULTY_LABELS;

  protected form: ProfileForm = emptyProfileForm();

  // Page state.
  protected readonly hiker = signal<HikerDetails | null>(null);
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly saving = signal(false);
  protected readonly problems = signal<string[]>([]);
  protected readonly error = signal<string | null>(null);
  protected readonly saved = signal(false);

  ngOnInit(): void {
    this.hikers.get(this.hikerId).subscribe({
      next: (details) => {
        this.form = toProfileForm(details);
        this.hiker.set(details);
        this.loading.set(false);
      },
      error: (failure) => {
        this.loadError.set(errorMessage(failure));
        this.loading.set(false);
      },
    });
  }

  protected save(): void {
    this.saved.set(false);
    this.error.set(null);
    const problems = profileProblems(this.form, new Date());
    this.problems.set(problems);
    if (problems.length > 0) {
      return;
    }

    this.saving.set(true);
    this.hikers.updateProfile(this.hikerId, toProfile(this.form)).subscribe({
      next: () => {
        this.saving.set(false);
        this.saved.set(true);
      },
      error: (failure) => {
        this.saving.set(false);
        this.error.set(errorMessage(failure));
      },
    });
  }
}
