
import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE } from './auth';

export type MetodoPago = 'YAPE' | 'PLIN' | 'TARJETA';

export interface Pago {
  id: number;
  compraId: number;
  proveedorNombre: string;
  productoNombre: string;
  comprobante: string | null;
  monto: number;
  metodo: MetodoPago;
  referencia: string | null;
  fecha: string;
}

export interface SolicitudPago {
  compraId: number;
  monto: number;
  metodo: MetodoPago;
  referencia: string;
  fecha: string;
}

@Injectable({
  providedIn: 'root'
})
export class PagoService {

  private apiUrl = `${API_BASE}/pagos`;

  constructor(private http: HttpClient) {}

  listarPagos(): Observable<Pago[]> {
    return this.http.get<Pago[]>(this.apiUrl);
  }

  agregarPago(pago: SolicitudPago): Observable<Pago> {
    return this.http.post<Pago>(this.apiUrl, pago);
  }

  actualizarPago(id: number, pago: SolicitudPago): Observable<Pago> {
    return this.http.put<Pago>(`${this.apiUrl}/${id}`, pago);
  }

  eliminarPago(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
