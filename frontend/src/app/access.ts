import { ChangeDetectionStrategy, Component, ElementRef, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { AbstractControl, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { LucideEye, LucideEyeOff, LucideInfo } from '@lucide/angular';
import { AccountApi } from './account-api';
import { ActionButton } from './action-button';

const messages: Record<string, string> = {
  invalid_input: 'Confira o e-mail e a senha.',
  invalid_password_length: 'Use de 15 a 128 caracteres na senha.',
  choose_another_password: 'Essa senha é comum ou apareceu em um vazamento. Escolha outra.',
  registration_failed: 'Não foi possível criar a conta. Confira os dados ou tente entrar.',
  invalid_credentials: 'E-mail ou senha incorretos.',
  login_required: 'Conta criada. Entre com seu e-mail e senha.',
  try_again_later: 'Muitas tentativas. Aguarde alguns minutos e tente novamente.',
};

@Component({
  selector: 'app-access',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ReactiveFormsModule, RouterLink, LucideEye, LucideEyeOff, LucideInfo, ActionButton],
  templateUrl: './access.html',
  styleUrl: './access.css',
})
export class Access {
  private readonly route = inject(ActivatedRoute).snapshot;
  private readonly router = inject(Router);
  private readonly api = inject(AccountApi);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  protected readonly registering = this.route.routeConfig?.path === 'cadastro';
  protected readonly pending = signal(false);
  protected readonly error = signal(this.route.queryParamMap.has('aviso')
    ? 'Não foi possível verificar sua sessão. Tente entrar novamente.' : '');
  protected readonly fields = this.registering ? ['password', 'confirm'] as const : ['password'] as const;
  protected readonly visible = { password: signal(false), confirm: signal(false) };

  protected readonly form = inject(FormBuilder).nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, (control: AbstractControl<string>) => {
      const length = Array.from(control.value).length;
      return this.registering && (length < 15 || length > 128) ? { length: true } : null;
    }]],
    confirm: ['', this.registering ? Validators.required : []],
  }, { validators: group => this.registering && group.value.password !== group.value.confirm
    ? { mismatch: true } : null });

  protected submit() {
    if (this.pending()) return;
    this.form.markAllAsTouched();
    this.error.set('');
    if (this.form.invalid) {
      const firstInvalid = this.host.nativeElement.querySelector<HTMLInputElement>('input.ng-invalid');
      (firstInvalid ?? this.host.nativeElement.querySelector<HTMLInputElement>('#confirm'))?.focus();
      return;
    }
    this.pending.set(true);
    const { email, password } = this.form.getRawValue();
    this.api.authenticate(this.registering ? 'register' : 'login', email, password).subscribe({
      next: () => this.router.navigateByUrl('/conta', { replaceUrl: true }),
      error: (failure: HttpErrorResponse) => {
        this.pending.set(false);
        this.error.set(messages[failure.error?.code] ?? 'Serviço indisponível. Tente novamente em instantes.');
      },
    });
  }
}
