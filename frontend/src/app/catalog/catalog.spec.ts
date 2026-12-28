import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { AccountApi, requireSession } from '../account-api';
import { Catalog } from './catalog';

@Component({ template: 'Entrar' })
class Login {}

const path = '/api/catalog/subjects';
const globalSubject = { id: 1, name: 'Física', global: true, topicCount: 0 };
const ownSubject = { id: 2, name: 'Cálculo', global: false, topicCount: 1 };
const unavailable = { status: 503, statusText: 'Unavailable' };

describe('Catálogo', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;
  let page: HTMLElement;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([
        { path: 'materias', component: Catalog, canActivate: [requireSession] },
        { path: 'entrar', component: Login },
      ])],
    });
    http = TestBed.inject(HttpTestingController);
    harness = await RouterTestingHarness.create();
    const route = harness.navigateByUrl('/materias', Catalog);
    await vi.waitFor(() => http.expectOne('/api/auth/session').flush({ id: 7, email: 'a@example.org' }));
    await route;
    page = harness.routeNativeElement!;
  });

  afterEach(() => http.verify());

  function button(text: string) {
    return Array.from(page.querySelectorAll('button')).find(entry => entry.textContent.trim() === text)!;
  }

  async function load() {
    http.expectOne(path).flush([globalSubject, ownSubject]);
    await harness.fixture.whenStable();
    page.querySelector<HTMLButtonElement>('[data-subject="1"]')!.click();
    http.expectOne(path + '/1/topics').flush([]);
    await harness.fixture.whenStable();
  }

  it('distingue falha de consulta de lista vazia e permite tentar novamente', async () => {
    http.expectOne(path).flush(null, unavailable);
    await harness.fixture.whenStable();
    expect(page.textContent).toContain('Não foi possível carregar as matérias');
    button('Tentar novamente').click();
    await load();
    expect(page.textContent).toContain('ainda não tem assuntos');
    expect(page.querySelector('[aria-label="Renomear matéria"]')).toBeNull();
    button('Matérias').click();
    await harness.fixture.whenStable();
    page.querySelector<HTMLButtonElement>('[data-subject="2"]')!.click();
    http.expectOne(path + '/2/topics').flush(null, unavailable);
    await harness.fixture.whenStable();
    expect(page.querySelector('[aria-label="Renomear matéria"]')).toBeTruthy();
    expect(page.textContent).toContain('Não foi possível carregar os assuntos');
    expect(page.textContent).not.toContain('ainda não tem assuntos');
  });

  it('descarta a resposta da matéria anterior após mudar a seleção', async () => {
    http.expectOne(path).flush([globalSubject, ownSubject]);
    await harness.fixture.whenStable();
    http.expectNone(path + '/1/topics');
    page.querySelector<HTMLButtonElement>('[data-subject="1"]')!.click();
    await harness.fixture.whenStable();
    const previous = http.expectOne(path + '/1/topics');
    button('Matérias').click();
    await harness.fixture.whenStable();
    page.querySelector<HTMLButtonElement>('[data-subject="2"]')!.click();
    expect(previous.cancelled).toBe(true);
    http.expectOne(path + '/2/topics').flush([{ id: 3, name: 'Limites', global: false }]);
    await harness.fixture.whenStable();
    expect(page.querySelector('[aria-label="Renomear Limites"]')).toBeTruthy();
  });

  it('valida antes de enviar e mantém o formulário em caso de conflito ou falha', async () => {
    await load();
    const dialog = page.querySelector('dialog')!;
    dialog.showModal = () => dialog.setAttribute('open', '');
    button('Novo assunto').click();
    const input = dialog.querySelector('input')!;
    const submit = async (name: string) => {
      input.value = name;
      input.dispatchEvent(new Event('input'));
      page.querySelector('form')!.dispatchEvent(new Event('submit', { cancelable: true }));
      await harness.fixture.whenStable();
    };
    for (const invalid of ['', '   ', ' A ', '++', 'a'.repeat(101)]) {
      await submit(invalid);
      expect(page.textContent).toContain('2 a 100');
      http.expectNone('/api/auth/csrf');
    }
    await submit('  Óptica   2   ');
    http.expectOne('/api/auth/csrf').flush(null);
    const request = http.expectOne(path + '/1/topics');
    expect(request.request.body).toEqual({ name: 'Óptica 2' });
    expect(request.request.headers.get('X-StudyFlow-Activity')).toBe('user');
    request.flush({ code: 'name_in_use' }, { status: 409, statusText: 'Conflict' });
    await harness.fixture.whenStable();
    expect(page.textContent).toContain('já está em uso');
    await submit('Ondas');
    http.expectOne('/api/auth/csrf').flush(null);
    http.expectOne(path + '/1/topics').flush(null, unavailable);
    await harness.fixture.whenStable();
    expect(page.textContent).toContain('Não foi possível salvar');
    expect(input.value).toBe('Ondas');
    expect(dialog.open).toBe(true);
  });

  it('limpa a conta e volta à entrada após expiração', async () => {
    http.expectOne(path).flush(null, { status: 401, statusText: 'Unauthorized' });
    await harness.fixture.whenStable();
    expect(TestBed.inject(Router).url).toBe('/entrar');
    expect(TestBed.inject(AccountApi).account()).toBeNull();
  });
});
