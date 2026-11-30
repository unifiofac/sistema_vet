import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormControl, Validators } from '@angular/forms';
import { MatSnackBar } from '@angular/material/snack-bar';
import { startWith } from 'rxjs';
import { AgendaService, HorariosMedico } from '../../services/agenda';
import { CrudService, Registro } from '../../services/crud';

const hojeLocal = () => new Date().toLocaleDateString('sv-SE');

const semAcento = (t: string) =>
  t.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();

@Component({
  selector: 'app-recepcao',
  standalone: false,
  templateUrl: './recepcao.html',
  styleUrl: './recepcao.css',
})
export class Recepcao {
  private crud = inject(CrudService);
  private agenda = inject(AgendaService);
  private aviso = inject(MatSnackBar);
  private destroyRef = inject(DestroyRef);

  hoje = hojeLocal();

  busca = new FormControl('', { nonNullable: true });
  data = new FormControl(this.hoje, { nonNullable: true });
  motivo = new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(200)] });

  clientes = signal<Registro[]>([]);
  carregandoClientes = signal(true);
  erroClientes = signal('');

  cliente = signal<Registro | null>(null);
  pets = signal<Registro[]>([]);
  pet = signal<Registro | null>(null);
  consultasDoPet = signal<Registro[]>([]);

  medicos = signal<HorariosMedico[]>([]);
  carregandoHorarios = signal(false);
  escolha = signal<{ medico: HorariosMedico; hora: string } | null>(null);
  agendaDoDia = signal<Registro[]>([]);
  salvando = signal(false);
  erro = signal('');

  private textoBusca = toSignal(this.busca.valueChanges.pipe(startWith('')), { initialValue: '' });
  private dataEscolhida = toSignal(this.data.valueChanges.pipe(startWith(this.hoje)), { initialValue: this.hoje });

  resultados = computed(() => {
    const termo = semAcento(this.textoBusca().trim());
    const digitos = termo.replace(/\D/g, '');
    const todos = this.clientes();
    if (!termo) return todos.slice(0, 30);
    return todos
      .filter(c =>
        semAcento(String(c['nome'] ?? '')).includes(termo) ||
        semAcento(String(c['email'] ?? '')).includes(termo) ||
        (digitos.length >= 3 && String(c['cpf'] ?? '').replace(/\D/g, '').includes(digitos)) ||
        (digitos.length >= 3 && String(c['telefone'] ?? '').replace(/\D/g, '').includes(digitos)),
      )
      .slice(0, 30);
  });

  dataPassada = computed(() => this.dataEscolhida() < this.hoje);

  constructor() {
    this.crud.listar('/api/clientes').subscribe({
      next: lista => {
        this.clientes.set(lista);
        this.carregandoClientes.set(false);
      },
      error: () => {
        this.carregandoClientes.set(false);
        this.erroClientes.set('Não foi possível carregar os clientes.');
      },
    });

    this.data.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        this.escolha.set(null);
        this.carregarAgendaDoDia();
      });

    this.carregarAgendaDoDia();
  }

  escolherCliente(c: Registro) {
    this.cliente.set(c);
    this.pet.set(null);
    this.consultasDoPet.set([]);
    this.escolha.set(null);
    this.medicos.set([]);
    this.erro.set('');
    this.crud.listar(`/api/pacientes?donoId=${c['id']}`).subscribe({
      next: lista => this.pets.set(lista),
      error: () => this.aviso.open('Não foi possível carregar os pacientes.', 'OK', { duration: 5000 }),
    });
  }

  escolherPet(p: Registro) {
    this.pet.set(p);
    this.escolha.set(null);
    this.erro.set('');
    this.motivo.reset('');
    this.carregarHorarios();
    this.carregarConsultasDoPet();
  }

  escolherHorario(medico: HorariosMedico, hora: string) {
    this.escolha.set({ medico, hora });
    this.erro.set('');
  }

  selecionado(medico: HorariosMedico, hora: string): boolean {
    const e = this.escolha();
    return !!e && e.medico.veterinarioId === medico.veterinarioId && e.hora === hora;
  }

  confirmar() {
    const pet = this.pet();
    const escolha = this.escolha();
    if (!pet || !escolha) return;
    if (this.motivo.invalid) {
      this.motivo.markAsTouched();
      return;
    }
    this.erro.set('');
    this.salvando.set(true);
    this.agenda
      .agendar({
        dataHora: `${this.data.value}T${escolha.hora}`,
        motivo: this.motivo.value.trim(),
        status: 'AGENDADO',
        pacienteId: pet['id'],
        veterinarioId: escolha.medico.veterinarioId,
      })
      .subscribe({
        next: () => {
          this.salvando.set(false);
          this.aviso.open(`Consulta de ${pet['nome']} marcada com ${escolha.medico.nome} às ${escolha.hora}.`, 'OK', { duration: 5000 });
          this.escolha.set(null);
          this.motivo.reset('');
          this.carregarHorarios();
          this.carregarConsultasDoPet();
          this.carregarAgendaDoDia();
        },
        error: (e: HttpErrorResponse) => {
          this.salvando.set(false);
          this.erro.set(this.textoErro(e));
          this.carregarHorarios();
        },
      });
  }

  cancelar(consulta: Registro) {
    this.agenda.cancelar(consulta).subscribe({
      next: () => {
        this.aviso.open('Consulta cancelada.', 'OK', { duration: 3000 });
        this.carregarHorarios();
        this.carregarConsultasDoPet();
        this.carregarAgendaDoDia();
      },
      error: (e: HttpErrorResponse) =>
        this.aviso.open(e.error?.mensagem ?? 'Não foi possível cancelar.', 'OK', { duration: 5000 }),
    });
  }

  rotuloStatus(status: string): string {
    return status === 'CONCLUIDO' ? 'Concluído' : status === 'CANCELADO' ? 'Cancelado' : 'Agendado';
  }

  private textoErro(e: HttpErrorResponse): string {
    if (e.error?.mensagem) return e.error.mensagem;
    if (e.error?.campos) return Object.values(e.error.campos).join(' ');
    return 'Não foi possível marcar a consulta.';
  }

  private carregarHorarios() {
    if (!this.pet()) return;
    this.carregandoHorarios.set(true);
    this.agenda.disponibilidade(this.data.value).subscribe({
      next: lista => {
        this.medicos.set(lista);
        this.carregandoHorarios.set(false);
      },
      error: () => {
        this.carregandoHorarios.set(false);
        this.aviso.open('Não foi possível carregar os horários.', 'OK', { duration: 5000 });
      },
    });
  }

  private carregarConsultasDoPet() {
    const pet = this.pet();
    if (!pet) return;
    this.agenda.doPaciente(pet['id']).subscribe(lista => this.consultasDoPet.set(lista));
  }

  private carregarAgendaDoDia() {
    this.agenda.doDia(this.data.value).subscribe(lista => this.agendaDoDia.set(lista));
    if (this.pet()) this.carregarHorarios();
  }
}
