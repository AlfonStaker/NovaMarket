import { Routes } from '@angular/router';
import { Login } from './pages/login/login';
import { Registro } from './pages/registro/registro';
import { Dashboard } from './pages/dashboard/dashboard';
import { Productos } from './pages/productos/productos';
import { Categorias } from './pages/categorias/categorias';
import { Proveedores } from './pages/proveedores/proveedores';
import { Inventario } from './pages/inventario/inventario';
import { Ventas } from './pages/ventas/ventas';
import { Usuarios } from './pages/usuarios/usuarios';
import { Compras } from './pages/compras/compras';
import { authGuard, rolGuard } from './guards/auth.guard';

export const routes: Routes = [
  { path: '', redirectTo: 'login', pathMatch: 'full' },
  { path: 'login', component: Login },
  { path: 'registro', component: Registro },

  { path: 'dashboard', component: Dashboard, canActivate: [authGuard] },
  { path: 'productos', component: Productos, canActivate: [authGuard] },
  { path: 'categorias', component: Categorias, canActivate: [authGuard] },
  { path: 'inventario', component: Inventario, canActivate: [authGuard] },
  { path: 'ventas', component: Ventas, canActivate: [authGuard] },

  { path: 'proveedores', component: Proveedores, canActivate: [rolGuard('ADMINISTRADOR')] },
  { path: 'usuarios', component: Usuarios, canActivate: [rolGuard('ADMINISTRADOR')] },
  { path: 'compras', component: Compras, canActivate: [rolGuard('ADMINISTRADOR')] },

  { path: '**', redirectTo: 'login' }
];