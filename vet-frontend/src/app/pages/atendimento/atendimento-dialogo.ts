import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { AgendaService } from '../../services/agenda';
import { Registro } from '../../services/crud';

@Component({
  selector: 'app-atendimento-dialogo',
  standalone: false,
  template: `
    <h2 mat-dialog-title>Atendimento de {{ consulta['nomePaciente'] }}</h2>
    <form [formGroup]="form" (ngSubmit)="salvar()">
      <mat-dialog-content class="campos">
        <p class="contexto">
          {{ consulta['dataHora'] | date: 'dd/MM/yyyy HH:mm' }} · {{ consulta['nomeVeterinario'] }} · {{ consulta['motivo'] }}
        </p>
        <mat-form-field appearance="outline">
          <mat-label>Diagnóstico</mat-label>
          <textarea matInput rows="3" maxlength="2000" formControlName="diagnostico"></textarea>
          <mat-error>Informe o diagnóstico</mat-error>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Prescrição / receita</mat-label>
          <textarea matInput rows="3" maxlength="2000" formControlName="prescricao"></textarea>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Observações</mat-label>
          <textarea matInput rows="2" maxlength="2000" formControlName="observacoes"></textarea>
        </mat-form-field>
        @if (erro()) {
          <p class="erro">{{ erro() }}</p>
        }
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" [mat-dialog-close]="false">Cancelar</button>
        <button mat-flat-button type="submit" [disabled]="salvando()">
          {{ salvando() ? 'Salvando...' : 'Concluir atendimento' }}
        </button>
      </mat-dialog-actions>
    </form>
  `,
  styles: `
    .campos { display: flex; flex-direction: column; min-width: 420px; padding-top: 8px; }
    .contexto { color: #555; margin: 0 0 12px; }
    .erro { color: #b3261e; margin: 0; }
    @media (max-width: 560px) { .campos { min-width: 0; } }
  `,
})
export class AtendimentoDialogo {
  private agenda = inject(AgendaService);
  private ref = inject(MatDialogRef<AtendimentoDialogo, boolean>);
  consulta = inject<Registro>(MAT_DIALOG_DATA);

  erro = signal('');
  salvando = signal(false);

  form = new FormGroup({
    diagnostico: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(2000)] }),
    prescricao: new FormControl('', { nonNullable: true }),
    observacoes: new FormControl('', { nonNullable: true }),
  });

  salvar() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.erro.set('');
    this.salvando.set(true);
    const v = this.form.getRawValue();
    this.agenda
      .registrarAtendimento(this.consulta['id'], {
        diagnostico: v.diagnostico.trim(),
        prescricao: v.prescricao.trim() || null,
        observacoes: v.observacoes.trim() || null,
      })
      .subscribe({
        next: () => this.ref.close(true),
        error: (e: HttpErrorResponse) => {
          this.salvando.set(false);
          this.erro.set(e.error?.mensagem ?? 'Não foi possível registrar o atendimento.');
        },
      });
  }
}
