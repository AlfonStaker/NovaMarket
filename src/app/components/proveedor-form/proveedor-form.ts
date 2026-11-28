import {
  Component,
  EventEmitter,
  Input,
  OnChanges,
  Output,
  SimpleChanges,
  inject
} from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Proveedor } from '../../services/proveedor';
import { nombreUnico, sinEspacios } from '../../services/validadores';
import { ModalForm } from '../modal-form/modal-form';

type Campo = 'nombre' | 'contacto' | 'telefono' | 'email';

@Component({
  selector: 'app-proveedor-form',
  imports: [ReactiveFormsModule, ModalForm],
  templateUrl: './proveedor-form.html',
  styleUrl: './proveedor-form.scss'
})
export class ProveedorForm implements OnChanges {

  // Padre -> Hijo
  @Input() proveedor: Proveedor = { id: 0, nombre: '', contacto: '', telefono: '', email: '' };
  @Input() modoEdicion = false;
  @Input() guardando = false;
  @Input() errorServidor = '';
  @Input() nombresExistentes: string[] = [];

  // Hijo -> Padre
  @Output() guardado = new EventEmitter<Proveedor>();
  @Output() cancelado = new EventEmitter<void>();

  private fb = inject(FormBuilder);

  form = this.fb.nonNullable.group({
    nombre: ['', [
      Validators.required,
      sinEspacios,
      Validators.minLength(2),
      Validators.maxLength(100),
      nombreUnico(
        () => this.nombresExistentes,
        () => (this.modoEdicion ? this.proveedor.nombre : '')
      )
    ]],
    contacto: ['', [Validators.maxLength(100)]],
    telefono: ['', [Validators.pattern(/^\+?[0-9\s-]{6,15}$/)]],
    email: ['', [Validators.email, Validators.maxLength(100)]]
  });

  ngOnChanges(cambios: SimpleChanges): void {
    if (cambios['proveedor'] || cambios['modoEdicion']) {
      this.form.reset({
        nombre: this.proveedor.nombre,
        contacto: this.proveedor.contacto ?? '',
        telefono: this.proveedor.telefono ?? '',
        email: this.proveedor.email ?? ''
      });
    }
  }

  esInvalido(campo: Campo): boolean {
    const control = this.form.controls[campo];
    return control.invalid && (control.touched || control.dirty);
  }

  mensaje(campo: Campo): string {
    const errores = this.form.controls[campo].errors;
    if (!errores) return '';

    switch (campo) {
      case 'nombre':
        if (errores['required']) return 'El nombre del proveedor es obligatorio';
        if (errores['espacios']) return 'El nombre no puede contener solo espacios';
        if (errores['minlength']) return 'El nombre debe tener al menos 2 caracteres';
        if (errores['maxlength']) return 'El nombre no puede superar los 100 caracteres';
        if (errores['duplicado']) return 'Ya existe un proveedor con ese nombre';
        break;
      case 'contacto':
        if (errores['maxlength']) return 'El contacto no puede superar los 100 caracteres';
        break;
      case 'telefono':
        if (errores['pattern']) return 'Ingresa un teléfono válido (solo números, de 6 a 15 dígitos)';
        break;
      case 'email':
        if (errores['email']) return 'Ingresa un correo válido, por ejemplo contacto@proveedor.com';
        if (errores['maxlength']) return 'El correo no puede superar los 100 caracteres';
        break;
    }
    return 'Valor no válido';
  }

  onGuardar(): void {
    if (this.guardando) return;

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const valores = this.form.getRawValue();

    this.guardado.emit({
      id: this.proveedor.id,
      nombre: valores.nombre.trim(),
      contacto: valores.contacto.trim(),
      telefono: valores.telefono.trim(),
      email: valores.email.trim()
    });
  }
}