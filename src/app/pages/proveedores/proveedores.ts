import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth';
import { ProveedorService, Proveedor } from '../../services/proveedor';
import { mensajeError } from '../../services/errores';
import { Sidebar } from '../../components/sidebar/sidebar';
import { Buscador } from '../../components/buscador/buscador';
import { AlertaError } from '../../components/alerta-error/alerta-error';
import { ProveedorForm } from '../../components/proveedor-form/proveedor-form';

@Component({
  selector: 'app-proveedores',
  imports: [Sidebar, Buscador, AlertaError, ProveedorForm],
  templateUrl: './proveedores.html',
  styleUrl: './proveedores.scss'
})
export class Proveedores implements OnInit {

  proveedores: Proveedor[] = [];
  nombresProveedores: string[] = [];
  filtro = '';

  mostrarModal = false;
  modoEdicion = false;
  guardando = false;
  proveedorSeleccionado: Proveedor = { id: 0, nombre: '', contacto: '', telefono: '', email: '' };

  errorMensaje = '';
  errorModal = '';

  constructor(
    private router: Router,
    public auth: AuthService,
    private proveedorService: ProveedorService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.cargarProveedores();
  }

  cargarProveedores(): void {
    this.proveedorService.listarProveedores().subscribe({
      next: (data) => {
        this.proveedores = data;
        this.nombresProveedores = data.map(p => p.nombre);
        this.errorMensaje = '';
        this.cdr.detectChanges();
      },
      error: (error) => {
        console.error('Error al obtener proveedores:', error);
        this.errorMensaje = mensajeError(error, 'No se pudo cargar la lista de proveedores');
        this.cdr.detectChanges();
      }
    });
  }

  proveedoresFiltrados(): Proveedor[] {
    const texto = this.filtro.trim().toLowerCase();
    if (!texto) return this.proveedores;
    return this.proveedores.filter(p => p.nombre.toLowerCase().includes(texto));
  }

  abrirModalNuevo(): void {
    this.modoEdicion = false;
    this.errorModal = '';
    this.proveedorSeleccionado = { id: 0, nombre: '', contacto: '', telefono: '', email: '' };
    this.mostrarModal = true;
  }

  abrirModalEditar(proveedor: Proveedor): void {
    this.modoEdicion = true;
    this.errorModal = '';
    this.proveedorSeleccionado = { ...proveedor };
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

  // Recibe el proveedor ya validado que emite el componente hijo (@Output)
  onProveedorGuardado(proveedor: Proveedor): void {
    this.guardando = true;
    this.errorModal = '';

    const peticion = this.modoEdicion
      ? this.proveedorService.actualizarProveedor(proveedor.id, proveedor)
      : this.proveedorService.agregarProveedor(proveedor);

    peticion.subscribe({
      next: () => {
        this.cerrarModal();
        this.cargarProveedores();
      },
      error: (error) => {
        console.error('Error al guardar proveedor:', error);
        this.guardando = false;
        this.errorModal = mensajeError(
          error,
          this.modoEdicion ? 'No se pudo actualizar el proveedor' : 'No se pudo agregar el proveedor'
        );
        this.cdr.detectChanges();
      }
    });
  }

  eliminarProveedor(proveedor: Proveedor): void {
    const confirmar = confirm('¿Seguro que deseas eliminar al proveedor "' + proveedor.nombre + '"?');
    if (!confirmar) return;

    this.proveedorService.eliminarProveedor(proveedor.id).subscribe({
      next: () => this.cargarProveedores(),
      error: (error) => {
        console.error('Error al eliminar proveedor:', error);
        this.errorMensaje = mensajeError(error, 'No se pudo eliminar el proveedor');
        this.cdr.detectChanges();
      }
    });
  }

  cerrarSesion() {
    this.auth.cerrarSesion();
    this.router.navigate(['/login']);
  }
}