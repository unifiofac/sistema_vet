package br.edu.vet.vetbackend.servicos;

import br.edu.vet.vetbackend.dto.AgendamentoRequest;
import br.edu.vet.vetbackend.dto.AgendamentoResponse;
import br.edu.vet.vetbackend.dto.AtendimentoRequest;
import br.edu.vet.vetbackend.dto.HorariosVeterinario;
import br.edu.vet.vetbackend.entidades.Agendamento;
import br.edu.vet.vetbackend.entidades.Bloqueio;
import br.edu.vet.vetbackend.entidades.Paciente;
import br.edu.vet.vetbackend.entidades.Veterinario;
import br.edu.vet.vetbackend.excecoes.RecursoNaoEncontradoException;
import br.edu.vet.vetbackend.excecoes.RegraNegocioException;
import br.edu.vet.vetbackend.repositorios.AgendamentoRepository;
import br.edu.vet.vetbackend.repositorios.BloqueioRepository;
import br.edu.vet.vetbackend.repositorios.PacienteRepository;
import br.edu.vet.vetbackend.repositorios.VeterinarioRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AgendamentoService {

    private static final String CANCELADO = "CANCELADO";
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final AgendamentoRepository repository;
    private final PacienteRepository pacientes;
    private final VeterinarioRepository veterinarios;
    private final BloqueioRepository bloqueios;

    public AgendamentoService(AgendamentoRepository repository, PacienteRepository pacientes,
                              VeterinarioRepository veterinarios, BloqueioRepository bloqueios) {
        this.repository = repository;
        this.pacientes = pacientes;
        this.veterinarios = veterinarios;
        this.bloqueios = bloqueios;
    }

    @Transactional(readOnly = true)
    public List<AgendamentoResponse> listar(Long pacienteId, Long veterinarioId, LocalDate data) {
        return repository.findAllByOrderByDataHoraAsc().stream()
                .filter(a -> pacienteId == null || a.getPaciente().getId().equals(pacienteId))
                .filter(a -> veterinarioId == null || a.getVeterinario().getId().equals(veterinarioId))
                .filter(a -> data == null || a.getDataHora().toLocalDate().equals(data))
                .map(AgendamentoResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public AgendamentoResponse buscar(Long id) {
        return AgendamentoResponse.de(buscarEntidade(id));
    }

    @Transactional(readOnly = true)
    public List<HorariosVeterinario> disponibilidade(LocalDate data, Long veterinarioId) {
        LocalDateTime agora = AgendaRegras.agora();

        Map<Long, Set<LocalTime>> ocupados = new HashMap<>();
        for (Agendamento a : repository.findByDataHoraGreaterThanEqualAndDataHoraLessThanAndStatusNot(
                data.atStartOfDay(), data.plusDays(1).atStartOfDay(), CANCELADO)) {
            ocupados.computeIfAbsent(a.getVeterinario().getId(), k -> new HashSet<>())
                    .add(a.getDataHora().toLocalTime());
        }

        List<Veterinario> medicos = new ArrayList<>();
        if (veterinarioId == null) {
            medicos.addAll(veterinarios.findAll(Sort.by("nome")));
        } else {
            veterinarios.findById(veterinarioId).ifPresent(medicos::add);
        }

        boolean atende = AgendaRegras.diaDeAtendimento(data.getDayOfWeek());

        Set<Long> emFolga = new HashSet<>();
        for (Bloqueio b : bloqueios.findByDataInicioLessThanEqualAndDataFimGreaterThanEqual(data, data)) {
            emFolga.add(b.getVeterinario().getId());
        }

        return medicos.stream().map(m -> {
            Set<LocalTime> ocupadosDoMedico = ocupados.getOrDefault(m.getId(), Set.of());
            boolean trabalha = atende && !emFolga.contains(m.getId());
            List<String> livres = !trabalha ? List.<String>of() : AgendaRegras.horariosDoDia(m).stream()
                    .filter(h -> !data.atTime(h).isBefore(agora))
                    .filter(h -> !ocupadosDoMedico.contains(h))
                    .map(h -> h.format(HORA))
                    .toList();
            return new HorariosVeterinario(m.getId(), m.getNome(), m.getEspecialidade(), livres);
        }).toList();
    }

    @Transactional
    public AgendamentoResponse cadastrar(AgendamentoRequest req) {
        Agendamento a = new Agendamento();
        aplicar(req, a, true);
        return AgendamentoResponse.de(repository.save(a));
    }

    @Transactional
    public AgendamentoResponse atualizar(Long id, AgendamentoRequest req) {
        Agendamento a = buscarEntidade(id);
        boolean mudouHorario = !a.getDataHora().equals(req.dataHora());
        aplicar(req, a, mudouHorario);
        return AgendamentoResponse.de(a);
    }

    @Transactional
    public AgendamentoResponse concluir(Long id, AtendimentoRequest req) {
        Agendamento a = buscarEntidade(id);
        if (!"AGENDADO".equals(a.getStatus())) {
            throw new RegraNegocioException("Só é possível registrar o atendimento de uma consulta agendada.");
        }
        a.setDiagnostico(req.diagnostico().trim());
        a.setPrescricao(textoOuNulo(req.prescricao()));
        a.setObservacoes(textoOuNulo(req.observacoes()));
        a.setStatus("CONCLUIDO");
        return AgendamentoResponse.de(a);
    }

    @Transactional(readOnly = true)
    public List<AgendamentoResponse> listarDoCliente(Long clienteId) {
        return repository.findByPacienteDonoIdOrderByDataHoraDesc(clienteId).stream()
                .map(AgendamentoResponse::de)
                .toList();
    }

    @Transactional
    public AgendamentoResponse cancelarDoCliente(Long clienteId, Long id) {
        Agendamento a = repository.findById(id)
                .filter(x -> x.getPaciente().getDono().getId().equals(clienteId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento " + id + " não encontrado."));
        if (!"AGENDADO".equals(a.getStatus())) {
            throw new RegraNegocioException("Só é possível cancelar consultas que estão agendadas.");
        }
        if (!a.getDataHora().isAfter(AgendaRegras.agora())) {
            throw new RegraNegocioException("Essa consulta já passou e não pode ser cancelada.");
        }
        a.setStatus(CANCELADO);
        return AgendamentoResponse.de(a);
    }

    @Transactional
    public void excluir(Long id) {
        repository.delete(buscarEntidade(id));
    }

    private String textoOuNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private Agendamento buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento " + id + " não encontrado."));
    }

    private void aplicar(AgendamentoRequest req, Agendamento a, boolean validarHorario) {
        String status = req.status() == null || req.status().isBlank() ? "AGENDADO" : req.status();

        Veterinario medico = veterinarios.buscarComTrava(req.veterinarioId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Veterinário " + req.veterinarioId() + " não encontrado."));
        Paciente paciente = pacientes.buscarComTrava(req.pacienteId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente " + req.pacienteId() + " não encontrado."));

        if (!CANCELADO.equals(status)) {
            LocalDateTime dataHora = req.dataHora();
            if (!AgendaRegras.horarioValido(dataHora, medico)) {
                throw new RegraNegocioException(String.format(
                        "Horário inválido para %s. Atendimento de segunda a sábado, das %s às %s, em horários de 30 em 30 minutos.",
                        medico.getNome(), AgendaRegras.inicioDe(medico), AgendaRegras.fimDe(medico)));
            }
            if (bloqueios.existsByVeterinarioIdAndDataInicioLessThanEqualAndDataFimGreaterThanEqual(
                    medico.getId(), dataHora.toLocalDate(), dataHora.toLocalDate())) {
                throw new RegraNegocioException("Esse veterinário não atende nessa data (folga ou férias).");
            }
            if ("AGENDADO".equals(status) && validarHorario && dataHora.isBefore(AgendaRegras.agora())) {
                throw new RegraNegocioException("Não é possível agendar em um horário que já passou.");
            }
            Long idAtual = a.getId();
            boolean medicoOcupado = idAtual == null
                    ? repository.existsByVeterinarioIdAndDataHoraAndStatusNot(medico.getId(), dataHora, CANCELADO)
                    : repository.existsByVeterinarioIdAndDataHoraAndStatusNotAndIdNot(medico.getId(), dataHora, CANCELADO, idAtual);
            if (medicoOcupado) {
                throw new RegraNegocioException("Esse veterinário já tem um atendimento marcado neste horário.");
            }
            boolean pacienteOcupado = idAtual == null
                    ? repository.existsByPacienteIdAndDataHoraAndStatusNot(paciente.getId(), dataHora, CANCELADO)
                    : repository.existsByPacienteIdAndDataHoraAndStatusNotAndIdNot(paciente.getId(), dataHora, CANCELADO, idAtual);
            if (pacienteOcupado) {
                throw new RegraNegocioException("Esse paciente já tem um atendimento marcado neste horário.");
            }
        }

        a.setDataHora(req.dataHora());
        a.setMotivo(req.motivo().trim());
        a.setStatus(status);
        a.setPaciente(paciente);
        a.setVeterinario(medico);
    }
}
