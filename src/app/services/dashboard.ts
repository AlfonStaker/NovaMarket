import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_BASE } from './api';

export interface Dashboard {
  productos: number;
  stockBajo: number;
  ventasHoy: number;
  ventasMes: number;
}

@Injectable({
  providedIn: 'root'
})
export class DashboardService {

  private apiUrl = `${API_BASE}/dashboard`;

  constructor(private http: HttpClient) {}

  obtenerDashboard(): Observable<Dashboard> {
    return this.http.get<Dashboard>(this.apiUrl);
  }
}
