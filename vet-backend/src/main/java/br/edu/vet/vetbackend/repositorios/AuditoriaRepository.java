package br.edu.vet.vetbackend.repositorios;

import br.edu.vet.vetbackend.entidades.Auditoria;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {

    List<Auditoria> findTop200ByOrderByIdDesc();
}
