package br.edu.vet.vetbackend.controllers;

import br.edu.vet.vetbackend.dto.AgendamentoRequest;
import br.edu.vet.vetbackend.dto.AgendamentoResponse;
import br.edu.vet.vetbackend.dto.AtendimentoRequest;
import br.edu.vet.vetbackend.dto.HorariosVeterinario;
import br.edu.vet.vetbackend.servicos.AgendamentoService;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agendamentos")
public class AgendamentoController {

    private final AgendamentoService service;

    public AgendamentoController(AgendamentoService service) {
        this.service = service;
    }

    @GetMapping
    public List<AgendamentoResponse> listar(@RequestParam(required = false) Long pacienteId,
                                            @RequestParam(required = false) Long veterinarioId,
                                            @RequestParam(required = false)
                                            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return service.listar(pacienteId, veterinarioId, data);
    }

    @GetMapping("/disponibilidade")
    public List<HorariosVeterinario> disponibilidade(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @RequestParam(required = false) Long veterinarioId) {
        return service.disponibilidade(data, veterinarioId);
    }

    @GetMapping("/meus")
    public List<AgendamentoResponse> meus(Authentication auth) {
        return service.listarDoCliente(Long.valueOf(auth.getName()));
    }

    @PostMapping("/meus/{id}/cancelar")
    public AgendamentoResponse cancelarMeu(Authentication auth, @PathVariable Long id) {
        return service.cancelarDoCliente(Long.valueOf(auth.getName()), id);
    }

    @PutMapping("/{id}/atendimento")
    public AgendamentoResponse concluir(@PathVariable Long id, @Valid @RequestBody AtendimentoRequest req) {
        return service.concluir(id, req);
    }

    @GetMapping("/{id}")
    public AgendamentoResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    public ResponseEntity<AgendamentoResponse> cadastrar(@Valid @RequestBody AgendamentoRequest req) {
        AgendamentoResponse criado = service.cadastrar(req);
        return ResponseEntity.created(URI.create("/api/agendamentos/" + criado.id())).body(criado);
    }

    @PutMapping("/{id}")
    public AgendamentoResponse atualizar(@PathVariable Long id, @Valid @RequestBody AgendamentoRequest req) {
        return service.atualizar(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
