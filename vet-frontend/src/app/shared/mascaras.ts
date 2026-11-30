import { AbstractControl, ValidationErrors } from '@angular/forms';

const digitos = (t: string) => t.replace(/\D/g, '');

export function mascararCpf(texto: string): string {
  const d = digitos(texto).slice(0, 11);
  if (d.length <= 3) return d;
  if (d.length <= 6) return `${d.slice(0, 3)}.${d.slice(3)}`;
  if (d.length <= 9) return `${d.slice(0, 3)}.${d.slice(3, 6)}.${d.slice(6)}`;
  return `${d.slice(0, 3)}.${d.slice(3, 6)}.${d.slice(6, 9)}-${d.slice(9)}`;
}

export function mascararTelefone(texto: string): string {
  const d = digitos(texto).slice(0, 11);
  if (d.length === 0) return '';
  if (d.length <= 2) return `(${d}`;
  if (d.length <= 6) return `(${d.slice(0, 2)}) ${d.slice(2)}`;
  if (d.length <= 10) return `(${d.slice(0, 2)}) ${d.slice(2, 6)}-${d.slice(6)}`;
  return `(${d.slice(0, 2)}) ${d.slice(2, 7)}-${d.slice(7)}`;
}

export function cpfValido(texto: string): boolean {
  const d = digitos(texto);
  if (d.length !== 11 || /^(\d)\1{10}$/.test(d)) return false;
  const digito = (n: number) => {
    let soma = 0;
    for (let i = 0; i < n; i++) soma += Number(d[i]) * (n + 1 - i);
    const resto = (soma * 10) % 11;
    return resto === 10 ? 0 : resto;
  };
  return digito(9) === Number(d[9]) && digito(10) === Number(d[10]);
}

export function telefoneValido(texto: string): boolean {
  const d = digitos(texto);
  if (d.length !== 10 && d.length !== 11) return false;
  if (d[0] === '0') return false;
  return d.length === 10 || d[2] === '9';
}

export function validarCpf(c: AbstractControl): ValidationErrors | null {
  const v = String(c.value ?? '');
  return !v || cpfValido(v) ? null : { cpf: true };
}

export function validarTelefone(c: AbstractControl): ValidationErrors | null {
  const v = String(c.value ?? '');
  return !v || telefoneValido(v) ? null : { telefone: true };
}
