import { formatDate } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormControl } from '@angular/forms';
import { PageEvent } from '@angular/material/paginator';
import { startWith } from 'rxjs';
import { ActivatedRoute } from '@angular/router';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { AuthService } from '../../services/auth';
import { CrudService, Registro } from '../../services/crud';
import { Coluna, ENTIDADES, Entidade } from '../../shared/entidades';
import { ConfirmarDialogo } from './confirmar-dialogo';
import { CrudDialogo } from './crud-dialogo';

const semAcento = (t: string) => t.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();

const ROTULOS_STATUS: Record<string, string> = {
  AGENDADO: 'Agendado',
  CONCLUIDO: 'Concluído',
  CANCELADO: 'Cancelado',
};

@Component({
  selector: 'app-crud-pagina',
  standalone: false,
  templateUrl: './crud-pagina.html',
  styleUrl: './crud-pagina.css',
})
export class CrudPagina {
  private crud = inject(CrudService);
  private dialog = inject(MatDialog);
  private aviso = inject(MatSnackBar);
  private auth = inject(AuthService);
  private rota = inject(ActivatedRoute);

  private dados = toSignal(this.rota.data, { initialValue: this.rota.snapshot.data });
  entidade = computed<Entidade>(() => ENTIDADES[this.dados()['entidade']]);

  registros = signal<Registro[]>([]);
  carregando = signal(true);
  erro = signal('');

  colunas = computed(() => {
    const chaves = this.entidade().colunas.map(c => c.chave);
    return this.podeEscrever() || this.podeExcluir() ? [...chaves, 'acoes'] : chaves;
  });
  ehVeterinario = computed(() => this.auth.usuario()?.tipo === 'veterinario');
  podeEscrever = computed(
    () => !this.entidade().somenteLeitura && (!this.entidade().somenteVeterinarioEscreve || this.ehVeterinario()),
  );
  podeExcluir = computed(() => !this.entidade().somenteLeitura && this.ehVeterinario());

  filtro = new FormControl('', { nonNullable: true });
  private texto = toSignal(this.filtro.valueChanges.pipe(startWith('')), { initialValue: '' });
  pagina = signal(0);
  tamanho = signal(10);

  filtrados = computed(() => {
    const termo = semAcento(this.texto().trim());
    const todos = this.registros();
    if (!termo) return todos;
    const colunas = this.entidade().colunas;
    return todos.filter(r => colunas.some(c => semAcento(this.valor(r, c)).includes(termo)));
  });

  paginaAtual = computed(() => {
    const ultima = Math.max(0, Math.ceil(this.filtrados().length / this.tamanho()) - 1);
    return Math.min(this.pagina(), ultima);
  });

  visiveis = computed(() => {
    const inicio = this.paginaAtual() * this.tamanho();
    return this.filtrados().slice(inicio, inicio + this.tamanho());
  });

  constructor() {
    this.filtro.valueChanges.pipe(takeUntilDestroyed()).subscribe(() => this.pagina.set(0));
    this.recarregar();
  }

  mudarPagina(e: PageEvent) {
    this.pagina.set(e.pageIndex);
    this.tamanho.set(e.pageSize);
  }

  recarregar() {
    this.carregando.set(true);
    this.erro.set('');
    this.crud.listar(this.entidade().endpoint).subscribe({
      next: lista => {
        this.registros.set(lista);
        this.carregando.set(false);
      },
      error: () => {
        this.carregando.set(false);
        this.erro.set('Não foi possível carregar a lista.');
      },
    });
  }

  valor(registro: Registro, coluna: Coluna): string {
    const v = registro[coluna.chave];
    if (v === null || v === undefined || v === '') return '—';
    switch (coluna.formato) {
      case 'dataHora': return formatDate(v, 'dd/MM/yyyy HH:mm', 'en-US');
      case 'data': return formatDate(v, 'dd/MM/yyyy', 'en-US');
      case 'status': return ROTULOS_STATUS[v] ?? v;
      case 'kg': return `${v} kg`;
      case 'anos': return `${v} ${v === 1 ? 'ano' : 'anos'}`;
      default: return String(v);
    }
  }

  abrir(registro?: Registro) {
    this.dialog
      .open(CrudDialogo, { data: { entidade: this.entidade(), registro }, maxHeight: '90vh' })
      .afterClosed()
      .subscribe(salvou => {
        if (salvou) {
          this.aviso.open('Salvo com sucesso.', 'OK', { duration: 3000 });
          this.recarregar();
        }
      });
  }

  excluir(registro: Registro) {
    const nome = registro['nome'] ?? registro['nomePaciente'] ?? `#${registro['id']}`;
    this.dialog
      .open(ConfirmarDialogo, { data: { mensagem: `Excluir ${this.entidade().singular} "${nome}"?` } })
      .afterClosed()
      .subscribe(ok => {
        if (!ok) return;
        this.crud.excluir(this.entidade().endpoint, registro['id']).subscribe({
          next: () => {
            this.aviso.open('Excluído.', 'OK', { duration: 3000 });
            this.recarregar();
          },
          error: (e: HttpErrorResponse) =>
            this.aviso.open(e.error?.mensagem ?? 'Não foi possível excluir.', 'OK', { duration: 6000 }),
        });
      });
  }
}
