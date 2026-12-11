import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';
import { Role } from './core/models';

interface NavItem { label: string; path: string; roles: Role[]; }

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    @if (auth.isAuthenticated()) {
      <header class="topbar">
        <strong class="brand">Pedidos360</strong>
        <nav>
          @for (item of visibleNav(); track item.path) {
            <a [routerLink]="item.path" routerLinkActive="active">{{ item.label }}</a>
          }
        </nav>
        <div class="user">
          <span>{{ auth.name() }} <small>({{ auth.primaryRole() ?? 'sin rol' }})</small></span>
          <button class="button secondary small" (click)="auth.logout()">Salir</button>
        </div>
      </header>
    }
    <main class="main"><router-outlet /></main>
  `,
  styles: `
    .topbar { display: flex; align-items: center; gap: 24px; padding: 12px 24px; background: #fff; border-bottom: 1px solid var(--line); flex-wrap: wrap; }
    .brand { color: var(--brand); font-size: 18px; }
    nav { display: flex; gap: 6px; flex: 1; flex-wrap: wrap; }
    nav a { padding: 7px 12px; border-radius: 8px; color: #344054; text-decoration: none; font-weight: 600; font-size: 14px; }
    nav a.active { background: #fff7ed; color: var(--brand-dark); }
    .user { display: flex; align-items: center; gap: 12px; font-size: 14px; }
    .user small { color: var(--muted); }
    .main { max-width: 1180px; margin: 0 auto; padding: 24px; }
  `,
})
export class AppComponent {
  protected readonly auth = inject(AuthService);
  private readonly nav: NavItem[] = [
    { label: 'Inicio', path: '/dashboard', roles: ['Admin', 'Operador', 'Cliente', 'Auditor'] },
    { label: 'Pedidos', path: '/orders', roles: ['Admin', 'Operador', 'Cliente'] },
    { label: 'Catálogo', path: '/catalog', roles: ['Admin', 'Operador'] },
    { label: 'Reportes', path: '/reports', roles: ['Admin'] },
    { label: 'Auditoría', path: '/audit', roles: ['Admin', 'Auditor'] },
  ];
  protected visibleNav() { return this.nav.filter(n => this.auth.hasAnyRole(n.roles)); }
}
