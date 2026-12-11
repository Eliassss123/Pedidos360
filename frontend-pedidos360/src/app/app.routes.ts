import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/guards';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  { path: 'login', loadComponent: () => import('./pages/login/login.component').then(m => m.LoginComponent) },
  { path: 'auth/callback', loadComponent: () => import('./pages/login/callback.component').then(m => m.CallbackComponent) },
  { path: 'dashboard', canActivate: [authGuard], loadComponent: () => import('./pages/dashboard/dashboard.component').then(m => m.DashboardComponent) },
  {
    path: 'orders', canActivate: [roleGuard], data: { roles: ['Admin', 'Operador', 'Cliente'] },
    loadComponent: () => import('./pages/orders/orders.component').then(m => m.OrdersComponent),
  },
  {
    path: 'catalog', canActivate: [roleGuard], data: { roles: ['Admin', 'Operador'] },
    loadComponent: () => import('./pages/catalog/catalog.component').then(m => m.CatalogComponent),
  },
  {
    path: 'reports', canActivate: [roleGuard], data: { roles: ['Admin'] },
    loadComponent: () => import('./pages/reports/reports.component').then(m => m.ReportsComponent),
  },
  {
    path: 'audit', canActivate: [roleGuard], data: { roles: ['Admin', 'Auditor'] },
    loadComponent: () => import('./pages/audit/audit.component').then(m => m.AuditComponent),
  },
  { path: '**', redirectTo: 'dashboard' },
];
