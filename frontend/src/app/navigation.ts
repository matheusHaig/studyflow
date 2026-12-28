import { NgOptimizedImage } from '@angular/common';
import { ChangeDetectionStrategy, Component, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LucideBookOpen, LucideCircleUserRound, LucidePanelLeft } from '@lucide/angular';

@Component({
  selector: 'app-navigation',
  imports: [NgOptimizedImage, RouterLink, LucideBookOpen, LucideCircleUserRound, LucidePanelLeft],
  templateUrl: './navigation.html',
  styleUrl: './navigation.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { '[class.compact]': 'collapsed()' },
})
export class Navigation {
  readonly catalog = input.required<boolean>();
  protected readonly collapsed = signal(false);
}
