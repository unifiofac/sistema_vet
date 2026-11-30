import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormControl } from '@angular/forms';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { startWith } from 'rxjs';
import { AgendaService } from '../../services/agenda';
import { Registro } from '../../services/crud';
import { AtendimentoDialogo } from './atendimento-dialogo';

const semAcento = (t: string) => t.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();

@Component({
  selector: 'app-atendimento',
  standalone: false,
  templateUrl: './atendimento.html',
  styleUrl: './atendimento.css',
})
export class Atendimento {
  private agenda = inject(AgendaService);
  private dialog = inject(MatDialog);
  private aviso = inject(MatSnackBar);

  aba = signal<'AGENDADO' | 'CONCLUIDO'>('AGENDADO');
  consultas = signal<Registro[]>([]);
  carregando = signal(true);
  erro = signal('');

  busca = new FormControl('', { nonNullable: true });
  private texto = toSignal(this.busca.valueChanges.pipe(startWith('')), { initialValue: '' });

  lista = computed(() => {
    const termo = semAcento(this.texto().trim());
    const aba = this.aba();
    const filtradas = this.consultas().filter(c => c['status'] === aba).filter(
      c => !termo || semAcento(`${c['nomePaciente']} ${c['nomeVeterinario']} ${c['motivo']}`).includes(termo),
    );
    return aba === 'AGENDADO' ? filtradas : [...filtradas].reverse();
  });

  pendentes = computed(() => this.consultas().filter(c => c['status'] === 'AGENDADO').length);

  constructor() {
    this.recarregar();
  }

  recarregar() {
    this.carregando.set(true);
    this.erro.set('');
    this.agenda.todos().subscribe({
      next: lista => {
        this.consultas.set(lista);
        this.carregando.set(false);
      },
      error: () => {
        this.carregando.set(false);
        this.erro.set('Não foi possível carregar as consultas.');
      },
    });
  }

  atender(consulta: Registro) {
    this.dialog
      .open(AtendimentoDialogo, { data: consulta, maxHeight: '90vh' })
      .afterClosed()
      .subscribe(salvou => {
        if (salvou) {
          this.aviso.open('Atendimento registrado.', 'OK', { duration: 3000 });
          this.recarregar();
        }
      });
  }
}
