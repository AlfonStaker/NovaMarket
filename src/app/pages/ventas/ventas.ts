import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth';
import { VentaService, Venta, SolicitudVenta } from '../../services/venta';
import { ProductoService, Producto } from '../../services/producto';
import { mensajeError } from '../../services/errores';
import { Sidebar } from '../../components/sidebar/sidebar';
import { AlertaError } from '../../components/alerta-error/alerta-error';
import { VentaForm } from '../../components/venta-form/venta-form';

@Component({
  selector: 'app-ventas',
  imports: [Sidebar, AlertaError, VentaForm],
  templateUrl: './ventas.html',
  styleUrl: './ventas.scss'
})
export class Ventas implements OnInit {

  ventas: Venta[] = [];
  productos: Producto[] = [];

  mostrarModal = false;
  modoEdicion = false;
  idEdicion = 0;
  guardando = false;
  datosVenta: SolicitudVenta = { productoId: 0, cantidad: 1, cliente: '' };

  errorMensaje = '';
  errorModal = '';

  constructor(
    private router: Router,
    public auth: AuthService,
    private ventaService: VentaService,
    private productoService: ProductoService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.cargarVentas();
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

  cargarVentas(): void {
    this.ventaService.listarVentas().subscribe({
      next: (data) => {
        this.ventas = data;
        this.errorMensaje = '';
        this.cdr.detectChanges();
      },
      error: (error) => {
        console.error('Error al obtener ventas:', error);
        this.errorMensaje = mensajeError(error, 'No se pudo cargar la lista de ventas');
        this.cdr.detectChanges();
      }
    });
  }

  abrirModal(): void {
    this.modoEdicion = false;
    this.idEdicion = 0;
    this.errorModal = '';
    this.datosVenta = { productoId: 0, cantidad: 1, cliente: '' };
    this.mostrarModal = true;
  }

  abrirModalEditar(venta: Venta): void {
    this.modoEdicion = true;
    this.idEdicion = venta.id;
    this.errorModal = '';
    this.datosVenta = {
      productoId: venta.productoId ?? 0,
      cantidad: venta.cantidad,
      cliente: venta.cliente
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

  // Recibe la venta ya validada que emite el componente hijo (@Output)
  onVentaGuardada(datos: SolicitudVenta): void {
    if (this.guardando) return;

    const peticion = this.modoEdicion
      ? this.ventaService.actualizarVenta(this.idEdicion, datos)
      : this.ventaService.registrarVenta(datos);

    this.guardando = true;
    this.errorModal = '';

    peticion.subscribe({
      next: (resultado) => {
        this.guardando = false;

        if (!resultado) {
          this.errorModal = 'No se pudo guardar la venta (verifica el stock disponible)';
          this.cdr.detectChanges();
          return;
        }

        this.cargarVentas();
        this.cargarProductos();
        this.cerrarModal();
        this.cdr.detectChanges();
      },
      error: (error) => {
        this.guardando = false;
        console.error('Error al guardar venta:', error);
        this.errorModal = mensajeError(error, 'No se pudo guardar la venta');
        this.cdr.detectChanges();
      }
    });
  }

  eliminarVenta(venta: Venta): void {
    const confirmar = confirm(
      '¿Seguro que deseas eliminar la venta #' + venta.id +
      ' de "' + venta.cliente + '"?\n\n' +
      'Se devolverán ' + venta.cantidad + ' unidad(es) al stock.'
    );
    if (!confirmar) return;

    this.ventaService.eliminarVenta(venta.id).subscribe({
      next: () => {
        this.cargarVentas();
        this.cargarProductos();
      },
      error: (error) => {
        console.error('Error al eliminar venta:', error);
        this.errorMensaje = mensajeError(error, 'No se pudo eliminar la venta');
        this.cdr.detectChanges();
      }
    });
  }

  cerrarSesion() {
    this.auth.cerrarSesion();
    this.router.navigate(['/login']);
  }
}