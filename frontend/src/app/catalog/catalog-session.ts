import { Injectable, signal } from '@angular/core';

const key = 'studyflow.catalog';
const validIds = (ids: unknown): ids is number[] => Array.isArray(ids) && ids.every(Number.isSafeInteger);

@Injectable({ providedIn: 'root' })
export class CatalogSession {
  private owner?: number;
  private readonly stars = signal<number[]>([]);
  private readonly history = signal<number[]>([]);
  readonly favorites = this.stars.asReadonly();
  readonly recent = this.history.asReadonly();

  resume(owner: number) {
    if (this.owner === owner) return;
    this.owner = owner;
    try {
      const saved = JSON.parse(sessionStorage.getItem(key) ?? 'null');
      if (saved?.owner === owner && validIds(saved.favorites) && validIds(saved.recent)) {
        this.stars.set(saved.favorites);
        this.history.set(saved.recent);
        return;
      }
    } catch { /* A aba pode não permitir armazenamento. */ }
    this.reset(owner);
  }

  reset(owner?: number) {
    this.owner = owner;
    this.stars.set([]);
    this.history.set([]);
    this.persist();
  }

  toggle(id: number) {
    this.stars.update(ids => ids.includes(id) ? ids.filter(value => value !== id) : [...ids, id]);
    this.persist();
  }

  visit(id: number) {
    this.history.update(ids => [id, ...ids.filter(value => value !== id)]);
    this.persist();
  }

  private persist() {
    try {
      if (this.owner === undefined || (!this.stars().length && !this.history().length)) {
        sessionStorage.removeItem(key);
      } else {
        sessionStorage.setItem(key, JSON.stringify({
          owner: this.owner, favorites: this.stars(), recent: this.history(),
        }));
      }
    } catch { /* Manter os dados apenas em memória se a aba bloquear o armazenamento. */ }
  }
}
