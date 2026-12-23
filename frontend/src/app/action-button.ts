import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { LucideLoaderCircle } from '@lucide/angular';

@Component({
  selector: 'button[appAction]',
  imports: [LucideLoaderCircle],
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    class: 'primary t-press t-loading-btn',
    '[disabled]': 'pending()',
    '[attr.aria-busy]': 'pending()',
    '[attr.data-state]': "pending() ? 'loading' : 'idle'",
  },
  template: `
    <span class="t-loading-btn-label"><ng-content /></span>
    <span class="t-loading-btn-icon t-loading-btn-spin" aria-hidden="true">
      <svg lucideLoaderCircle></svg>
    </span>
  `,
  styles: `
    .t-loading-btn-label {
      display: flex;
      align-items: center;
      gap: 10px;
    }
    :host([data-state="loading"]) > span {
      transition-delay: var(--loading-btn-delay);
    }
    :host([data-state="idle"]) svg {
      animation-play-state: paused;
    }
  `,
})
export class ActionButton {
  readonly pending = input.required<boolean>();
}
