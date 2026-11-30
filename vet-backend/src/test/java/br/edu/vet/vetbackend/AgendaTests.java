package br.edu.vet.vetbackend;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.vet.vetbackend.dto.AgendamentoRequest;
import br.edu.vet.vetbackend.dto.AgendamentoResponse;
import br.edu.vet.vetbackend.dto.HorariosVeterinario;
import br.edu.vet.vetbackend.entidades.Cliente;
import br.edu.vet.vetbackend.entidades.Paciente;
import br.edu.vet.vetbackend.entidades.Veterinario;
import br.edu.vet.vetbackend.excecoes.RegraNegocioException;
import br.edu.vet.vetbackend.repositorios.ClienteRepository;
import br.edu.vet.vetbackend.repositorios.PacienteRepository;
import br.edu.vet.vetbackend.repositorios.VeterinarioRepository;
import br.edu.vet.vetbackend.servicos.AgendaRegras;
import br.edu.vet.vetbackend.servicos.AgendamentoService;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AgendaTests {

    @Autowired AgendamentoService service;
    @Autowired VeterinarioRepository veterinarios;
    @Autowired ClienteRepository clientes;
    @Autowired PacienteRepository pacientes;

    Veterinario medicoA;
    Veterinario medicoB;
    Paciente rex;
    Paciente mimi;

    @BeforeEach
    void preparar() {
        medicoA = veterinarios.save(medico("Dra. Ana", "ana.teste@vet.com", "CRMV-T1"));
        medicoB = veterinarios.save(medico("Dr. Bruno", "bruno.teste@vet.com", "CRMV-T2"));

        Cliente dono = new Cliente();
        dono.setNome("Dona Teste");
        dono.setEmail("dona.teste@vet.com");
        dono.setSenha("hash");
        dono = clientes.save(dono);

        rex = pacientes.save(paciente("Rex", dono));
        mimi = pacientes.save(paciente("Mimi", dono));
    }

    @Test
    void agendaEmHorarioLivre() {
        AgendamentoResponse r = service.cadastrar(pedido(rex, medicoA, proximaSegunda().atTime(10, 0)));
        assertTrue(r.id() != null);
    }

    @Test
    void medicoNaoAtendeDoisPacientesNoMesmoHorario() {
        LocalDateTime horario = proximaSegunda().atTime(10, 0);
        service.cadastrar(pedido(rex, medicoA, horario));
        assertThrows(RegraNegocioException.class, () -> service.cadastrar(pedido(mimi, medicoA, horario)));
    }

    @Test
    void pacienteNaoTemDoisAtendimentosNoMesmoHorario() {
        LocalDateTime horario = proximaSegunda().atTime(10, 0);
        service.cadastrar(pedido(rex, medicoA, horario));
        assertThrows(RegraNegocioException.class, () -> service.cadastrar(pedido(rex, medicoB, horario)));
    }

    @Test
    void mesmoHorarioComMedicoEPacienteDiferentesEPermitido() {
        LocalDateTime horario = proximaSegunda().atTime(10, 0);
        service.cadastrar(pedido(rex, medicoA, horario));
        service.cadastrar(pedido(mimi, medicoB, horario));
    }

    @Test
    void rejeitaHorarioForaDaGradeEDomingo() {
        LocalDate segunda = proximaSegunda();
        assertThrows(RegraNegocioException.class, () -> service.cadastrar(pedido(rex, medicoA, segunda.atTime(10, 15))));
        assertThrows(RegraNegocioException.class, () -> service.cadastrar(pedido(rex, medicoA, segunda.atTime(7, 30))));
        assertThrows(RegraNegocioException.class, () -> service.cadastrar(pedido(rex, medicoA, segunda.atTime(18, 0))));
        LocalDate domingo = segunda.plusDays(6);
        assertThrows(RegraNegocioException.class, () -> service.cadastrar(pedido(rex, medicoA, domingo.atTime(10, 0))));
    }

    @Test
    void rejeitaHorarioQueJaPassou() {
        LocalDate ontem = AgendaRegras.agora().toLocalDate().minusDays(1);
        while (!AgendaRegras.diaDeAtendimento(ontem.getDayOfWeek())) ontem = ontem.minusDays(1);
        LocalDate dia = ontem;
        assertThrows(RegraNegocioException.class, () -> service.cadastrar(pedido(rex, medicoA, dia.atTime(10, 0))));
    }

    @Test
    void cancelarLiberaOHorario() {
        LocalDateTime horario = proximaSegunda().atTime(10, 0);
        AgendamentoResponse primeiro = service.cadastrar(pedido(rex, medicoA, horario));
        service.atualizar(primeiro.id(), new AgendamentoRequest(horario, "Consulta", "CANCELADO", rex.getId(), medicoA.getId()));
        service.cadastrar(pedido(mimi, medicoA, horario));
    }

    @Test
    void disponibilidadeNaoListaHorarioOcupado() {
        LocalDate segunda = proximaSegunda();
        service.cadastrar(pedido(rex, medicoA, segunda.atTime(10, 0)));

        List<HorariosVeterinario> lista = service.disponibilidade(segunda, null);
        HorariosVeterinario a = lista.stream().filter(h -> h.veterinarioId().equals(medicoA.getId())).findFirst().orElseThrow();
        HorariosVeterinario b = lista.stream().filter(h -> h.veterinarioId().equals(medicoB.getId())).findFirst().orElseThrow();

        assertFalse(a.horariosLivres().contains("10:00"));
        assertTrue(a.horariosLivres().contains("10:30"));
        assertTrue(b.horariosLivres().contains("10:00"));
    }

    @Test
    void domingoNaoTemHorariosLivres() {
        LocalDate domingo = proximaSegunda().plusDays(6);
        service.disponibilidade(domingo, null).forEach(h -> assertTrue(h.horariosLivres().isEmpty()));
    }

    private LocalDate proximaSegunda() {
        LocalDate d = AgendaRegras.agora().toLocalDate().plusDays(1);
        while (d.getDayOfWeek() != DayOfWeek.MONDAY) d = d.plusDays(1);
        return d;
    }

    private AgendamentoRequest pedido(Paciente p, Veterinario v, LocalDateTime horario) {
        return new AgendamentoRequest(horario, "Consulta de rotina", "AGENDADO", p.getId(), v.getId());
    }

    private Veterinario medico(String nome, String email, String crmv) {
        Veterinario v = new Veterinario();
        v.setNome(nome);
        v.setEmail(email);
        v.setCrmv(crmv);
        v.setSenha("hash");
        return v;
    }

    private Paciente paciente(String nome, Cliente dono) {
        Paciente p = new Paciente();
        p.setNome(nome);
        p.setEspecie("Cachorro");
        p.setIdade(3);
        p.setPeso(10.0);
        p.setDono(dono);
        return p;
    }
}
