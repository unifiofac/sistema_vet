import { Component, computed, inject } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { AuthService } from '../../services/auth';
import { SenhaDialogo } from '../senha/senha-dialogo';

interface ItemMenu {
  rota: string;
  rotulo: string;
  icone: string;
  soVeterinario?: boolean;
}

const ITENS: ItemMenu[] = [
  { rota: 'recepcao', rotulo: 'Recepção', icone: 'event_available' },
  { rota: 'atendimento', rotulo: 'Atendimentos', icone: 'assignment', soVeterinario: true },
  { rota: 'dashboard', rotulo: 'Dashboard', icone: 'dashboard' },
  { rota: 'agendamentos', rotulo: 'Agendamentos', icone: 'event' },
  { rota: 'pacientes', rotulo: 'Pacientes', icone: 'pets' },
  { rota: 'clientes', rotulo: 'Clientes', icone: 'people' },
  { rota: 'veterinarios', rotulo: 'Veterinários', icone: 'medical_services' },
  { rota: 'bloqueios', rotulo: 'Folgas e férias', icone: 'beach_access' },
  { rota: 'recepcionistas', rotulo: 'Recepcionistas', icone: 'support_agent' },
  { rota: 'auditoria', rotulo: 'Auditoria', icone: 'fact_check', soVeterinario: true },
  { rota: 'ia', rotulo: 'Assistente IA', icone: 'smart_toy', soVeterinario: true },
];

@Component({
  selector: 'app-layout',
  standalone: false,
  templateUrl: './layout.html',
  styleUrl: './layout.css',
})
export class Layout {
  auth = inject(AuthService);
  private dialog = inject(MatDialog);

  itens = computed(() => {
    const veterinario = this.auth.usuario()?.tipo === 'veterinario';
    return ITENS.filter(i => (veterinario || !i.soVeterinario) && (!veterinario || i.rota !== 'recepcao'));
  });

  alterarSenha() {
    this.dialog.open(SenhaDialogo);
  }
}
