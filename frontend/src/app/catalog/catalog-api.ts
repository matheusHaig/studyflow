import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, EMPTY, Observable, switchMap, throwError } from 'rxjs';
import { AccountApi } from '../account-api';

export interface Item {
  id: number;
  name: string;
  global: boolean;
}

export interface Subject extends Item {
  topicCount: number;
}

const subjects = '/api/catalog/subjects';
const activity = { headers: { 'X-StudyFlow-Activity': 'user' } };

@Injectable({ providedIn: 'root' })
export class CatalogApi {
  private readonly http = inject(HttpClient);
  private readonly account = inject(AccountApi);
  private readonly router = inject(Router);

  list() {
    return this.authorized(this.http.get<Subject[]>(subjects, activity));
  }

  topics(subject: Item, initiated = true) {
    return this.authorized(this.http.get<Item[]>(this.path(subject), initiated ? activity : {}));
  }

  save(name: string, subject?: Item, item?: Item) {
    const path = this.path(subject);
    return this.authorized(this.http.get<void>('/api/auth/csrf').pipe(
      switchMap(() => item
        ? this.http.patch<Item>(path + '/' + item.id, { name }, activity)
        : this.http.post<Item>(path, { name }, activity)),
    ));
  }

  private path(subject?: Item) {
    return subject ? subjects + '/' + subject.id + '/topics' : subjects;
  }

  private authorized<T>(request: Observable<T>) {
    return request.pipe(catchError((error: HttpErrorResponse) => {
      if (error.status !== 401 && error.status !== 403) return throwError(() => error);
      this.account.clearSession();
      void this.router.navigateByUrl('/entrar', { replaceUrl: true });
      return EMPTY;
    }));
  }
}
