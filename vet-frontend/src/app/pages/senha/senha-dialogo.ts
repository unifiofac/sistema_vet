import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { AbstractControl, FormControl, FormGroup, ValidationErrors, Validators } from '@angular/forms';
import { MatDialogRef } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { AuthService } from '../../services/auth';

function confirmacaoIgual(grupo: AbstractControl): ValidationErrors | null {
  const nova = grupo.get('novaSenha')?.value;
  const confirmacao = grupo.get('confirmacao')?.value;
  return nova === confirmacao ? null : { diferente: true };
}

@Component({
  selector: 'app-senha-dialogo',
  standalone: false,
  template: `
    <h2 mat-dialog-title>Alterar senha</h2>
    <form [formGroup]="form" (ngSubmit)="salvar()">
      <mat-dialog-content class="campos">
        <mat-form-field appearance="outline">
          <mat-label>Senha atual</mat-label>
          <input matInput type="password" autocomplete="current-password" formControlName="senhaAtual" />
          <mat-error>Informe a senha atual</mat-error>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Nova senha (mín. 6 caracteres)</mat-label>
          <input matInput type="password" autocomplete="new-password" formControlName="novaSenha" />
          <mat-error>A senha deve ter de 6 a 72 caracteres</mat-error>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Repita a nova senha</mat-label>
          <input matInput type="password" autocomplete="new-password" formControlName="confirmacao" />
        </mat-form-field>
        @if (form.hasError('diferente') && form.controls.confirmacao.touched) {
          <p class="erro">As senhas não são iguais.</p>
        }
        @if (erro()) {
          <p class="erro">{{ erro() }}</p>
        }
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" [mat-dialog-close]="false">Cancelar</button>
        <button mat-flat-button type="submit" [disabled]="salvando()">{{ salvando() ? 'Salvando...' : 'Salvar' }}</button>
      </mat-dialog-actions>
    </form>
  `,
  styles: `
    .campos { display: flex; flex-direction: column; min-width: 300px; padding-top: 8px; }
    .erro { color: #b3261e; margin: 0 0 8px; }
  `,
})
export class SenhaDialogo {
  private auth = inject(AuthService);
  private ref = inject(MatDialogRef<SenhaDialogo, boolean>);
  private aviso = inject(MatSnackBar);

  erro = signal('');
  salvando = signal(false);

  form = new FormGroup(
    {
      senhaAtual: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
      novaSenha: new FormControl('', {
        nonNullable: true,
        validators: [Validators.required, Validators.minLength(6), Validators.maxLength(72)],
      }),
      confirmacao: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    },
    { validators: confirmacaoIgual },
  );

  salvar() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.erro.set('');
    this.salvando.set(true);
    const { senhaAtual, novaSenha } = this.form.getRawValue();
    this.auth.alterarSenha(senhaAtual, novaSenha).subscribe({
      next: () => {
        this.aviso.open('Senha alterada.', 'OK', { duration: 4000 });
        this.ref.close(true);
      },
      error: (e: HttpErrorResponse) => {
        this.salvando.set(false);
        this.erro.set(this.textoErro(e));
      },
    });
  }

  private textoErro(e: HttpErrorResponse): string {
    if (e.error?.campos) return Object.values(e.error.campos).join(' ');
    return e.error?.mensagem ?? 'Não foi possível alterar a senha.';
  }
}
