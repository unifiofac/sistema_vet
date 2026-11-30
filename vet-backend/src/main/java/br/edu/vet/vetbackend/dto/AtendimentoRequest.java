package br.edu.vet.vetbackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AtendimentoRequest(
        @NotBlank(message = "Diagnóstico é obrigatório") @Size(max = 2000) String diagnostico,
        @Size(max = 2000) String prescricao,
        @Size(max = 2000) String observacoes) {
}
