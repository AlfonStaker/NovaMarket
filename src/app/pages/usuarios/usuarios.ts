import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AuthService, Rol } from '../../services/auth';
import { UsuarioService, Usuario } from '../../services/usuario';

interface FormularioUsuario {
  id: number;
  nombre: string;
  dni: string;
  password: string;
  rol: Rol;
  actual: boolean;
}

@Component({
  selector: 'app-usuarios',
  imports: [RouterLink, FormsModule],
  templateUrl: './usuarios.html',
  styleUrl: './usuarios.scss'
})
export class Usuarios implements OnInit {

  usuarios: Usuario[] = [];
  filtro = '';

  mostrarModal = false;
  modoEdicion = false;
  guardando = false;
  form: FormularioUsuario = this.formularioVacio();

  constructor(
    private router: Router,
    public auth: AuthService,
    private usuarioService: UsuarioService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.cargarUsuarios();
  }

  cargarUsuarios(): void {
    this.usuarioService.listarUsuarios().subscribe({
      next: (data) => {
        this.usuarios = data;
        this.cdr.detectChanges();
      },
      error: (error: HttpErrorResponse) => {
        console.error('Error al obtener usuarios:', error);
        alert(this.mensajeError(error, 'No se pudo cargar la lista de usuarios'));
      }
    });
  }

  usuariosFiltrados(): Usuario[] {
    const texto = this.filtro.trim().toLowerCase();
    if (!texto) return this.usuarios;

    return this.usuarios.filter(u =>
      u.nombre.toLowerCase().includes(texto) ||
      u.dni.includes(texto) ||
      this.etiquetaRol(u.rol).toLowerCase().includes(texto)
    );
  }

  etiquetaRol(rol: string): string {
    return rol === 'ADMINISTRADOR' ? 'Administrador' : 'Empleado';
  }

  abrirModalNuevo(): void {
    this.modoEdicion = false;
    this.form = this.formularioVacio();
    this.mostrarModal = true;
  }

  abrirModalEditar(usuario: Usuario): void {
    this.modoEdicion = true;
    this.form = {
      id: usuario.id,
      nombre: usuario.nombre,
      dni: usuario.dni,
      password: '',
      rol: usuario.rol,
      actual: usuario.actual
    };
    this.mostrarModal = true;
  }

  cerrarModal(): void {
    this.mostrarModal = false;
  }

  /** Bloquea teclas: solo números. */
  bloquearTecla(evento: KeyboardEvent): void {
    // Deja pasar Backspace, flechas, Tab, Enter, Ctrl+V, Ctrl+C, etc.
    if (evento.ctrlKey || evento.metaKey || evento.altKey || evento.key.length !== 1) {
      return;
    }

    // Solo números
    if (!/^\d$/.test(evento.key)) {
      evento.preventDefault();
    }
  }

  /** Cubre pegar, autocompletar y teclados móviles. */
  filtrarDni(evento: Event): void {
    const campo = evento.target as HTMLInputElement;
    const soloDigitos = campo.value.replace(/\D/g, '');
    const limpio = soloDigitos;

    campo.value = limpio;
    this.form.dni = limpio;
  }

  guardarUsuario(): void {
    if (this.guardando) return;

    const nombre = this.form.nombre.trim();
    const dni = this.form.dni.trim();
    const password = this.form.password;

    if (!nombre) {
      alert('El nombre es obligatorio');
      return;
    }

    if (!/^\d{8}$/.test(dni)) {
      alert('El DNI debe tener 8 dígitos');
      return;
    }

    if (!this.modoEdicion && password.length < 6) {
      alert('La contraseña debe tener al menos 6 caracteres');
      return;
    }

    if (this.modoEdicion && password.length > 0 && password.length < 6) {
      alert('La nueva contraseña debe tener al menos 6 caracteres (o déjala vacía para no cambiarla)');
      return;
    }

    const datos = { nombre, dni, rol: this.form.rol, password };

    const peticion = this.modoEdicion
      ? this.usuarioService.actualizarUsuario(this.form.id, datos)
      : this.usuarioService.agregarUsuario(datos);

    this.guardando = true;

    peticion.subscribe({
      next: () => {
        this.guardando = false;
        this.cerrarModal();
        this.cargarUsuarios();
        this.cdr.detectChanges();
      },
      error: (error: HttpErrorResponse) => {
        console.error('Error al guardar usuario:', error);
        this.guardando = false;
        alert(this.mensajeError(error, 'No se pudo guardar el usuario'));
        this.cdr.detectChanges();
      }
    });
  }

  eliminarUsuario(usuario: Usuario): void {
    if (usuario.actual) {
      alert('No puedes eliminar tu propio usuario');
      return;
    }

    const confirmar = confirm('¿Seguro que deseas eliminar al usuario "' + usuario.nombre + '"?');
    if (!confirmar) return;

    this.usuarioService.eliminarUsuario(usuario.id).subscribe({
      next: () => this.cargarUsuarios(),
      error: (error: HttpErrorResponse) => {
        console.error('Error al eliminar usuario:', error);
        alert(this.mensajeError(error, 'No se pudo eliminar el usuario'));
      }
    });
  }

  cerrarSesion() {
    this.auth.cerrarSesion();
    this.router.navigate(['/login']);
  }

  private formularioVacio(): FormularioUsuario {
    return { id: 0, nombre: '', dni: '', password: '', rol: 'EMPLEADO', actual: false };
  }

  private mensajeError(error: HttpErrorResponse, porDefecto: string): string {
    if (error.status === 0) {
      return 'No se pudo conectar con el servidor. Verifica que el backend (Spring Boot) esté corriendo en el puerto 8080.';
    }
    if (error.status === 403) {
      return 'No tienes permiso para realizar esta acción (solo administradores).';
    }
    if (typeof error.error === 'string' && error.error.trim()) {
      return error.error;
    }
    return `${porDefecto} (error ${error.status}).`;
  }
}