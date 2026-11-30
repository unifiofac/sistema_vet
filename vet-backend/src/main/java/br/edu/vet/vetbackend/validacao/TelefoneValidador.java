package br.edu.vet.vetbackend.validacao;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class TelefoneValidador implements ConstraintValidator<Telefone, String> {

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext contexto) {
        if (valor == null || valor.isBlank()) return true;
        return telefoneValido(valor);
    }

    public static boolean telefoneValido(String valor) {
        String d = valor.replaceAll("\\D", "");
        if (d.length() != 10 && d.length() != 11) return false;
        if (d.charAt(0) == '0') return false;
        return d.length() == 10 || d.charAt(2) == '9';
    }
}
