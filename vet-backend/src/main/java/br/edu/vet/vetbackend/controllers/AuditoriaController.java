package br.edu.vet.vetbackend.controllers;

import br.edu.vet.vetbackend.dto.AuditoriaResponse;
import br.edu.vet.vetbackend.repositorios.AuditoriaRepository;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auditoria")
public class AuditoriaController {

    private final AuditoriaRepository repository;

    public AuditoriaController(AuditoriaRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<AuditoriaResponse> listar() {
        return repository.findTop200ByOrderByIdDesc().stream().map(AuditoriaResponse::de).toList();
    }
}
