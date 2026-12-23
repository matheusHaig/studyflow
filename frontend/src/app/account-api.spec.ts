import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Component } from '@angular/core';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { AccountApi, requireSession } from './account-api';

@Component({ template: 'Conta' })
class PrivatePage {}
@Component({ template: 'Entrar' })
class LoginPage {}

describe('AccountApi', () => {
  let api: AccountApi;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([
        { path: 'conta', component: PrivatePage, canActivate: [requireSession] },
        { path: 'entrar', component: LoginPage },
      ])],
    });
    api = TestBed.inject(AccountApi);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('keeps a successful registration when the CSRF refresh fails', () => {
    const account = { id: 1, email: 'estudante@example.org' };
    const password = ' senha com espaços ';
    let received: unknown;
    api.authenticate('register', ' ' + account.email + ' ', password).subscribe(value => {
      received = value;
    });
    http.expectOne('/api/auth/csrf').flush(null);
    const registration = http.expectOne({ method: 'POST', url: '/api/auth/register' });
    expect(registration.request.body).toEqual({ email: account.email, password });
    registration.flush(account);
    http.expectOne('/api/auth/csrf').flush(null, { status: 503, statusText: 'Unavailable' });
    expect(received).toEqual(account);
    expect(api.account()).toEqual(account);
  });

  it('redirects to login when the server reports an expired session', async () => {
    const harness = await RouterTestingHarness.create();
    const navigation = harness.navigateByUrl('/conta', LoginPage);
    await vi.waitFor(() => http.expectOne('/api/auth/session')
      .flush(null, { status: 401, statusText: 'Unauthorized' }));
    await navigation;
    expect(harness.routeNativeElement?.textContent).toContain('Entrar');
    expect(api.account()).toBeNull();
  });
});
