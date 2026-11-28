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
import { SolicitudVenta } from '../../services/venta';
import { sinEspacios } from '../../services/validadores';
import { ModalForm } from '../modal-form/modal-form';

type Campo = 'productoId' | 'cantidad' | 'cliente';

@Component({
  selector: 'app-venta-form',
  imports: [ReactiveFormsModule, ModalForm],
  templateUrl: './venta-form.html',
  styleUrl: './venta-form.scss'
})
export class VentaForm implements OnChanges {

  // Padre -> Hijo
  @Input() datos: SolicitudVenta = { productoId: 0, cantidad: 1, cliente: '' };
  @Input() modoEdicion = false;
  @Input() idEdicion = 0;
  @Input() productos: Producto[] = [];
  @Input() guardando = false;
  @Input() errorServidor = '';

  // Hijo -> Padre
  @Output() guardado = new EventEmitter<SolicitudVenta>();
  @Output() cancelado = new EventEmitter<void>();

  private fb = inject(FormBuilder);

  /** Stock que realmente se puede vender (al editar, se cuenta lo que la venta ya había descontado). */
  private disponible(productoId: number): number | null {
    const producto = this.productos.find(p => p.id === productoId);
    if (!producto) return null;

    const yaDescontado =
      this.modoEdicion && this.datos.productoId === productoId ? this.datos.cantidad : 0;

    return producto.stock + yaDescontado;
  }

  /** Validador del formulario completo: la cantidad no puede superar el stock disponible. */
  private readonly validarStock: ValidatorFn = (grupo: AbstractControl): ValidationErrors | null => {
    const productoId = Number(grupo.get('productoId')?.value);
    const cantidad = Number(grupo.get('cantidad')?.value);
    const disponible = this.disponible(productoId);

    if (disponible === null || !Number.isFinite(cantidad)) return null;

    return cantidad > disponible ? { stockInsuficiente: { disponible } } : null;
  };

  form = this.fb.nonNullable.group(
    {
      productoId: [0, [Validators.min(1)]],
      cantidad: [1, [
        Validators.required,
        Validators.min(1),
        Validators.max(100000),
        Validators.pattern(/^\d+$/)
      ]],
      cliente: ['', [
        Validators.required,
        sinEspacios,
        Validators.minLength(2),
        Validators.maxLength(100)
      ]]
    },
    { validators: [this.validarStock] }
  );

  ngOnChanges(cambios: SimpleChanges): void {
    if (cambios['datos'] || cambios['modoEdicion']) {
      this.form.reset({
        productoId: this.datos.productoId,
        cantidad: this.datos.cantidad,
        cliente: this.datos.cliente
      });
    }
  }

  esInvalido(campo: Campo): boolean {
    const control = this.form.controls[campo];
    return control.invalid && (control.touched || control.dirty);
  }

  /** Error de stock (se muestra debajo de la cantidad). */
  get errorStock(): string {
    const error = this.form.errors?.['stockInsuficiente'];
    const control = this.form.controls.cantidad;

    if (!error || !(control.touched || control.dirty)) return '';

    return `Stock insuficiente: solo hay ${error.disponible} unidad(es) disponible(s)`;
  }

  mensaje(campo: Campo): string {
    const errores = this.form.controls[campo].errors;
    if (!errores) return '';

    switch (campo) {
      case 'productoId':
        if (errores['min']) return 'Selecciona un producto';
        break;
      case 'cantidad':
        if (errores['required']) return 'La cantidad es obligatoria';
        if (errores['min']) return 'La cantidad debe ser mayor a 0';
        if (errores['max']) return 'La cantidad no puede superar 100,000';
        if (errores['pattern']) return 'La cantidad debe ser un número entero';
        break;
      case 'cliente':
        if (errores['required']) return 'Indica el nombre del cliente';
        if (errores['espacios']) return 'El nombre no puede contener solo espacios';
        if (errores['minlength']) return 'El nombre debe tener al menos 2 caracteres';
        if (errores['maxlength']) return 'El nombre no puede superar los 100 caracteres';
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
      cantidad: Number(valores.cantidad),
      cliente: valores.cliente.trim()
    });
  }
}