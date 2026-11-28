import { Component, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../services/auth';

@Component({
  imports: [FormsModule, RouterLink],
  selector: 'app-login',
  styleUrl: './login.scss',
  templateUrl: './login.html',
})
export class Login {

  dni = '';
  password = '';

  cargando = signal(false);
  error = signal('');
  exito = signal('');

  constructor(
    private router: Router,
    private route: ActivatedRoute,
    private auth: AuthService
  ) {
    const params = this.route.snapshot.queryParamMap;

    if (params.get('sesion') === 'expirada') {
      this.error.set('Tu sesión expiró. Inicia sesión nuevamente.');
    }

    if (params.get('registro') === 'ok') {
      this.exito.set('Cuenta creada correctamente. Ya puedes iniciar sesión.');
    }
  }

  iniciarSesion() {
    if (!this.dni.trim() || !this.password) {
      this.error.set('Ingresa tu DNI y tu contraseña');
      return;
    }

    this.cargando.set(true);
    this.error.set('');
    this.exito.set('');

    this.auth.login(this.dni.trim(), this.password).subscribe({
      next: () => {
        this.cargando.set(false);
        this.router.navigate(['/dashboard']);
      },
      error: (error) => {
        this.cargando.set(false);

        if (error.status === 0) {
          this.error.set('No se pudo conectar con el servidor. Verifica que el backend esté corriendo en el puerto 8080.');
        } else if (error.status === 401) {
          this.error.set('DNI o contraseña incorrectos');
        } else if (error.status === 403) {
          this.error.set('Tu usuario no tiene un rol válido asignado. Contacta al administrador.');
        } else {
          this.error.set(`Error del servidor (${error.status}). Inténtalo de nuevo.`);
        }
      }
    });
  }
}