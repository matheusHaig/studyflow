import { ChangeDetectionStrategy, Component, computed, inject, input, output, signal } from '@angular/core';
import {
  LucideArrowUpDown, LucideChevronDown, LucideLayers, LucideLayoutGrid, LucideLibraryBig,
  LucideClock, LucideList, LucidePencil, LucidePlus, LucideSearch, LucideStar, LucideX,
} from '@lucide/angular';
import { Subject } from './catalog-api';
import { CatalogSession } from './catalog-session';
import { SubjectArt } from './subject-art';

const compare = new Intl.Collator('pt-BR', { sensitivity: 'base', numeric: true });

function searchKey(text: string) {
  return text.trim().replace(/\s+/g, ' ').normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();
}

@Component({
  selector: 'app-subject-library',
  imports: [
    LucideArrowUpDown, LucideChevronDown, LucideLayers, LucideLayoutGrid, LucideLibraryBig,
    LucideClock, LucideList, LucidePencil, LucidePlus, LucideSearch, LucideStar, LucideX, SubjectArt,
  ],
  templateUrl: './subject-library.html',
  styleUrls: ['./subject-library.css', './subject-cards.css'],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SubjectLibrary {
  readonly subjects = input.required<Subject[]>();
  readonly loading = input.required<boolean>();
  readonly failed = input.required<boolean>();
  readonly openSubject = output<Subject>();
  readonly editSubject = output<Subject | undefined>();
  readonly retry = output<void>();

  protected readonly session = inject(CatalogSession);
  protected readonly filter = signal<'all' | 'favorites' | 'recent'>('all');
  protected readonly search = signal('');
  protected readonly order = signal('name');
  protected readonly list = signal(false);
  protected readonly matches = computed(() => {
    const key = searchKey(this.search());
    const order = this.order();
    const filter = this.filter();
    let entries = this.subjects();
    if (filter === 'favorites') {
      const favorites = new Set(this.session.favorites());
      entries = entries.filter(item => favorites.has(item.id));
    } else if (filter === 'recent') {
      const byId = new Map(entries.map(item => [item.id, item]));
      entries = this.session.recent().map(id => byId.get(id)).filter(item => item !== undefined);
    }
    const found = entries.filter(item => searchKey(item.name).includes(key));
    if (filter === 'recent') return found;
    return found.sort((a, b) => {
      if (order === 'topics' && a.topicCount !== b.topicCount) return b.topicCount - a.topicCount;
      return compare.compare(a.name, b.name) * (order === 'reverse' ? -1 : 1);
    });
  });

  showAll() {
    this.search.set('');
    this.filter.set('all');
  }
}
