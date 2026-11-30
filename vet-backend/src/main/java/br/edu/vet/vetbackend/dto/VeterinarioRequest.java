package br.edu.vet.vetbackend.dto;

import br.edu.vet.vetbackend.validacao.Telefone;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VeterinarioRequest(
        @NotBlank(message = "Nome é obrigatório") @Size(max = 100) String nome,
        @NotBlank(message = "E-mail é obrigatório") @Email(message = "E-mail inválido") @Size(max = 100) String email,
        @Size(max = 20) @Telefone String telefone,
        @NotBlank(message = "CRMV é obrigatório") @Size(max = 20) String crmv,
        @Size(max = 60) String especialidade,
        @Size(min = 6, max = 72, message = "A senha deve ter entre 6 e 72 caracteres") String senha,
        @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Início do expediente deve estar no formato HH:mm") String inicioExpediente,
        @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Fim do expediente deve estar no formato HH:mm") String fimExpediente) {
}
