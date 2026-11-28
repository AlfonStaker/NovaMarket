import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth';
import { InventarioService, Movimiento, SolicitudMovimiento } from '../../services/inventario';
import { ProductoService, Producto } from '../../services/producto';
import { mensajeError } from '../../services/errores';
import { Sidebar } from '../../components/sidebar/sidebar';
import { AlertaError } from '../../components/alerta-error/alerta-error';
import { MovimientoForm } from '../../components/movimiento-form/movimiento-form';

@Component({
  selector: 'app-inventario',
  imports: [Sidebar, AlertaError, MovimientoForm],
  templateUrl: './inventario.html',
  styleUrl: './inventario.scss'
})
export class Inventario implements OnInit {

  movimientos: Movimiento[] = [];
  productos: Producto[] = [];

  mostrarModal = false;
  modoEdicion = false;
  idEdicion = 0;
  guardando = false;
  datosMovimiento: SolicitudMovimiento = { productoId: 0, tipo: 'ENTRADA', cantidad: 1, motivo: '' };

  errorMensaje = '';
  errorModal = '';

  constructor(
    private router: Router,
    public auth: AuthService,
    private inventarioService: InventarioService,
    private productoService: ProductoService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.cargarMovimientos();
    this.cargarProductos();
  }

  cargarProductos(): void {
    this.productoService.listarProductos().subscribe({
      next: (data) => {
        this.productos = data;
        this.cdr.detectChanges();
      },
      error: (error) => {
        console.error('Error al obtener productos:', error);
        this.errorMensaje = mensajeError(error, 'No se pudo cargar la lista de productos');
        this.cdr.detectChanges();
      }
    });
  }

  cargarMovimientos(): void {
    this.inventarioService.listarMovimientos().subscribe({
      next: (data) => {
        this.movimientos = data;
        this.errorMensaje = '';
        this.cdr.detectChanges();
      },
      error: (error) => {
        console.error('Error al obtener movimientos:', error);
        this.errorMensaje = mensajeError(error, 'No se pudo cargar el historial de movimientos');
        this.cdr.detectChanges();
      }
    });
  }

  /** Los movimientos generados por Compras se gestionan solo desde Compras y pagos. */
  esDeCompra(mov: Movimiento): boolean {
    const motivo = mov.motivo ?? '';
    return motivo.startsWith('Compra #') || motivo.startsWith('Anulación de compra #');
  }

  abrirModal(): void {
    this.modoEdicion = false;
    this.idEdicion = 0;
    this.errorModal = '';
    this.datosMovimiento = { productoId: 0, tipo: 'ENTRADA', cantidad: 1, motivo: '' };
    this.mostrarModal = true;
  }

  abrirModalEditar(mov: Movimiento): void {
    this.modoEdicion = true;
    this.idEdicion = mov.id;
    this.errorModal = '';
    this.datosMovimiento = {
      productoId: mov.productoId ?? 0,
      tipo: mov.tipo,
      cantidad: mov.cantidad,
      motivo: mov.motivo
    };
    this.mostrarModal = true;
  }

  cerrarModal(): void {
    this.mostrarModal = false;
    this.guardando = false;
    this.errorModal = '';
  }

  cerrarError(): void {
    this.errorMensaje = '';
  }

  // Recibe el movimiento ya validado que emite el componente hijo (@Output)
  onMovimientoGuardado(datos: SolicitudMovimiento): void {
    if (this.guardando) return;

    const peticion = this.modoEdicion
      ? this.inventarioService.actualizarMovimiento(this.idEdicion, datos)
      : this.inventarioService.registrarMovimiento(datos);

    this.guardando = true;
    this.errorModal = '';

    peticion.subscribe({
      next: (resultado) => {
        this.guardando = false;

        if (!resultado) {
          this.errorModal = 'No se pudo guardar el movimiento (verifica el stock disponible)';
          this.cdr.detectChanges();
          return;
        }

        this.cargarMovimientos();
        this.cargarProductos();
        this.cerrarModal();
        this.cdr.detectChanges();
      },
      error: (error) => {
        this.guardando = false;
        console.error('Error al guardar movimiento:', error);
        this.errorModal = mensajeError(error, 'No se pudo guardar el movimiento');
        this.cdr.detectChanges();
      }
    });
  }

  eliminarMovimiento(mov: Movimiento): void {
    const efecto = mov.tipo === 'ENTRADA'
      ? 'Se restarán ' + mov.cantidad + ' unidad(es) del stock.'
      : 'Se devolverán ' + mov.cantidad + ' unidad(es) al stock.';

    const confirmar = confirm(
      '¿Seguro que deseas eliminar el movimiento #' + mov.id +
      ' (' + mov.tipo + ' de "' + mov.productoNombre + '")?\n\n' + efecto
    );
    if (!confirmar) return;

    this.inventarioService.eliminarMovimiento(mov.id).subscribe({
      next: () => {
        this.cargarMovimientos();
        this.cargarProductos();
      },
      error: (error) => {
        console.error('Error al eliminar movimiento:', error);
        this.errorMensaje = mensajeError(error, 'No se pudo eliminar el movimiento');
        this.cdr.detectChanges();
      }
    });
  }

  cerrarSesion() {
    this.auth.cerrarSesion();
    this.router.navigate(['/login']);
  }
}