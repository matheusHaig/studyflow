import { NgOptimizedImage } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { afterNextRender, ChangeDetectionStrategy, Component, DestroyRef, ElementRef, inject, Injector, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import {
  LucideArrowLeft, LucideFileText, LucideLayers, LucideStar,
  LucidePencil, LucidePlus, LucideX,
} from '@lucide/angular';
import { Subscription } from 'rxjs';
import { AccountApi } from '../account-api';
import { ActionButton } from '../action-button';
import { CatalogApi, Item, Subject } from './catalog-api';
import { CatalogSession } from './catalog-session';
import { SubjectArt } from './subject-art';
import { SubjectLibrary } from './subject-library';

interface Editor {
  subject?: Item;
  item?: Item;
}

const invalidName = 'Use de 2 a 100 caracteres, com pelo menos uma letra ou um número.';

@Component({
  selector: 'app-catalog',
  imports: [
    NgOptimizedImage, ReactiveFormsModule, ActionButton,
    LucideArrowLeft, LucideFileText, LucideLayers, LucideStar, SubjectArt, SubjectLibrary,
    LucidePencil, LucidePlus, LucideX,
  ],
  templateUrl: './catalog.html',
  styleUrls: ['./catalog.css', './editor.css'],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Catalog {
  private readonly api = inject(CatalogApi);
  private readonly destroyRef = inject(DestroyRef);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');
  private readonly input = viewChild.required<ElementRef<HTMLInputElement>>('input');
  private topicRequest?: Subscription;

  protected readonly account = inject(AccountApi).account;
  protected readonly session = inject(CatalogSession);
  private readonly injector = inject(Injector);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly library = viewChild.required(SubjectLibrary);
  protected readonly subjects = signal<Subject[]>([]);
  protected readonly selected = signal<Item | undefined>(undefined);
  protected readonly topics = signal<Item[]>([]);
  protected readonly loading = signal(false);
  protected readonly failed = signal(false);
  protected readonly editor = signal<Editor>({});
  protected readonly name = new FormControl('', { nonNullable: true });
  protected readonly saving = signal(false);
  protected readonly error = signal('');

  constructor() {
    this.load();
  }

  protected load() {
    this.failed.set(false);
    this.loading.set(true);
    this.api.list().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: subjects => {
        this.subjects.set(subjects);
        this.loading.set(false);
      },
      error: () => this.fail(),
    });
  }

  protected open(subject: Item, initiated = true) {
    this.topicRequest?.unsubscribe();
    this.selected.set(subject);
    this.failed.set(false);
    this.loading.set(true);
    this.topics.set([]);
    this.focusAfterRender('h1[tabindex]');
    this.topicRequest = this.api.topics(subject, initiated).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: items => {
        this.loading.set(false);
        this.topics.set(items);
        this.session.visit(subject.id);
        this.updateCount(subject.id);
      },
      error: () => this.fail(),
    });
  }

  protected back(subject: Item) {
    this.topicRequest?.unsubscribe();
    this.loading.set(false);
    this.failed.set(false);
    this.selected.set(undefined);
    this.focusAfterRender('[data-subject="' + subject.id + '"]', true);
  }

  private focusAfterRender(selector: string, returning = false) {
    afterNextRender(() => {
      const host = this.host.nativeElement;
      const target = host.querySelector<HTMLElement>(selector) ?? host.querySelector<HTMLElement>('input[type=search]');
      if (!returning) host.ownerDocument.documentElement.scrollTop = 0;
      target?.focus({ preventScroll: !returning });
    }, { injector: this.injector });
  }

  private fail() {
    this.loading.set(false);
    this.failed.set(true);
  }

  private updateCount(id: number) {
    this.subjects.update(items => items.map(entry =>
      entry.id === id ? { ...entry, topicCount: this.topics().length } : entry
    ));
  }

  protected edit(subject?: Item, item?: Item) {
    this.editor.set({ subject, item });
    this.name.reset(item?.name ?? '');
    this.error.set('');
    this.dialog().nativeElement.showModal();
    this.input().nativeElement.select();
  }

  protected save() {
    if (this.saving()) return;
    const name = this.name.value.replace(/\p{White_Space}+/gu, ' ').replace(/^ | $/g, '');
    const length = Array.from(name).length;
    if (length < 2 || length > 100 || !/[\p{L}\p{N}]/u.test(name) || /[\p{Cc}\p{Cs}]/u.test(name)) {
      this.showError(invalidName);
      return;
    }
    const { subject, item } = this.editor();
    this.saving.set(true);
    this.error.set('');
    this.api.save(name, subject, item).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: saved => {
        this.saving.set(false);
        this.dialog().nativeElement.close();
        if (subject) {
          this.topics.update(items => item
            ? items.map(entry => entry.id === saved.id ? saved : entry)
            : [saved, ...items]);
          this.updateCount(subject.id);
        } else if (item) {
          this.subjects.update(items => items.map(entry =>
            entry.id === saved.id ? { ...entry, name: saved.name } : entry
          ));
          if (this.selected()) this.selected.set(saved);
          else this.library().showAll();
        } else {
          this.subjects.update(items => [...items, { ...saved, topicCount: 0 }]);
          this.library().showAll();
          this.open(saved, false);
        }
      },
      error: (response: HttpErrorResponse) => {
        this.saving.set(false);
        const code = response.error?.code;
        if (code === 'name_in_use') this.showError('Esse nome já está em uso. Escolha outro.');
        else if (code === 'invalid_name') this.showError(invalidName);
        else this.showError('Não foi possível salvar. Tente novamente.');
      },
    });
  }

  private showError(message: string) {
    this.error.set(message);
    this.input().nativeElement.focus();
  }
}
