import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';

import { API_BASE } from './api';
import { API_BASE } from './auth';

export { API_BASE };

export type Rol = 'ADMINISTRADOR' | 'EMPLEADO';

export interface Sesion {
  token: string;
  tipo: string;
  expiraEn: number;
  nombre: string;
  dni: string;
  rol: Rol;
}

export interface SolicitudRegistro {
  nombre: string;
  dni: string;
  password: string;
  rol: Rol;
}

export interface RegistroRespuesta {
  nombre: string;
  dni: string;
  rol: Rol;
}

@Injectable({
  providedIn: 'root'
})
export class AuthService {

  private apiUrl = `${API_BASE}/auth`;
  private readonly CLAVE = 'novamarket_sesion';

  private sesionActual: Sesion | null = this.leerSesion();

  constructor(private http: HttpClient) {}

  login(dni: string, password: string): Observable<Sesion> {
    return this.http.post<Sesion>(`${this.apiUrl}/login`, { dni, password }).pipe(
      tap((sesion) => this.guardarSesion(sesion))
    );
  }

  registrar(datos: SolicitudRegistro): Observable<RegistroRespuesta> {
    return this.http.post<RegistroRespuesta>(`${this.apiUrl}/registro`, datos);
  }

  cerrarSesion(): void {
    this.sesionActual = null;
    try {
      sessionStorage.removeItem(this.CLAVE);
    } catch {
    }
  }

  estaAutenticado(): boolean {
    if (!this.sesionActual) return false;

    if (this.sesionActual.expiraEn * 1000 <= Date.now()) {
      this.cerrarSesion();
      return false;
    }
    return true;
  }

  token(): string | null {
    return this.estaAutenticado() ? this.sesionActual!.token : null;
  }

  rol(): Rol | null {
    return this.sesionActual?.rol ?? null;
  }

  nombre(): string {
    return this.sesionActual?.nombre ?? '';
  }

  esAdmin(): boolean {
    return this.rol() === 'ADMINISTRADOR';
  }

  tieneRol(...roles: Rol[]): boolean {
    const rol = this.rol();
    return rol !== null && roles.includes(rol);
  }

  etiquetaUsuario(): string {
    const rol = this.rol();
    if (!rol) return '';
    const etiqueta = rol === 'ADMINISTRADOR' ? 'Administrador' : 'Empleado';
    return this.nombre() ? `${this.nombre()} · ${etiqueta}` : etiqueta;
  }

  private guardarSesion(sesion: Sesion): void {
    this.sesionActual = sesion;
    try {
      sessionStorage.setItem(this.CLAVE, JSON.stringify(sesion));
    } catch {
    }
  }

  private leerSesion(): Sesion | null {
    try {
      const guardada = sessionStorage.getItem(this.CLAVE);
      return guardada ? (JSON.parse(guardada) as Sesion) : null;
    } catch {
      return null;
    }
  }
}
