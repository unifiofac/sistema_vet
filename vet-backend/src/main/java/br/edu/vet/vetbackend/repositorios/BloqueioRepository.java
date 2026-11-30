package br.edu.vet.vetbackend.repositorios;

import br.edu.vet.vetbackend.entidades.Bloqueio;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BloqueioRepository extends JpaRepository<Bloqueio, Long> {

    @EntityGraph(attributePaths = {"veterinario"})
    List<Bloqueio> findAllByOrderByDataInicioDesc();

    @EntityGraph(attributePaths = {"veterinario"})
    List<Bloqueio> findByDataInicioLessThanEqualAndDataFimGreaterThanEqual(LocalDate dia, LocalDate mesmoDia);

    boolean existsByVeterinarioIdAndDataInicioLessThanEqualAndDataFimGreaterThanEqual(
            Long veterinarioId, LocalDate dia, LocalDate mesmoDia);

    boolean existsByVeterinarioId(Long veterinarioId);

    void deleteByVeterinarioId(Long veterinarioId);
}
