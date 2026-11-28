import { Component, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AuthService, Rol } from '../../services/auth';

@Component({
  imports: [FormsModule, RouterLink],
  selector: 'app-registro',
  styleUrl: './registro.scss',
  templateUrl: './registro.html',
})
export class Registro {

  nombre = '';
  dni = '';
  password = '';
  confirmarPassword = '';
  rol: Rol = 'EMPLEADO';

  cargando = signal(false);
  error = signal('');

  constructor(
    private router: Router,
    private auth: AuthService
  ) {}

  /** Bloquea teclas: solo números. */
  bloquearTecla(evento: KeyboardEvent) {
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
  filtrarDni(evento: Event) {
    const campo = evento.target as HTMLInputElement;
    const soloDigitos = campo.value.replace(/\D/g, '');
    const limpio = soloDigitos;

    campo.value = limpio;
    this.dni = limpio;
  }

  registrarse() {
    const nombre = this.nombre.trim();
    const dni = this.dni.trim();

    if (!nombre) {
      this.error.set('Ingresa tu nombre completo');
      return;
    }

    if (!/^\d{8}$/.test(dni)) {
      this.error.set('El DNI debe tener 8 dígitos');
      return;
    }

    if (this.password.length < 6) {
      this.error.set('La contraseña debe tener al menos 6 caracteres');
      return;
    }

    if (this.password !== this.confirmarPassword) {
      this.error.set('Las contraseñas no coinciden');
      return;
    }

    this.cargando.set(true);
    this.error.set('');

    this.auth.registrar({ nombre, dni, password: this.password, rol: this.rol }).subscribe({
      next: () => {
        this.cargando.set(false);
        this.router.navigate(['/login'], { queryParams: { registro: 'ok' } });
      },
      error: (error) => {
        this.cargando.set(false);

        if (error.status === 0) {
          this.error.set('No se pudo conectar con el servidor. Verifica que el backend esté corriendo en el puerto 8080.');
        } else if ((error.status === 400 || error.status === 409) && typeof error.error === 'string') {
          this.error.set(error.error);
        } else {
          this.error.set(`Error del servidor (${error.status}). Inténtalo de nuevo.`);
        }
      }
    });
  }
}