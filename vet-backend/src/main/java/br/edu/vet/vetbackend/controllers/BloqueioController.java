package br.edu.vet.vetbackend.controllers;

import br.edu.vet.vetbackend.dto.BloqueioRequest;
import br.edu.vet.vetbackend.dto.BloqueioResponse;
import br.edu.vet.vetbackend.servicos.BloqueioService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bloqueios")
public class BloqueioController {

    private final BloqueioService service;

    public BloqueioController(BloqueioService service) {
        this.service = service;
    }

    @GetMapping
    public List<BloqueioResponse> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public BloqueioResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    public ResponseEntity<BloqueioResponse> cadastrar(@Valid @RequestBody BloqueioRequest req) {
        BloqueioResponse criado = service.cadastrar(req);
        return ResponseEntity.created(URI.create("/api/bloqueios/" + criado.id())).body(criado);
    }

    @PutMapping("/{id}")
    public BloqueioResponse atualizar(@PathVariable Long id, @Valid @RequestBody BloqueioRequest req) {
        return service.atualizar(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
