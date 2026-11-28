import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth';
import { ProductoService, Producto } from '../../services/producto';
import { mensajeError } from '../../services/errores';
import { Sidebar } from '../../components/sidebar/sidebar';
import { Buscador } from '../../components/buscador/buscador';
import { ProductoForm } from '../../components/producto-form/producto-form';

@Component({
  selector: 'app-productos',
  imports: [Sidebar, Buscador, ProductoForm],
  templateUrl: './productos.html',
  styleUrl: './productos.scss'
})
export class Productos implements OnInit {

  productos: Producto[] = [];
  nombresProductos: string[] = [];
  filtro = '';

  mostrarModal = false;
  modoEdicion = false;
  guardando = false;
  productoSeleccionado: Producto = { id: 0, nombre: '', precio: 0, stock: 0 };

  // Mensaje de error de la pantalla (carga, eliminación) y del modal (guardado)
  errorMensaje = '';
  errorModal = '';

  constructor(
    private router: Router,
    public auth: AuthService,
    private productoService: ProductoService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.cargarProductos();
  }

  cargarProductos(): void {
    this.productoService.listarProductos().subscribe({
      next: (data) => {
        this.productos = data;
        this.nombresProductos = data.map(p => p.nombre);
        this.errorMensaje = '';
        this.cdr.detectChanges();
      },
      error: (error) => {
        console.error('Error al obtener productos:', error);
        this.errorMensaje = mensajeError(error, 'No se pudo cargar la lista de productos');
        this.cdr.detectChanges();
      }
    });
  }

  productosFiltrados(): Producto[] {
    const texto = this.filtro.trim().toLowerCase();
    if (!texto) return this.productos;
    return this.productos.filter(p => p.nombre.toLowerCase().includes(texto));
  }

  abrirModalNuevo(): void {
    this.modoEdicion = false;
    this.errorModal = '';
    this.productoSeleccionado = { id: 0, nombre: '', precio: 0, stock: 0 };
    this.mostrarModal = true;
  }

  abrirModalEditar(producto: Producto): void {
    this.modoEdicion = true;
    this.errorModal = '';
    this.productoSeleccionado = { ...producto };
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

  // Recibe el producto ya validado que emite el componente hijo (@Output)
  onProductoGuardado(producto: Producto): void {
    this.guardando = true;
    this.errorModal = '';

    const peticion = this.modoEdicion
      ? this.productoService.actualizarProducto(producto.id, producto)
      : this.productoService.agregarProducto(producto);

    peticion.subscribe({
      next: () => {
        this.cerrarModal();
        this.cargarProductos();
      },
      error: (error) => {
        console.error('Error al guardar producto:', error);
        this.guardando = false;
        this.errorModal = mensajeError(
          error,
          this.modoEdicion ? 'No se pudo actualizar el producto' : 'No se pudo agregar el producto'
        );
        this.cdr.detectChanges();
      }
    });
  }

  eliminarProducto(producto: Producto): void {
    const confirmar = confirm('¿Seguro que deseas eliminar el producto "' + producto.nombre + '"?');
    if (!confirmar) return;

    this.productoService.eliminarProducto(producto.id).subscribe({
      next: () => this.cargarProductos(),
      error: (error) => {
        console.error('Error al eliminar producto:', error);
        this.errorMensaje = mensajeError(error, 'No se pudo eliminar el producto');
        this.cdr.detectChanges();
      }
    });
  }

  cerrarSesion() {
    this.auth.cerrarSesion();
    this.router.navigate(['/login']);
  }
}