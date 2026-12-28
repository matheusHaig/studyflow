import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import {
  LucideAtom, LucideBookOpen, LucideBrain, LucideCalculator, LucideDna, LucideDumbbell,
  LucideDynamicIcon, LucideEarth, LucideFeather, LucideFlaskConical, LucideIconData,
  LucideLandmark, LucideLanguages, LucideMessageCircle, LucideNotebookText, LucidePalette, LucideUsers,
} from '@lucide/angular';
import { Item } from './catalog-api';

const artwork = new Map<string, [LucideIconData, string]>([
  ['Arte', [LucidePalette.icon, 'violet']],
  ['Biologia', [LucideDna.icon, 'mint']],
  ['Educação Física', [LucideDumbbell.icon, 'peach']],
  ['Espanhol', [LucideMessageCircle.icon, 'rose']],
  ['Filosofia', [LucideBrain.icon, 'blue']],
  ['Física', [LucideAtom.icon, 'violet']],
  ['Geografia', [LucideEarth.icon, 'mint']],
  ['História', [LucideLandmark.icon, 'peach']],
  ['Inglês', [LucideLanguages.icon, 'blue']],
  ['Língua Portuguesa', [LucideBookOpen.icon, 'violet']],
  ['Matemática', [LucideCalculator.icon, 'blue']],
  ['Química', [LucideFlaskConical.icon, 'mint']],
  ['Redação', [LucideFeather.icon, 'rose']],
  ['Sociologia', [LucideUsers.icon, 'peach']],
]);

@Component({
  selector: 'app-subject-art',
  imports: [LucideDynamicIcon],
  template: '<svg [lucideIcon]="art()?.[0] ?? notebook" aria-hidden="true"></svg>',
  styleUrl: './subject-art.css',
  host: { '[attr.data-color]': "art()?.[1] ?? 'violet'", 'aria-hidden': 'true' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SubjectArt {
  readonly subject = input.required<Item>();
  protected readonly notebook = LucideNotebookText.icon;
  protected readonly art = computed(() => this.subject().global ? artwork.get(this.subject().name) : undefined);
}
