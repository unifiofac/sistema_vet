package br.edu.vet.vetbackend.dto;

import java.util.List;

public record HorariosVeterinario(Long veterinarioId, String nome, String especialidade, List<String> horariosLivres) {
}
