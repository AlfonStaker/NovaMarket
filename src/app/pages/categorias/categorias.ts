import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth';
import { CategoriaService, Categoria } from '../../services/categoria';
import { mensajeError } from '../../services/errores';
import { Sidebar } from '../../components/sidebar/sidebar';
import { Buscador } from '../../components/buscador/buscador';
import { AlertaError } from '../../components/alerta-error/alerta-error';
import { CategoriaForm } from '../../components/categoria-form/categoria-form';

@Component({
  selector: 'app-categorias',
  imports: [Sidebar, Buscador, AlertaError, CategoriaForm],
  templateUrl: './categorias.html',
  styleUrl: './categorias.scss'
})
export class Categorias implements OnInit {

  categorias: Categoria[] = [];
  nombresCategorias: string[] = [];
  filtro = '';

  mostrarModal = false;
  modoEdicion = false;
  guardando = false;
  categoriaSeleccionada: Categoria = { id: 0, nombre: '', descripcion: '' };

  // Error de la pantalla (carga, eliminación) y error del modal (guardado)
  errorMensaje = '';
  errorModal = '';

  constructor(
    private router: Router,
    public auth: AuthService,
    private categoriaService: CategoriaService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.cargarCategorias();
  }

  cargarCategorias(): void {
    this.categoriaService.listarCategorias().subscribe({
      next: (data) => {
        this.categorias = data;
        this.nombresCategorias = data.map(c => c.nombre);
        this.errorMensaje = '';
        this.cdr.detectChanges();
      },
      error: (error) => {
        console.error('Error al obtener categorías:', error);
        this.errorMensaje = mensajeError(error, 'No se pudo cargar la lista de categorías');
        this.cdr.detectChanges();
      }
    });
  }

  categoriasFiltradas(): Categoria[] {
    const texto = this.filtro.trim().toLowerCase();
    if (!texto) return this.categorias;
    return this.categorias.filter(c => c.nombre.toLowerCase().includes(texto));
  }

  abrirModalNueva(): void {
    this.modoEdicion = false;
    this.errorModal = '';
    this.categoriaSeleccionada = { id: 0, nombre: '', descripcion: '' };
    this.mostrarModal = true;
  }

  abrirModalEditar(categoria: Categoria): void {
    this.modoEdicion = true;
    this.errorModal = '';
    this.categoriaSeleccionada = { ...categoria };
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

  // Recibe la categoría ya validada que emite el componente hijo (@Output)
  onCategoriaGuardada(categoria: Categoria): void {
    this.guardando = true;
    this.errorModal = '';

    const peticion = this.modoEdicion
      ? this.categoriaService.actualizarCategoria(categoria.id, categoria)
      : this.categoriaService.agregarCategoria(categoria);

    peticion.subscribe({
      next: () => {
        this.cerrarModal();
        this.cargarCategorias();
      },
      error: (error) => {
        console.error('Error al guardar categoría:', error);
        this.guardando = false;
        this.errorModal = mensajeError(
          error,
          this.modoEdicion ? 'No se pudo actualizar la categoría' : 'No se pudo agregar la categoría'
        );
        this.cdr.detectChanges();
      }
    });
  }

  eliminarCategoria(categoria: Categoria): void {
    const confirmar = confirm('¿Seguro que deseas eliminar la categoría "' + categoria.nombre + '"?');
    if (!confirmar) return;

    this.categoriaService.eliminarCategoria(categoria.id).subscribe({
      next: () => this.cargarCategorias(),
      error: (error) => {
        console.error('Error al eliminar categoría:', error);
        this.errorMensaje = mensajeError(error, 'No se pudo eliminar la categoría');
        this.cdr.detectChanges();
      }
    });
  }

  cerrarSesion() {
    this.auth.cerrarSesion();
    this.router.navigate(['/login']);
  }
}