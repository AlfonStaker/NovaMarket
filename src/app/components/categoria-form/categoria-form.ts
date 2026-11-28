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
import { Categoria } from '../../services/categoria';
import { nombreUnico, sinEspacios } from '../../services/validadores';
import { ModalForm } from '../modal-form/modal-form';

type Campo = 'nombre' | 'descripcion';

@Component({
  selector: 'app-categoria-form',
  imports: [ReactiveFormsModule, ModalForm],
  templateUrl: './categoria-form.html',
  styleUrl: './categoria-form.scss'
})
export class CategoriaForm implements OnChanges {

  // Padre -> Hijo
  @Input() categoria: Categoria = { id: 0, nombre: '', descripcion: '' };
  @Input() modoEdicion = false;
  @Input() guardando = false;
  @Input() errorServidor = '';
  @Input() nombresExistentes: string[] = [];

  // Hijo -> Padre
  @Output() guardado = new EventEmitter<Categoria>();
  @Output() cancelado = new EventEmitter<void>();

  private fb = inject(FormBuilder);

  form = this.fb.nonNullable.group({
    nombre: ['', [
      Validators.required,
      sinEspacios,
      Validators.minLength(2),
      Validators.maxLength(60),
      nombreUnico(
        () => this.nombresExistentes,
        () => (this.modoEdicion ? this.categoria.nombre : '')
      )
    ]],
    descripcion: ['', [Validators.maxLength(255)]]
  });

  ngOnChanges(cambios: SimpleChanges): void {
    if (cambios['categoria'] || cambios['modoEdicion']) {
      this.form.reset({
        nombre: this.categoria.nombre,
        descripcion: this.categoria.descripcion ?? ''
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

    if (campo === 'nombre') {
      if (errores['required']) return 'El nombre de la categoría es obligatorio';
      if (errores['espacios']) return 'El nombre no puede contener solo espacios';
      if (errores['minlength']) return 'El nombre debe tener al menos 2 caracteres';
      if (errores['maxlength']) return 'El nombre no puede superar los 60 caracteres';
      if (errores['duplicado']) return 'Ya existe una categoría con ese nombre';
    } else {
      if (errores['maxlength']) return 'La descripción no puede superar los 255 caracteres';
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
      id: this.categoria.id,
      nombre: valores.nombre.trim(),
      descripcion: valores.descripcion.trim()
    });
  }
}