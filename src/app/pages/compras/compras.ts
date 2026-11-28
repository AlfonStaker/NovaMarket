import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import { Sidebar } from '../../components/sidebar/sidebar';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../services/auth';
import { CompraService, Compra, EstadoCompra, SolicitudCompra } from '../../services/compra';
import { PagoService, Pago, MetodoPago, SolicitudPago } from '../../services/pago';
import { ProveedorService, Proveedor } from '../../services/proveedor';
import { ProductoService, Producto } from '../../services/producto';

type Pestana = 'compras' | 'pagos';

interface FormCompra {
  id: number;
  proveedorId: number;
  productoId: number;
  cantidad: number | null;
  costoUnitario: number | null;
  comprobante: string;
  observacion: string;
  fecha: string;
}

interface FormPago {
  id: number;
  compraId: number;
  monto: number | null;
  metodo: MetodoPago;
  referencia: string;
  fecha: string;
}

@Component({
  selector: 'app-compras',
  imports: [Sidebar, FormsModule],
  templateUrl: './compras.html',
  styleUrl: './compras.scss'
})
export class Compras implements OnInit {

  readonly metodos: { valor: MetodoPago; etiqueta: string }[] = [
    { valor: 'YAPE', etiqueta: 'Yape' },
    { valor: 'PLIN', etiqueta: 'Plin' },
    { valor: 'TARJETA', etiqueta: 'Tarjeta' },
  ];

  pestana: Pestana = 'compras';

  compras: Compra[] = [];
  pagos: Pago[] = [];
  proveedores: Proveedor[] = [];
  productos: Producto[] = [];

  filtroCompras = '';
  estadoFiltro: '' | EstadoCompra = '';
  filtroPagos = '';

  // Modal de compra
  mostrarModalCompra = false;
  modoEdicionCompra = false;
  formCompra: FormCompra = this.compraVacia();

  // Modal de pago
  mostrarModalPago = false;
  modoEdicionPago = false;
  montoOriginal = 0;
  formPago: FormPago = this.pagoVacio();

  guardando = false;

  constructor(
    private router: Router,
    public auth: AuthService,
    private compraService: CompraService,
    private pagoService: PagoService,
    private proveedorService: ProveedorService,
    private productoService: ProductoService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.cargarTodo();
  }

  // ===================== CARGA =====================

  cargarTodo(): void {
    this.compraService.listarCompras().subscribe({
      next: (data) => {
        this.compras = data;
        this.cdr.detectChanges();
      },
      error: (error: HttpErrorResponse) =>
        this.mostrarError(error, 'No se pudo cargar la lista de compras')
    });

    this.pagoService.listarPagos().subscribe({
      next: (data) => {
        this.pagos = data;
        this.cdr.detectChanges();
      },
      error: (error: HttpErrorResponse) =>
        this.mostrarError(error, 'No se pudo cargar la lista de pagos')
    });

    this.proveedorService.listarProveedores().subscribe({
      next: (data) => {
        this.proveedores = data;
        this.cdr.detectChanges();
      },
      error: (error) => console.error('Error al obtener proveedores:', error)
    });

    this.productoService.listarProductos().subscribe({
      next: (data) => {
        this.productos = data;
        this.cdr.detectChanges();
      },
      error: (error) => console.error('Error al obtener productos:', error)
    });
  }

  // ===================== RESUMEN =====================

  totalComprado(): number {
    return this.redondear(this.compras.reduce((s, c) => s + c.total, 0));
  }

  totalPagado(): number {
    return this.redondear(this.compras.reduce((s, c) => s + c.pagado, 0));
  }

  totalPorPagar(): number {
    return this.redondear(this.compras.reduce((s, c) => s + c.saldo, 0));
  }

  // ===================== FILTROS =====================

  comprasFiltradas(): Compra[] {
    const texto = this.filtroCompras.trim().toLowerCase();

    return this.compras.filter(c =>
      (!this.estadoFiltro || c.estado === this.estadoFiltro) &&
      (!texto ||
        c.proveedorNombre.toLowerCase().includes(texto) ||
        c.productoNombre.toLowerCase().includes(texto) ||
        (c.comprobante ?? '').toLowerCase().includes(texto))
    );
  }

  pagosFiltrados(): Pago[] {
    const texto = this.filtroPagos.trim().toLowerCase();
    if (!texto) return this.pagos;

    return this.pagos.filter(p =>
      p.proveedorNombre.toLowerCase().includes(texto) ||
      p.productoNombre.toLowerCase().includes(texto) ||
      (p.comprobante ?? '').toLowerCase().includes(texto) ||
      (p.referencia ?? '').toLowerCase().includes(texto) ||
      this.etiquetaMetodo(p.metodo).toLowerCase().includes(texto)
    );
  }

  etiquetaMetodo(metodo: string): string {
    return this.metodos.find(m => m.valor === metodo)?.etiqueta ?? metodo;
  }

  etiquetaEstado(estado: EstadoCompra): string {
    switch (estado) {
      case 'PAGADA': return 'Pagada';
      default: return 'Pendiente';
    }
  }

  // ===================== COMPRAS =====================

  abrirModalNuevaCompra(): void {
    this.modoEdicionCompra = false;
    this.formCompra = this.compraVacia();
    this.formCompra.comprobante = this.generarComprobante();
    this.mostrarModalCompra = true;
  }

  /** Al elegir un producto, el costo unitario se llena con el precio registrado en Productos. */
  alElegirProductoCompra(productoId: number): void {
    this.formCompra.productoId = productoId;

    const producto = this.productos.find(p => p.id === productoId);
    this.formCompra.costoUnitario = producto && producto.precio > 0
      ? this.redondear(producto.precio)
      : null;
  }

  abrirModalEditarCompra(compra: Compra): void {
    this.modoEdicionCompra = true;
    this.formCompra = {
      id: compra.id,
      proveedorId: compra.proveedorId,
      productoId: compra.productoId,
      cantidad: compra.cantidad,
      costoUnitario: compra.costoUnitario,
      comprobante: compra.comprobante ?? '',
      observacion: compra.observacion ?? '',
      fecha: compra.fecha
    };
    this.mostrarModalCompra = true;
  }

  cerrarModalCompra(): void {
    this.mostrarModalCompra = false;
  }

  totalPreview(): number {
    const cantidad = Number(this.formCompra.cantidad);
    const costo = Number(this.formCompra.costoUnitario);
    if (!cantidad || !costo || cantidad < 0 || costo < 0) return 0;
    return this.redondear(cantidad * costo);
  }

  guardarCompra(): void {
    if (this.guardando) return;

    const f = this.formCompra;

    if (!f.proveedorId) {
      alert('Selecciona un proveedor');
      return;
    }

    if (!this.modoEdicionCompra) {
      if (!f.productoId) {
        alert('Selecciona un producto');
        return;
      }

      const cantidad = Number(f.cantidad);
      if (!f.cantidad || !Number.isInteger(cantidad) || cantidad <= 0) {
        alert('La cantidad debe ser un número entero mayor a 0');
        return;
      }

      const costo = Number(f.costoUnitario);
      if (!f.costoUnitario || isNaN(costo) || costo <= 0) {
        alert('El costo unitario debe ser mayor a 0');
        return;
      }
    }

    if (!f.fecha) {
      alert('Indica la fecha de la compra');
      return;
    }

    if (f.fecha > this.hoy()) {
      alert('La fecha de la compra no puede ser futura');
      return;
    }

    const datos: SolicitudCompra = {
      proveedorId: f.proveedorId,
      productoId: f.productoId,
      cantidad: Number(f.cantidad),
      costoUnitario: Number(f.costoUnitario),
      comprobante: f.comprobante.trim(),
      observacion: f.observacion.trim(),
      fecha: f.fecha
    };

    const peticion = this.modoEdicionCompra
      ? this.compraService.actualizarCompra(f.id, datos)
      : this.compraService.agregarCompra(datos);

    this.guardando = true;

    peticion.subscribe({
      next: () => {
        this.guardando = false;
        this.cerrarModalCompra();
        this.cargarTodo();
        this.cdr.detectChanges();
      },
      error: (error: HttpErrorResponse) => {
        this.guardando = false;
        this.mostrarError(error, 'No se pudo guardar la compra');
        this.cdr.detectChanges();
      }
    });
  }

  eliminarCompra(compra: Compra): void {
    const confirmar = confirm(
      '¿Seguro que deseas eliminar la compra #' + compra.id +
      ' de "' + compra.productoNombre + '"?\n\n' +
      'Se descontarán ' + compra.cantidad + ' unidades del stock.'
    );
    if (!confirmar) return;

    this.compraService.eliminarCompra(compra.id).subscribe({
      next: () => this.cargarTodo(),
      error: (error: HttpErrorResponse) =>
        this.mostrarError(error, 'No se pudo eliminar la compra')
    });
  }

  // ===================== PAGOS =====================

  /** Lista de compras que se pueden elegir en el modal de pago. */
  comprasParaPago(): Compra[] {
    return this.modoEdicionPago
      ? this.compras
      : this.compras.filter(c => c.saldo > 0);
  }

  compraSeleccionada(): Compra | undefined {
    return this.compras.find(c => c.id === this.formPago.compraId);
  }

  saldoDisponible(): number {
    const compra = this.compraSeleccionada();
    if (!compra) return 0;
    return this.redondear(compra.saldo + (this.modoEdicionPago ? this.montoOriginal : 0));
  }

  /** Al elegir la compra se llenan el monto (saldo) y el n.º de operación automáticamente. */
  alElegirCompraPago(compraId: number): void {
    this.formPago.compraId = compraId;
    const compra = this.compras.find(c => c.id === compraId);
    this.formPago.monto = compra ? compra.saldo : null;
    this.formPago.referencia = compra ? this.generarReferenciaPago(compra.id) : '';
  }

  abrirModalNuevoPago(compra?: Compra): void {
    this.modoEdicionPago = false;
    this.montoOriginal = 0;
    this.formPago = this.pagoVacio();

    if (compra) {
      this.formPago.compraId = compra.id;
      this.formPago.monto = compra.saldo;
      this.formPago.referencia = this.generarReferenciaPago(compra.id);
    }

    this.mostrarModalPago = true;
  }

  abrirModalEditarPago(pago: Pago): void {
    this.modoEdicionPago = true;
    this.montoOriginal = pago.monto;
    this.formPago = {
      id: pago.id,
      compraId: pago.compraId,
      monto: pago.monto,
      metodo: pago.metodo,
      referencia: pago.referencia ?? '',
      fecha: pago.fecha
    };
    this.mostrarModalPago = true;
  }

  cerrarModalPago(): void {
    this.mostrarModalPago = false;
  }

  guardarPago(): void {
    if (this.guardando) return;

    const f = this.formPago;

    if (!f.compraId) {
      alert('Selecciona la compra que vas a pagar');
      return;
    }

    const monto = Number(f.monto);
    if (!f.monto || isNaN(monto) || monto <= 0) {
      alert('El monto debe ser mayor a 0');
      return;
    }

    if (this.redondear(monto) > this.saldoDisponible()) {
      alert('El monto supera el saldo disponible (S/ ' + this.saldoDisponible().toFixed(2) + ')');
      return;
    }

    if (!f.fecha) {
      alert('Indica la fecha del pago');
      return;
    }

    if (f.fecha > this.hoy()) {
      alert('La fecha del pago no puede ser futura');
      return;
    }

    const datos: SolicitudPago = {
      compraId: f.compraId,
      monto: this.redondear(monto),
      metodo: f.metodo,
      referencia: f.referencia.trim(),
      fecha: f.fecha
    };

    const peticion = this.modoEdicionPago
      ? this.pagoService.actualizarPago(f.id, datos)
      : this.pagoService.agregarPago(datos);

    this.guardando = true;

    peticion.subscribe({
      next: () => {
        this.guardando = false;
        this.cerrarModalPago();
        this.cargarTodo();
        this.cdr.detectChanges();
      },
      error: (error: HttpErrorResponse) => {
        this.guardando = false;
        this.mostrarError(error, 'No se pudo guardar el pago');
        this.cdr.detectChanges();
      }
    });
  }

  eliminarPago(pago: Pago): void {
    const confirmar = confirm(
      '¿Seguro que deseas eliminar el pago de S/ ' + pago.monto.toFixed(2) +
      ' a "' + pago.proveedorNombre + '"?\n\nLa compra volverá a tener ese saldo pendiente.'
    );
    if (!confirmar) return;

    this.pagoService.eliminarPago(pago.id).subscribe({
      next: () => this.cargarTodo(),
      error: (error: HttpErrorResponse) =>
        this.mostrarError(error, 'No se pudo eliminar el pago')
    });
  }

  // ===================== OTROS =====================

  cerrarSesion() {
    this.auth.cerrarSesion();
    this.router.navigate(['/login']);
  }

  /**
   * Siguiente comprobante: F001-00001, F001-00002, ...
   * Toma el número más alto que ya existe con ese formato y le suma 1.
   */
  private generarComprobante(): string {
    const prefijo = 'F001-';

    const usados = this.compras
      .map(c => c.comprobante ?? '')
      .filter(texto => texto.startsWith(prefijo))
      .map(texto => Number(texto.slice(prefijo.length)))
      .filter(n => Number.isInteger(n) && n > 0);

    const siguiente = (usados.length ? Math.max(...usados) : 0) + 1;
    return prefijo + String(siguiente).padStart(5, '0');
  }

  /**
   * Número de operación del pago: OP-<compra>-<n° de pago>, por ejemplo OP-003-02
   * (segundo pago de la compra #3). Se puede cambiar por el número real de Yape/Plin.
   */
  private generarReferenciaPago(compraId: number): string {
    const prefijo = `OP-${String(compraId).padStart(3, '0')}-`;

    const usados = this.pagos
      .filter(p => p.compraId === compraId)
      .map(p => p.referencia ?? '')
      .filter(texto => texto.startsWith(prefijo))
      .map(texto => Number(texto.slice(prefijo.length)))
      .filter(n => Number.isInteger(n) && n > 0);

    const siguiente = (usados.length ? Math.max(...usados) : 0) + 1;
    return prefijo + String(siguiente).padStart(2, '0');
  }

  private compraVacia(): FormCompra {
    return {
      id: 0,
      proveedorId: 0,
      productoId: 0,
      cantidad: 1,
      costoUnitario: null,
      comprobante: '',
      observacion: '',
      fecha: this.hoy()
    };
  }

  private pagoVacio(): FormPago {
    return {
      id: 0,
      compraId: 0,
      monto: null,
      metodo: 'YAPE',
      referencia: '',
      fecha: this.hoy()
    };
  }

  private hoy(): string {
    const d = new Date();
    const mes = String(d.getMonth() + 1).padStart(2, '0');
    const dia = String(d.getDate()).padStart(2, '0');
    return `${d.getFullYear()}-${mes}-${dia}`;
  }

  private redondear(valor: number): number {
    return Math.round((valor + Number.EPSILON) * 100) / 100;
  }

  private mostrarError(error: HttpErrorResponse, porDefecto: string): void {
    console.error(porDefecto, error);

    if (error.status === 0) {
      alert('No se pudo conectar con el servidor. Verifica que el backend (Spring Boot) esté corriendo en el puerto 8080.');
    } else if (error.status === 403) {
      alert('No tienes permiso para realizar esta acción (solo administradores).');
    } else if (typeof error.error === 'string' && error.error.trim()) {
      alert(error.error);
    } else {
      alert(`${porDefecto} (error ${error.status}).`);
    }
  }
}