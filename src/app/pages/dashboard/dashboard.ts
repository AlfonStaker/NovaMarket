import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth';
import { DashboardService, Dashboard as DashboardData } from '../../services/dashboard';
import { VentaService, Venta } from '../../services/venta';


@Component({
  imports: [RouterLink],
  selector: 'app-dashboard',
  styleUrl: './dashboard.scss',
  templateUrl: './dashboard.html',
})
export class Dashboard implements OnInit {

  datos: DashboardData = {
    productos: 0,
    stockBajo: 0,
    ventasHoy: 0,
    ventasMes: 0
  };

  ventasRecientes: Venta[] = [];

  constructor(
    private router: Router,
    public auth: AuthService,
    private dashboardService: DashboardService,
    private ventaService: VentaService,
    private cdr: ChangeDetectorRef,
  ) {}

  ngOnInit() {
    this.dashboardService.obtenerDashboard().subscribe({
      next: (data) => {
  console.log('Datos recibidos:', data);
  this.datos = data;
  this.cdr.detectChanges();
},
      error: (error) => {
        console.error('Error al obtener datos del Dashboard:', error);
      }
    });

    this.ventaService.listarVentas().subscribe({
      next: (data) => {
        this.ventasRecientes = data.slice(-5).reverse();
        this.cdr.detectChanges();
      },
      error: (error) => {
        console.error('Error al obtener ventas recientes:', error);
      }
    });
  }

  cerrarSesion() {
    this.auth.cerrarSesion();
    this.router.navigate(['/login']);
  }
}