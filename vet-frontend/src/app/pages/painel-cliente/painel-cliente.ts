import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { catchError, of } from 'rxjs';
import { AgendaService } from '../../services/agenda';
import { AuthService } from '../../services/auth';
import { Registro } from '../../services/crud';
import { PacienteService } from '../../services/paciente';
import { SenhaDialogo } from '../senha/senha-dialogo';

@Component({
  selector: 'app-painel-cliente',
  standalone: false,
  templateUrl: './painel-cliente.html',
  styleUrl: './painel-cliente.css',
})
export class PainelCliente {
  private pacienteService = inject(PacienteService);
  private agenda = inject(AgendaService);
  private dialog = inject(MatDialog);
  private aviso = inject(MatSnackBar);
  auth = inject(AuthService);

  pacientes = toSignal(
    this.pacienteService.listarMeus().pipe(catchError(() => of([]))),
    { initialValue: [] },
  );

  consultas = signal<Registro[]>([]);
  erroConsultas = signal('');

  constructor() {
    this.carregarConsultas();
  }

  icone(especie: string): string {
    return especie === 'Cachorro' ? '🐕' : '🐱';
  }

  rotuloStatus(status: string): string {
    return status === 'CONCLUIDO' ? 'Concluído' : status === 'CANCELADO' ? 'Cancelado' : 'Agendado';
  }

  podeCancelar(consulta: Registro): boolean {
    return consulta['status'] === 'AGENDADO' && new Date(consulta['dataHora']).getTime() > Date.now();
  }

  cancelar(consulta: Registro) {
    this.agenda.cancelarMinha(consulta['id']).subscribe({
      next: () => {
        this.aviso.open('Consulta cancelada.', 'OK', { duration: 3000 });
        this.carregarConsultas();
      },
      error: (e: HttpErrorResponse) =>
        this.aviso.open(e.error?.mensagem ?? 'Não foi possível cancelar.', 'OK', { duration: 5000 }),
    });
  }

  alterarSenha() {
    this.dialog.open(SenhaDialogo);
  }

  private carregarConsultas() {
    this.agenda.minhas().subscribe({
      next: lista => this.consultas.set(lista),
      error: () => this.erroConsultas.set('Não foi possível carregar suas consultas.'),
    });
  }
}
