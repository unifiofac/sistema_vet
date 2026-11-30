package br.edu.vet.vetbackend.dto;

import br.edu.vet.vetbackend.entidades.Auditoria;
import java.time.LocalDateTime;

public record AuditoriaResponse(Long id, LocalDateTime quando, String usuario, String metodo, String caminho, int status) {

    public static AuditoriaResponse de(Auditoria a) {
        return new AuditoriaResponse(a.getId(), a.getQuando(), a.getUsuario(), a.getMetodo(), a.getCaminho(), a.getStatus());
    }
}
