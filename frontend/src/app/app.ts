import { NgOptimizedImage } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Navigation } from './navigation';

@Component({
  selector: 'app-root',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [NgOptimizedImage, RouterOutlet, Navigation],
  host: {
    '[class.login]': "page() === 'entrar'",
    '[class.workspace]': 'workspace()',
  },
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly page = signal<string | undefined>(undefined);
  protected readonly workspace = computed(() =>
    this.page() === 'materias' || this.page() === 'planejamento' || this.page() === 'conta' || this.page() === ''
  );
}
