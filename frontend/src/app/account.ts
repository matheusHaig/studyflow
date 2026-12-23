import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { LucideLogOut } from '@lucide/angular';
import { AccountApi } from './account-api';

@Component({
  selector: 'app-account',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [LucideLogOut],
  template: `
    <h1>Minha conta</h1>
    <p class="subtitle">{{ api.account()?.email }}</p>
    <button class="primary" type="button" [disabled]="pending()" (click)="logout()">
      {{ pending() ? 'Saindo…' : 'Sair' }} <svg lucideLogOut aria-hidden="true"></svg>
    </button>
    @if (failed()) {
      <p role="alert">Não foi possível sair. Tente novamente.</p>
    }
  `,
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
