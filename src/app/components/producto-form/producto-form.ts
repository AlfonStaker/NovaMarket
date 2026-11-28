import {
  Component,
  EventEmitter,
  Input,
  OnChanges,
  Output,
  SimpleChanges,
  inject
} from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators
} from '@angular/forms';
import { Producto } from '../../services/producto';
import { ModalForm } from '../modal-form/modal-form';

type Campo = 'nombre' | 'precio' | 'stock';

@Component({
  selector: 'app-producto-form',
  imports: [ReactiveFormsModule, ModalForm],
  templateUrl: './producto-form.html',
  styleUrl: './producto-form.scss'
})
export class ProductoForm implements OnChanges {

  // Padre -> Hijo
  @Input() producto: Producto = { id: 0, nombre: '', precio: 0, stock: 0 };
  @Input() modoEdicion = false;
  @Input() guardando = false;
  @Input() errorServidor = '';
  @Input() nombresExistentes: string[] = [];

  // Hijo -> Padre
  @Output() guardado = new EventEmitter<Producto>();
  @Output() cancelado = new EventEmitter<void>();

  private fb = inject(FormBuilder);

  // ---------- Validadores personalizados ----------

  /** Rechaza textos formados solo por espacios. */
  private readonly sinEspacios = (control: AbstractControl): ValidationErrors | null => {
    const valor = control.value;
    return typeof valor === 'string' && valor.length > 0 && !valor.trim()
      ? { espacios: true }
      : null;
  };

  /** Rechaza un nombre que ya existe (ignorando el nombre original al editar). */
  private readonly sinDuplicados = (control: AbstractControl): ValidationErrors | null => {
    const valor = String(control.value ?? '').trim().toLowerCase();
    if (!valor) return null;

    const propio = this.modoEdicion ? this.producto.nombre.trim().toLowerCase() : '';

    const repetido = this.nombresExistentes.some(nombre => {
      const existente = nombre.trim().toLowerCase();
      return existente === valor && existente !== propio;
    });

    return repetido ? { duplicado: true } : null;
  };

  // ---------- Formulario reactivo ----------

  form = this.fb.nonNullable.group({
    nombre: ['', [
      Validators.required,
      this.sinEspacios,
      Validators.minLength(2),
      Validators.maxLength(100),
      this.sinDuplicados
    ]],
    precio: [0, [
      Validators.required,
      Validators.min(0.01),
      Validators.max(99999.99),
      Validators.pattern(/^\d+(\.\d{1,2})?$/)
    ]],
    stock: [0, [
      Validators.required,
      Validators.min(0),
      Validators.max(1000000),
      Validators.pattern(/^\d+$/)
    ]]
  });

  ngOnChanges(cambios: SimpleChanges): void {
    // Solo se reinicia el formulario cuando cambia el producto seleccionado,
    // no cuando cambian guardando o errorServidor (se perderían los datos escritos).
    if (cambios['producto'] || cambios['modoEdicion']) {
      this.form.reset({
        nombre: this.producto.nombre,
        precio: this.producto.precio,
        stock: this.producto.stock
      });
    }
  }

  // ---------- Ayudas para la plantilla ----------

  esInvalido(campo: Campo): boolean {
    const control = this.form.controls[campo];
    return control.invalid && (control.touched || control.dirty);
  }

  mensaje(campo: Campo): string {
    const errores = this.form.controls[campo].errors;
    if (!errores) return '';

    switch (campo) {
      case 'nombre':
        if (errores['required']) return 'El nombre del producto es obligatorio';
        if (errores['espacios']) return 'El nombre no puede contener solo espacios';
        if (errores['minlength']) return 'El nombre debe tener al menos 2 caracteres';
        if (errores['maxlength']) return 'El nombre no puede superar los 100 caracteres';
        if (errores['duplicado']) return 'Ya existe un producto con ese nombre';
        break;
      case 'precio':
        if (errores['required']) return 'El precio es obligatorio';
        if (errores['min']) return 'El precio debe ser mayor a 0';
        if (errores['max']) return 'El precio no puede superar S/ 99,999.99';
        if (errores['pattern']) return 'El precio admite máximo 2 decimales';
        break;
      case 'stock':
        if (errores['required']) return 'El stock es obligatorio';
        if (errores['min']) return 'El stock no puede ser negativo';
        if (errores['max']) return 'El stock no puede superar 1,000,000';
        if (errores['pattern']) return 'El stock debe ser un número entero';
        break;
    }
    return 'Valor no válido';
  }

  // ---------- Envío ----------

  onGuardar(): void {
    if (this.guardando) return;

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const valores = this.form.getRawValue();

    this.guardado.emit({
      id: this.producto.id,
      nombre: valores.nombre.trim(),
      precio: Number(valores.precio),
      stock: Number(valores.stock)
    });
  }
}