package br.edu.vet.vetbackend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.vet.vetbackend.dto.AgendamentoRequest;
import br.edu.vet.vetbackend.dto.AgendamentoResponse;
import br.edu.vet.vetbackend.dto.AlterarSenhaRequest;
import br.edu.vet.vetbackend.dto.AtendimentoRequest;
import br.edu.vet.vetbackend.dto.BloqueioRequest;
import br.edu.vet.vetbackend.dto.HorariosVeterinario;
import br.edu.vet.vetbackend.entidades.Cliente;
import br.edu.vet.vetbackend.entidades.Paciente;
import br.edu.vet.vetbackend.entidades.Veterinario;
import br.edu.vet.vetbackend.excecoes.RecursoNaoEncontradoException;
import br.edu.vet.vetbackend.excecoes.RegraNegocioException;
import br.edu.vet.vetbackend.repositorios.ClienteRepository;
import br.edu.vet.vetbackend.repositorios.PacienteRepository;
import br.edu.vet.vetbackend.repositorios.VeterinarioRepository;
import br.edu.vet.vetbackend.servicos.AgendaRegras;
import br.edu.vet.vetbackend.servicos.AgendamentoService;
import br.edu.vet.vetbackend.servicos.AuthService;
import br.edu.vet.vetbackend.servicos.BloqueioService;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RegrasDeNegocioTests {

    @Autowired AgendamentoService agenda;
    @Autowired BloqueioService bloqueios;
    @Autowired AuthService auth;
    @Autowired PasswordEncoder encoder;
    @Autowired VeterinarioRepository veterinarios;
    @Autowired ClienteRepository clientes;
    @Autowired PacienteRepository pacientes;

    Veterinario medico;
    Cliente dono;
    Cliente outroDono;
    Paciente rex;

    @BeforeEach
    void preparar() {
        medico = new Veterinario();
        medico.setNome("Dra. Regras");
        medico.setEmail("regras.teste@vet.com");
        medico.setCrmv("CRMV-R1");
        medico.setSenha(encoder.encode("senha-antiga"));
        medico = veterinarios.save(medico);

        dono = novoCliente("Dono Regras", "dono.regras@vet.com");
        outroDono = novoCliente("Outro Dono", "outro.regras@vet.com");

        Paciente p = new Paciente();
        p.setNome("Rex");
        p.setEspecie("Cachorro");
        p.setIdade(3);
        p.setPeso(10.0);
        p.setDono(dono);
        rex = pacientes.save(p);
    }

    @Test
    void concluirConsultaGuardaDiagnosticoEPrescricao() {
        AgendamentoResponse a = agenda.cadastrar(pedido(proximaSegunda().atTime(10, 0)));
        AgendamentoResponse concluida = agenda.concluir(a.id(), new AtendimentoRequest("Otite leve", "Gotas por 7 dias", "  "));
        assertEquals("CONCLUIDO", concluida.status());
        assertEquals("Otite leve", concluida.diagnostico());
        assertEquals("Gotas por 7 dias", concluida.prescricao());
        assertNull(concluida.observacoes());
    }

    @Test
    void naoConcluiConsultaCancelada() {
        AgendamentoResponse a = agenda.cadastrar(pedido(proximaSegunda().atTime(10, 0)));
        agenda.cancelarDoCliente(dono.getId(), a.id());
        assertThrows(RegraNegocioException.class,
                () -> agenda.concluir(a.id(), new AtendimentoRequest("Qualquer", null, null)));
    }

    @Test
    void clienteVeECancelaSomenteAsProprias() {
        AgendamentoResponse a = agenda.cadastrar(pedido(proximaSegunda().atTime(10, 0)));
        assertEquals(1, agenda.listarDoCliente(dono.getId()).size());
        assertTrue(agenda.listarDoCliente(outroDono.getId()).isEmpty());

        assertThrows(RecursoNaoEncontradoException.class, () -> agenda.cancelarDoCliente(outroDono.getId(), a.id()));
        assertEquals("CANCELADO", agenda.cancelarDoCliente(dono.getId(), a.id()).status());
        assertThrows(RegraNegocioException.class, () -> agenda.cancelarDoCliente(dono.getId(), a.id()));
    }

    @Test
    void folgaImpedeAgendarEZeraOsHorarios() {
        LocalDate segunda = proximaSegunda();
        bloqueios.cadastrar(new BloqueioRequest(medico.getId(), segunda, segunda.plusDays(2), "Férias"));

        assertThrows(RegraNegocioException.class, () -> agenda.cadastrar(pedido(segunda.atTime(10, 0))));
        HorariosVeterinario h = agenda.disponibilidade(segunda, medico.getId()).get(0);
        assertTrue(h.horariosLivres().isEmpty());
        HorariosVeterinario depois = agenda.disponibilidade(segunda.plusDays(3), medico.getId()).get(0);
        assertFalse(depois.horariosLivres().isEmpty());
    }

    @Test
    void naoBloqueiaPeriodoComConsultaAgendada() {
        LocalDate segunda = proximaSegunda();
        agenda.cadastrar(pedido(segunda.atTime(10, 0)));
        assertThrows(RegraNegocioException.class,
                () -> bloqueios.cadastrar(new BloqueioRequest(medico.getId(), segunda, segunda, "Folga")));
    }

    @Test
    void bloqueioComDataFinalAntesDaInicialERejeitado() {
        LocalDate segunda = proximaSegunda();
        assertThrows(RegraNegocioException.class,
                () -> bloqueios.cadastrar(new BloqueioRequest(medico.getId(), segunda, segunda.minusDays(1), null)));
    }

    @Test
    void expedienteDoMedicoLimitaOsHorarios() {
        medico.setInicioExpediente(LocalTime.of(13, 0));
        medico.setFimExpediente(LocalTime.of(17, 0));
        veterinarios.save(medico);

        LocalDate segunda = proximaSegunda();
        assertThrows(RegraNegocioException.class, () -> agenda.cadastrar(pedido(segunda.atTime(9, 0))));
        agenda.cadastrar(pedido(segunda.atTime(13, 0)));

        List<String> livres = agenda.disponibilidade(segunda, medico.getId()).get(0).horariosLivres();
        assertFalse(livres.contains("09:00"));
        assertFalse(livres.contains("13:00"));
        assertTrue(livres.contains("13:30"));
        assertFalse(livres.contains("17:00"));
    }

    @Test
    void trocaDeSenhaExigeASenhaAtual() {
        assertThrows(RegraNegocioException.class,
                () -> auth.alterarSenha(medico.getId(), "VETERINARIO", new AlterarSenhaRequest("errada", "nova-senha-1")));
        assertThrows(RegraNegocioException.class,
                () -> auth.alterarSenha(medico.getId(), "VETERINARIO", new AlterarSenhaRequest("senha-antiga", "senha-antiga")));

        auth.alterarSenha(medico.getId(), "VETERINARIO", new AlterarSenhaRequest("senha-antiga", "nova-senha-1"));
        assertTrue(encoder.matches("nova-senha-1", veterinarios.findById(medico.getId()).orElseThrow().getSenha()));
    }

    private Cliente novoCliente(String nome, String email) {
        Cliente c = new Cliente();
        c.setNome(nome);
        c.setEmail(email);
        c.setSenha(encoder.encode("hash"));
        return clientes.save(c);
    }

    private LocalDate proximaSegunda() {
        LocalDate d = AgendaRegras.agora().toLocalDate().plusDays(1);
        while (d.getDayOfWeek() != DayOfWeek.MONDAY) d = d.plusDays(1);
        return d;
    }

    private AgendamentoRequest pedido(LocalDateTime horario) {
        return new AgendamentoRequest(horario, "Consulta", "AGENDADO", rex.getId(), medico.getId());
    }
}
