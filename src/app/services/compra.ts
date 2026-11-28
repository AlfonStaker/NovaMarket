import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE } from './auth';
import { API_BASE } from './api';

export type EstadoCompra = 'PENDIENTE' | 'PAGADA';

export interface Compra {
  id: number;
  proveedorId: number;
  proveedorNombre: string;
  productoId: number;
  productoNombre: string;
  cantidad: number;
  costoUnitario: number;
  total: number;
  pagado: number;
  saldo: number;
  estado: EstadoCompra;
  comprobante: string | null;
  observacion: string | null;
  fecha: string;
}

export interface SolicitudCompra {
  proveedorId: number;
  productoId?: number;
  cantidad?: number;
  costoUnitario?: number;
  comprobante: string;
  observacion: string;
  fecha: string;
}

@Injectable({
  providedIn: 'root'
})
export class CompraService {

  private apiUrl = `${API_BASE}/compras`;

  constructor(private http: HttpClient) {}

  listarCompras(): Observable<Compra[]> {
    return this.http.get<Compra[]>(this.apiUrl);
  }

  agregarCompra(compra: SolicitudCompra): Observable<Compra> {
    return this.http.post<Compra>(this.apiUrl, compra);
  }

  actualizarCompra(id: number, compra: SolicitudCompra): Observable<Compra> {
    return this.http.put<Compra>(`${this.apiUrl}/${id}`, compra);
  }

  eliminarCompra(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
