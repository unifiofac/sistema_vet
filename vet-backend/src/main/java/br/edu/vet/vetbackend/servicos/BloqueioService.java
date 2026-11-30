package br.edu.vet.vetbackend.servicos;

import br.edu.vet.vetbackend.dto.BloqueioRequest;
import br.edu.vet.vetbackend.dto.BloqueioResponse;
import br.edu.vet.vetbackend.entidades.Bloqueio;
import br.edu.vet.vetbackend.entidades.Veterinario;
import br.edu.vet.vetbackend.excecoes.RecursoNaoEncontradoException;
import br.edu.vet.vetbackend.excecoes.RegraNegocioException;
import br.edu.vet.vetbackend.repositorios.AgendamentoRepository;
import br.edu.vet.vetbackend.repositorios.BloqueioRepository;
import br.edu.vet.vetbackend.repositorios.VeterinarioRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BloqueioService {

    private final BloqueioRepository repository;
    private final VeterinarioRepository veterinarios;
    private final AgendamentoRepository agendamentos;

    public BloqueioService(BloqueioRepository repository, VeterinarioRepository veterinarios,
                           AgendamentoRepository agendamentos) {
        this.repository = repository;
        this.veterinarios = veterinarios;
        this.agendamentos = agendamentos;
    }

    @Transactional(readOnly = true)
    public List<BloqueioResponse> listar() {
        return repository.findAllByOrderByDataInicioDesc().stream().map(BloqueioResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public BloqueioResponse buscar(Long id) {
        return BloqueioResponse.de(buscarEntidade(id));
    }

    @Transactional
    public BloqueioResponse cadastrar(BloqueioRequest req) {
        Bloqueio b = new Bloqueio();
        aplicar(req, b);
        return BloqueioResponse.de(repository.save(b));
    }

    @Transactional
    public BloqueioResponse atualizar(Long id, BloqueioRequest req) {
        Bloqueio b = buscarEntidade(id);
        aplicar(req, b);
        return BloqueioResponse.de(b);
    }

    @Transactional
    public void excluir(Long id) {
        repository.delete(buscarEntidade(id));
    }

    private Bloqueio buscarEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Bloqueio " + id + " não encontrado."));
    }

    private void aplicar(BloqueioRequest req, Bloqueio b) {
        if (req.dataFim().isBefore(req.dataInicio())) {
            throw new RegraNegocioException("A data final não pode ser antes da data inicial.");
        }
        Veterinario medico = veterinarios.findById(req.veterinarioId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Veterinário " + req.veterinarioId() + " não encontrado."));
        boolean temConsulta = agendamentos.existsByVeterinarioIdAndStatusAndDataHoraGreaterThanEqualAndDataHoraLessThan(
                medico.getId(), "AGENDADO", req.dataInicio().atStartOfDay(), req.dataFim().plusDays(1).atStartOfDay());
        if (temConsulta) {
            throw new RegraNegocioException(
                    "Esse veterinário tem consultas agendadas nesse período. Cancele ou remarque antes de bloquear.");
        }
        b.setVeterinario(medico);
        b.setDataInicio(req.dataInicio());
        b.setDataFim(req.dataFim());
        b.setMotivo(req.motivo() == null || req.motivo().isBlank() ? null : req.motivo().trim());
    }
}
