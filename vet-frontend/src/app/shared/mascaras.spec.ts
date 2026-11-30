import { cpfValido, mascararCpf, mascararTelefone, telefoneValido } from './mascaras';

describe('máscaras e validações', () => {
  it('formata CPF enquanto digita', () => {
    expect(mascararCpf('52998224725')).toBe('529.982.247-25');
    expect(mascararCpf('5299')).toBe('529.9');
  });

  it('formata telefone fixo e celular', () => {
    expect(mascararTelefone('11912345678')).toBe('(11) 91234-5678');
    expect(mascararTelefone('1132345678')).toBe('(11) 3234-5678');
  });

  it('valida CPF pelos dígitos verificadores', () => {
    expect(cpfValido('529.982.247-25')).toBe(true);
    expect(cpfValido('111.222.333-44')).toBe(false);
    expect(cpfValido('111.111.111-11')).toBe(false);
  });

  it('valida telefone com DDD', () => {
    expect(telefoneValido('(11) 91234-5678')).toBe(true);
    expect(telefoneValido('(11) 81234-5678')).toBe(false);
    expect(telefoneValido('12345')).toBe(false);
  });
});
