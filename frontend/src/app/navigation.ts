import { NgOptimizedImage } from '@angular/common';
import { ChangeDetectionStrategy, Component, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LucideBookOpen, LucideCalendarDays, LucideCircleUserRound, LucidePanelLeft } from '@lucide/angular';

@Component({
  selector: 'app-navigation',
  imports: [NgOptimizedImage, RouterLink, LucideBookOpen, LucideCalendarDays, LucideCircleUserRound, LucidePanelLeft],
  templateUrl: './navigation.html',
  styleUrl: './navigation.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { '[class.compact]': 'collapsed()' },
})
export class Navigation {
  readonly page = input<string>();
  protected readonly collapsed = signal(false);
}
