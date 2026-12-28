import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { LucideBookOpen, LucideChevronRight, LucideLogOut, LucideUser } from '@lucide/angular';
import { AccountApi } from './account-api';
import { ActionButton } from './action-button';

@Component({
  selector: 'app-account',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [LucideBookOpen, LucideChevronRight, LucideLogOut, LucideUser, ActionButton, RouterLink],
  templateUrl: './account.html',
  styleUrl: './account.css',
})
export class Account {
  protected readonly api = inject(AccountApi);
  private readonly router = inject(Router);
  protected readonly pending = signal(false);
  protected readonly failed = signal(false);

  protected logout() {
    this.pending.set(true);
    this.failed.set(false);
    this.api.logout().subscribe({
      next: () => this.router.navigateByUrl('/entrar', { replaceUrl: true }),
      error: () => {
        this.pending.set(false);
        this.failed.set(true);
      },
    });
  }
}
