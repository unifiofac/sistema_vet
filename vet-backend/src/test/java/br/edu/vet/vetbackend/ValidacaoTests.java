package br.edu.vet.vetbackend;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.edu.vet.vetbackend.validacao.CpfValidador;
import br.edu.vet.vetbackend.validacao.TelefoneValidador;
import org.junit.jupiter.api.Test;

class ValidacaoTests {

    @Test
    void aceitaCpfValidoComOuSemMascara() {
        assertTrue(CpfValidador.cpfValido("529.982.247-25"));
        assertTrue(CpfValidador.cpfValido("52998224725"));
    }

    @Test
    void rejeitaCpfInvalido() {
        assertFalse(CpfValidador.cpfValido("111.222.333-44"));
        assertFalse(CpfValidador.cpfValido("111.111.111-11"));
        assertFalse(CpfValidador.cpfValido("529.982.247-24"));
        assertFalse(CpfValidador.cpfValido("123"));
    }

    @Test
    void aceitaTelefoneFixoECelular() {
        assertTrue(TelefoneValidador.telefoneValido("(11) 91234-5678"));
        assertTrue(TelefoneValidador.telefoneValido("(11) 3234-5678"));
        assertTrue(TelefoneValidador.telefoneValido("11912345678"));
    }

    @Test
    void rejeitaTelefoneInvalido() {
        assertFalse(TelefoneValidador.telefoneValido("12345"));
        assertFalse(TelefoneValidador.telefoneValido("(11) 81234-5678"));
        assertFalse(TelefoneValidador.telefoneValido("(01) 91234-5678"));
    }
}
