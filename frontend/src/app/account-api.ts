import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of, switchMap, tap } from 'rxjs';
import { CatalogSession } from './catalog/catalog-session';

interface Account {
  id: number;
  email: string;
}

@Injectable({ providedIn: 'root' })
export class AccountApi {
  private readonly http = inject(HttpClient);
  private readonly catalog = inject(CatalogSession);
  private readonly current = signal<Account | null>(null);
  readonly account = this.current.asReadonly();

  clearSession() {
    this.catalog.reset();
    this.current.set(null);
  }

  session() {
    return this.http.get<Account>('/api/auth/session').pipe(
      tap({
        next: account => {
          this.catalog.resume(account.id);
          this.current.set(account);
        },
        error: () => this.clearSession(),
      }),
    );
  }

  authenticate(action: 'register' | 'login', email: string, password: string) {
    return this.write<Account>(action, { email: email.trim(), password }).pipe(
      tap(account => {
        this.catalog.reset(account.id);
        this.current.set(account);
      }),
    );
  }

  logout() {
    return this.write<void>('logout', {}).pipe(tap(() => this.clearSession()));
  }

  private write<T>(action: string, body: object) {
    return this.http.get<void>('/api/auth/csrf').pipe(
      switchMap(() => this.http.post<T>('/api/auth/' + action, body)),
      switchMap(result => this.http.get<void>('/api/auth/csrf').pipe(
        map(() => result),
        // The write already succeeded. The next write fetches a fresh token.
        catchError(() => of(result)),
      )),
    );
  }
}

export const requireSession: CanActivateFn = (_, state) => {
  const api = inject(AccountApi);
  const router = inject(Router);
  return api.session().pipe(
    map(() => true),
    catchError((error: HttpErrorResponse) => of(router.createUrlTree(['/entrar'], {
      queryParams: error.status === 401 || state.url === '/' ? {} : { aviso: 'indisponivel' },
    }))),
  );
};
