import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

/** Rechaza textos formados solo por espacios. */
export const sinEspacios: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const valor = control.value;
  return typeof valor === 'string' && valor.length > 0 && !valor.trim()
    ? { espacios: true }
    : null;
};

/**
 * Rechaza un nombre que ya existe en la lista.
 * `propio` devuelve el nombre original (al editar) para no marcarlo como duplicado.
 */
export function nombreUnico(existentes: () => string[], propio: () => string): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const valor = String(control.value ?? '').trim().toLowerCase();
    if (!valor) return null;

    const original = propio().trim().toLowerCase();

    const repetido = existentes().some(nombre => {
      const existente = nombre.trim().toLowerCase();
      return existente === valor && existente !== original;
    });

    return repetido ? { duplicado: true } : null;
  };
}