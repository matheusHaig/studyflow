import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Planner } from './planner';

describe('Planejador semanal', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
  });

  it.each([409, 503])('preserva a rotina quando a gravação retorna %i', async status => {
    const fixture = TestBed.createComponent(Planner);
    const http = TestBed.inject(HttpTestingController);
    const page: HTMLElement = fixture.nativeElement;
    http.expectOne('/api/catalog/subjects').flush([{ id: 1, name: 'Física', global: true }]);
    http.expectOne('/api/routine').flush({
      version: 2, blocks: [{ subjectId: 1, day: 2, start: 480, end: 540 }],
    });
    await fixture.whenStable();
    const dialog = page.querySelector('dialog')!;
    dialog.showModal = () => dialog.open = true;
    page.querySelector<HTMLButtonElement>('.block')!.click();
    await fixture.whenStable();
    page.querySelector<HTMLButtonElement>('.remove')!.click();
    http.expectOne('/api/auth/csrf').flush(null);
    const save = http.expectOne({ method: 'PUT', url: '/api/routine' });
    expect(save.request.body).toEqual({ version: 2, blocks: [] });
    save.flush(null, { status, statusText: 'Error' });
    await fixture.whenStable();
    expect(page.querySelector('.block')?.textContent).toContain('Física');
    expect(dialog.querySelector('[role=alert]')?.textContent)
      .toContain(status === 409 ? 'outra aba' : 'Não foi possível salvar');
    http.verify();
  });
});
