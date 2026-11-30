import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Registro } from './crud';

export interface HorariosMedico {
  veterinarioId: number;
  nome: string;
  especialidade: string | null;
  horariosLivres: string[];
}

export interface NovoAgendamento {
  dataHora: string;
  motivo: string;
  status: 'AGENDADO';
  pacienteId: number;
  veterinarioId: number;
}

export interface AtendimentoDados {
  diagnostico: string;
  prescricao: string | null;
  observacoes: string | null;
}

@Injectable({ providedIn: 'root' })
export class AgendaService {
  private http = inject(HttpClient);
  private base = `${environment.apiUrl}/api/agendamentos`;

  disponibilidade(data: string): Observable<HorariosMedico[]> {
    return this.http.get<HorariosMedico[]>(`${this.base}/disponibilidade`, { params: { data } });
  }

  doDia(data: string): Observable<Registro[]> {
    return this.http.get<Registro[]>(this.base, { params: { data } });
  }

  doPaciente(pacienteId: number): Observable<Registro[]> {
    return this.http.get<Registro[]>(this.base, { params: { pacienteId } });
  }

  todos(): Observable<Registro[]> {
    return this.http.get<Registro[]>(this.base);
  }

  minhas(): Observable<Registro[]> {
    return this.http.get<Registro[]>(`${this.base}/meus`);
  }

  cancelarMinha(id: number): Observable<Registro> {
    return this.http.post<Registro>(`${this.base}/meus/${id}/cancelar`, {});
  }

  registrarAtendimento(id: number, dados: AtendimentoDados): Observable<Registro> {
    return this.http.put<Registro>(`${this.base}/${id}/atendimento`, dados);
  }

  agendar(dados: NovoAgendamento): Observable<Registro> {
    return this.http.post<Registro>(this.base, dados);
  }

  cancelar(agendamento: Registro): Observable<Registro> {
    return this.http.put<Registro>(`${this.base}/${agendamento['id']}`, {
      dataHora: agendamento['dataHora'],
      motivo: agendamento['motivo'],
      status: 'CANCELADO',
      pacienteId: agendamento['pacienteId'],
      veterinarioId: agendamento['veterinarioId'],
    });
  }
}
