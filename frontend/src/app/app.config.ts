import { provideHttpClient } from '@angular/common/http';
import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { requireSession } from './account-api';

const access = () => import('./access').then(module => module.Access);
const privatePage = {
  title: 'Minha conta | StudyFlow',
  canActivate: [requireSession],
  loadComponent: () => import('./account').then(module => module.Account),
};

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideHttpClient(),
    provideRouter([
      { path: 'entrar', title: 'Entrar | StudyFlow', loadComponent: access },
      { path: 'cadastro', title: 'Criar conta | StudyFlow', loadComponent: access },
      { path: 'conta', ...privatePage },
      {
        path: 'planejamento',
        title: 'Planejador semanal | StudyFlow',
        canActivate: [requireSession],
        loadComponent: () => import('./routine/planner').then(module => module.Planner),
      },
      {
        path: 'materias',
        title: 'Matérias | StudyFlow',
        canActivate: [requireSession],
        loadComponent: () => import('./catalog/catalog').then(module => module.Catalog),
      },
      { path: '', pathMatch: 'full', ...privatePage },
      { path: '**', redirectTo: '' },
    ]),
  ],
};
