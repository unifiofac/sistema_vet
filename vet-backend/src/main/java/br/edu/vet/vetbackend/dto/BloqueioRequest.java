package br.edu.vet.vetbackend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record BloqueioRequest(
        @NotNull(message = "Veterinário é obrigatório") Long veterinarioId,
        @NotNull(message = "Data inicial é obrigatória") LocalDate dataInicio,
        @NotNull(message = "Data final é obrigatória") LocalDate dataFim,
        @Size(max = 100) String motivo) {
}
