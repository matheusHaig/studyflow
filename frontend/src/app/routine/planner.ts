import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, computed, effect, ElementRef, inject, signal, viewChild } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import {
  LucideCalendarDays, LucideChevronLeft, LucideChevronRight, LucideInfo, LucidePlus, LucideX,
} from '@lucide/angular';
import { forkJoin, switchMap } from 'rxjs';
import { AccountApi } from '../account-api';
import { CatalogApi, Subject } from '../catalog/catalog-api';
import { SubjectArt } from '../catalog/subject-art';

interface Block {
  subjectId: number;
  day: number;
  start: number;
  end: number;
}

interface Routine {
  version: number;
  blocks: Block[];
  colors?: Record<number, string>;
}

const activity = { headers: { 'X-StudyFlow-Activity': 'user' } };
const rangeFormat = new Intl.DateTimeFormat('pt-BR', { day: 'numeric', month: 'long', year: 'numeric' });

function minutes(value: string) {
  const [hours, minute] = value.split(':').map(Number);
  return hours * 60 + minute;
}

function time(value: number) {
  return [Math.floor(value / 60), value % 60].map(n => String(n).padStart(2, '0')).join(':');
}

@Component({
  selector: 'app-planner',
  imports: [ReactiveFormsModule, SubjectArt, LucideCalendarDays, LucideChevronLeft,
    LucideChevronRight, LucideInfo, LucidePlus, LucideX],
  templateUrl: './planner.html',
  styleUrls: ['../catalog/editor.css', './planner.css', './planner-editor.css'],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Planner {
  private readonly http = inject(HttpClient);
  private readonly catalog = inject(CatalogApi);
  private readonly account = inject(AccountApi);
  private readonly router = inject(Router);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('editor');
  protected readonly time = time;
  protected readonly days = ['Segunda', 'Terça', 'Quarta', 'Quinta', 'Sexta', 'Sábado', 'Domingo'];
  protected readonly focusDate = signal(new Date());
  protected readonly week = computed(() => {
    const current = this.focusDate();
    const monday = current.getDate() - (current.getDay() + 6) % 7;
    return this.days.map((name, index) => {
      const date = new Date(current.getFullYear(), current.getMonth(), monday + index, 12);
      return { name, date, day: index + 1, today: date.toDateString() === new Date().toDateString() };
    });
  });
  protected readonly range = computed(() => rangeFormat.formatRange(this.week()[0].date, this.week()[6].date));
  protected readonly routine = signal<Routine>({ version: 0, blocks: [] });
  protected readonly subjects = signal<Subject[]>([]);
  protected readonly loading = signal(true);
  protected readonly failed = signal(false);
  protected readonly saving = signal(false);
  protected readonly conflict = signal(false);
  protected readonly error = signal('');
  protected readonly editing = signal<Block | null>(null);
  protected readonly palette = [
    { name: 'Roxo', value: '#7c3aed' }, { name: 'Azul', value: '#2563eb' },
    { name: 'Verde', value: '#059669' }, { name: 'Laranja', value: '#ea580c' },
    { name: 'Rosa', value: '#db2777' }, { name: 'Turquesa', value: '#0891b2' },
  ];
  private readonly calendar = viewChild<ElementRef<HTMLElement>>('calendar');
  private readonly size = signal({ width: 1000, height: 600 });
  protected readonly page = signal(0);
  protected readonly form = inject(FormBuilder).nonNullable.group({
    subjectId: 0, day: 1, start: '08:00', end: '09:00', color: this.palette[0].value,
  });

  protected color(id: number) {
    return this.routine().colors?.[id] ?? this.palette[0].value;
  }

  protected readonly grid = computed(() => {
    const { width, height } = this.size();
    const blocks = this.routine().blocks;
    const edges = blocks.flatMap(block => [block.start, block.end]);
    const first = Math.floor(Math.min(480, ...edges) / 60);
    const last = Math.ceil(Math.max(840, ...edges) / 60);
    const hours = Array.from({ length: last - first }, (_, i) => (first + i) * 60);
    const ticks = [...new Set([...hours, ...edges, last * 60])].sort((a, b) => a - b);
    const row = (minute: number) => ticks.indexOf(minute) + 2;
    // Allocate a readable minimum to each hour and block before sharing the spare height.
    const available = height - 64;
    const pixelsPerMinute = available / ((last - first) * 60);
    const proportional = pixelsPerMinute * 60 >= 24 &&
      blocks.every(block => (block.end - block.start) * pixelsPerMinute >= 56);
    const offsets = new Map<number, number>([[ticks[0], 0]]);
    const tracks: number[] = [];
    for (const end of ticks.slice(1)) {
      const top = offsets.get(ticks[tracks.length])!;
      let bottom = end % 60 === 0 ? offsets.get(end - 60)! + 24 : top;
      for (const block of blocks) {
        if (block.end === end) bottom = Math.max(bottom, offsets.get(block.start)! + 56);
      }
      offsets.set(end, Math.max(top, bottom));
      tracks.push(Math.max(0, bottom - top));
    }
    const spare = available - offsets.get(last * 60)!;
    const agenda = width < 830 || spare < 0;
    const capacity = Math.max(1, Math.floor(height / 56) - 2);
    const pages = agenda ? Math.max(1, Math.ceil(blocks.length / capacity)) : 1;
    const page = Math.min(this.page(), pages - 1);
    const visible = agenda ? blocks.slice(page * capacity, (page + 1) * capacity) : blocks;
    const rows = tracks.map((min, i) => {
      const duration = ticks[i + 1] - ticks[i];
      if (proportional) return duration * pixelsPerMinute + 'px';
      const fraction = duration / ((last - first) * 60);
      return min + Math.max(0, spare) * fraction + 'px';
    });
    return {
      agenda, page, pages, rows: '64px ' + rows.join(' '),
      hours: hours.map(hour => ({ label: time(hour), row: row(hour) + ' / ' + row(hour + 60) })),
      cards: visible.map(block => ({
        block, row: row(block.start) + ' / ' + row(block.end),
        subject: this.subjects().find(s => s.id === block.subjectId),
      })),
    };
  });

  constructor() {
    effect(cleanup => {
      const element = this.calendar()?.nativeElement;
      if (!element || typeof ResizeObserver === 'undefined') return;
      const observer = new ResizeObserver(([entry]) => this.size.set(entry.contentRect));
      observer.observe(element);
      cleanup(() => observer.disconnect());
    });
    this.load();
  }

  protected load() {
    this.loading.set(true);
    this.failed.set(false);
    forkJoin({ subjects: this.catalog.list(), routine: this.http.get<Routine>('/api/routine', activity) })
      .subscribe({
        next: ({ subjects, routine }) => {
          this.subjects.set(subjects);
          this.routine.set(routine);
          this.loading.set(false);
        },
        error: error => {
          this.loading.set(false);
          if (!this.expired(error)) this.failed.set(true);
        },
      });
  }

  protected move(offset: number) {
    const date = new Date(this.focusDate());
    date.setDate(date.getDate() + offset * 7);
    this.focusDate.set(offset ? date : new Date());
  }

  protected open(block?: Block, day = (new Date().getDay() || 7)) {
    this.editing.set(block ?? null);
    this.error.set('');
    this.conflict.set(false);
    this.form.reset({
      subjectId: block?.subjectId ?? 0, day: block?.day ?? day,
      color: this.color(block?.subjectId ?? 0),
      start: time(block?.start ?? 480), end: time((block?.end ?? 540) % 1440),
    });
    this.dialog().nativeElement.showModal();
  }

  protected save(remove = false) {
    if (this.saving() || this.conflict()) return;
    const { version, blocks } = this.routine();
    const updated = blocks.filter(block => block !== this.editing());
    const value = this.form.getRawValue();
    if (!remove) {
      const start = minutes(value.start);
      const end = value.end === '00:00' ? 1440 : minutes(value.end);
      if (!value.subjectId) return this.error.set('Selecione uma matéria.');
      if (!(start < end)) return this.error.set('O término deve ser depois do início.');
      if (updated.some(b => b.day === value.day && start < b.end && end > b.start)) {
        return this.error.set('Já existe uma atividade nesse horário. Escolha outro intervalo.');
      }
      updated.push({ day: value.day, subjectId: value.subjectId, start, end });
    }
    this.error.set('');
    this.saving.set(true);
    const change = { version, blocks: updated,
      colors: remove ? undefined : { [value.subjectId]: value.color } };
    this.http.get<void>('/api/auth/csrf').pipe(
      switchMap(() => this.http.put<Routine>('/api/routine', change, activity)),
    ).subscribe({
      next: routine => {
        this.saving.set(false);
        this.routine.set(routine);
        this.dialog().nativeElement.close();
      },
      error: (error: HttpErrorResponse) => {
        this.saving.set(false);
        if (this.expired(error)) return;
        this.conflict.set(error.status === 409);
        this.error.set(this.conflict()
          ? 'A rotina mudou em outra aba. Recarregue a semana para editar.'
          : 'Não foi possível salvar. Confira a matéria e os horários e tente novamente.');
      },
    });
  }

  private expired(error: HttpErrorResponse) {
    if (error.status !== 401 && error.status !== 403) return false;
    this.account.clearSession();
    void this.router.navigateByUrl('/entrar', { replaceUrl: true });
    return true;
  }
}
