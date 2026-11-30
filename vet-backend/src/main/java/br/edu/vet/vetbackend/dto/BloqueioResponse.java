package br.edu.vet.vetbackend.dto;

import br.edu.vet.vetbackend.entidades.Bloqueio;
import java.time.LocalDate;

public record BloqueioResponse(Long id, Long veterinarioId, String nomeVeterinario,
                               LocalDate dataInicio, LocalDate dataFim, String motivo) {

    public static BloqueioResponse de(Bloqueio b) {
        return new BloqueioResponse(b.getId(), b.getVeterinario().getId(), b.getVeterinario().getNome(),
                b.getDataInicio(), b.getDataFim(), b.getMotivo());
    }
}
