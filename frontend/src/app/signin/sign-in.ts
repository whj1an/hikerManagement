// SEG3102 Project. Haojian Wang, 300411829 (Member 1 part)

import { Component, Input, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { errorMessage } from '../core/api.service';
import { SessionService } from '../core/session.service';

// Sign In: email and password. On success, go back to the page that asked for it, or to the hikes.
@Component({
  selector: 'app-sign-in',
  imports: [FormsModule, RouterLink],
  templateUrl: './sign-in.html',
})
export class SignIn {
  private readonly session = inject(SessionService);
  private readonly router = inject(Router);

  // From the query string, set by the route guard.
  @Input() returnUrl = '';

  protected email = '';
  protected password = '';

  protected readonly submitting = signal(false);
  protected readonly error = signal<string | null>(null);

  protected submit(): void {
    if (this.email.trim() === '' || this.password === '') {
      this.error.set('Enter your email and your password.');
      return;
    }
    this.submitting.set(true);
    this.error.set(null);
    this.session.signIn(this.email.trim(), this.password).subscribe({
      next: () => {
        this.submitting.set(false);
        // Only follow a link inside the app.
        const target = this.returnUrl.startsWith('/') ? this.returnUrl : '/hikes';
        this.router.navigateByUrl(target);
      },
      error: (error: unknown) => {
        this.submitting.set(false);
        this.password = '';
        this.error.set(errorMessage(error));
      },
    });
  }
}
