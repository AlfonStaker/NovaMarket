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
  ValidatorFn,
  Validators
} from '@angular/forms';
import { Producto } from '../../services/producto';
import { SolicitudMovimiento } from '../../services/inventario';
import { sinEspacios } from '../../services/validadores';
import { ModalForm } from '../modal-form/modal-form';

type Campo = 'productoId' | 'tipo' | 'cantidad' | 'motivo';

@Component({
  selector: 'app-movimiento-form',
  imports: [ReactiveFormsModule, ModalForm],
  templateUrl: './movimiento-form.html',
  styleUrl: './movimiento-form.scss'
})
export class MovimientoForm implements OnChanges {

  // Padre -> Hijo
  @Input() datos: SolicitudMovimiento = { productoId: 0, tipo: 'ENTRADA', cantidad: 1, motivo: '' };
  @Input() modoEdicion = false;
  @Input() idEdicion = 0;
  @Input() productos: Producto[] = [];
  @Input() guardando = false;
  @Input() errorServidor = '';

  // Hijo -> Padre
  @Output() guardado = new EventEmitter<SolicitudMovimiento>();
  @Output() cancelado = new EventEmitter<void>();

  private fb = inject(FormBuilder);

  /** Stock del producto una vez revertido el efecto del movimiento original (al editar). */
  private stockBase(productoId: number): number | null {
    const producto = this.productos.find(p => p.id === productoId);
    if (!producto) return null;

    if (!this.modoEdicion || this.datos.productoId !== productoId) {
      return producto.stock;
    }

    return this.datos.tipo === 'ENTRADA'
      ? producto.stock - this.datos.cantidad
      : producto.stock + this.datos.cantidad;
  }

  /** Una SALIDA no puede dejar el stock en negativo. */
  private readonly validarStock: ValidatorFn = (grupo: AbstractControl): ValidationErrors | null => {
    if (grupo.get('tipo')?.value !== 'SALIDA') return null;

    const productoId = Number(grupo.get('productoId')?.value);
    const cantidad = Number(grupo.get('cantidad')?.value);
    const base = this.stockBase(productoId);

    if (base === null || !Number.isFinite(cantidad)) return null;

    return cantidad > base ? { stockInsuficiente: { disponible: Math.max(base, 0) } } : null;
  };

  form = this.fb.nonNullable.group(
    {
      productoId: [0, [Validators.min(1)]],
      tipo: ['ENTRADA', [Validators.required]],
      cantidad: [1, [
        Validators.required,
        Validators.min(1),
        Validators.max(100000),
        Validators.pattern(/^\d+$/)
      ]],
      motivo: ['', [
        Validators.required,
        sinEspacios,
        Validators.minLength(3),
        Validators.maxLength(255)
      ]]
    },
    { validators: [this.validarStock] }
  );

  ngOnChanges(cambios: SimpleChanges): void {
    if (cambios['datos'] || cambios['modoEdicion']) {
      this.form.reset({
        productoId: this.datos.productoId,
        tipo: this.datos.tipo,
        cantidad: this.datos.cantidad,
        motivo: this.datos.motivo
      });
    }
  }

  esInvalido(campo: Campo): boolean {
    const control = this.form.controls[campo];
    return control.invalid && (control.touched || control.dirty);
  }

  get errorStock(): string {
    const error = this.form.errors?.['stockInsuficiente'];
    const control = this.form.controls.cantidad;

    if (!error || !(control.touched || control.dirty)) return '';

    return `Stock insuficiente para la salida: solo hay ${error.disponible} unidad(es) disponible(s)`;
  }

  mensaje(campo: Campo): string {
    const errores = this.form.controls[campo].errors;
    if (!errores) return '';

    switch (campo) {
      case 'productoId':
        if (errores['min']) return 'Selecciona un producto';
        break;
      case 'tipo':
        if (errores['required']) return 'Selecciona el tipo de movimiento';
        break;
      case 'cantidad':
        if (errores['required']) return 'La cantidad es obligatoria';
        if (errores['min']) return 'La cantidad debe ser mayor a 0';
        if (errores['max']) return 'La cantidad no puede superar 100,000';
        if (errores['pattern']) return 'La cantidad debe ser un número entero';
        break;
      case 'motivo':
        if (errores['required']) return 'Indica el motivo del movimiento';
        if (errores['espacios']) return 'El motivo no puede contener solo espacios';
        if (errores['minlength']) return 'El motivo debe tener al menos 3 caracteres';
        if (errores['maxlength']) return 'El motivo no puede superar los 255 caracteres';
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
      productoId: Number(valores.productoId),
      tipo: valores.tipo,
      cantidad: Number(valores.cantidad),
      motivo: valores.motivo.trim()
    });
  }
}