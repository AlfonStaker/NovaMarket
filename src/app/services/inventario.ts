import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE } from './api';

export interface Movimiento {
  id: number;
  productoId: number;
  productoNombre: string;
  tipo: string;
  cantidad: number;
  motivo: string;
  fecha: string;
}

export interface SolicitudMovimiento {
  productoId: number;
  tipo: string;
  cantidad: number;
  motivo: string;
}

@Injectable({
  providedIn: 'root'
})
export class InventarioService {

  private apiUrl = `${API_BASE}/inventario`;

  constructor(private http: HttpClient) {}

  listarMovimientos(): Observable<Movimiento[]> {
    return this.http.get<Movimiento[]>(this.apiUrl);
  }

  registrarMovimiento(movimiento: SolicitudMovimiento): Observable<Movimiento> {
    return this.http.post<Movimiento>(this.apiUrl, movimiento);
  }

  actualizarMovimiento(id: number, movimiento: SolicitudMovimiento): Observable<Movimiento> {
    return this.http.put<Movimiento>(`${this.apiUrl}/${id}`, movimiento);
  }

  eliminarMovimiento(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
