import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { errorMessage, OrdersApi, ReportApi } from '../../core/api';
import { AuthService } from '../../core/auth.service';
import { Kpis, Order } from '../../core/models';
import { StatusBadgeComponent } from '../../shared/status-badge.component';

@Component({
  selector: 'app-dashboard',
  imports: [RouterLink, CurrencyPipe, DatePipe, DecimalPipe, StatusBadgeComponent],
  template: `
    <div class="page">
      <div><h2>Hola, {{ auth.name() }}</h2>
        <p class="muted">Rol: {{ auth.primaryRole() ?? 'sin rol asignado' }}</p></div>

      @if (!auth.primaryRole()) {
        <p class="feedback error">Tu cuenta no tiene un App Role asignado en Azure AD. Pide al administrador que te asigne uno.</p>
      }
      @if (error()) { <p class="feedback error">{{ error() }}</p> }

      @if (role() === 'Admin' && kpis(); as k) {
        <div class="kpis">
          <div class="card kpi"><span>Pedidos 24 h</span><strong>{{ k.orders }}</strong></div>
          <div class="card kpi"><span>Ventas</span><strong>{{ k.sales | currency: 'CLP':'symbol-narrow':'1.0-0' }}</strong></div>
          <div class="card kpi"><span>Clientes distintos</span><strong>{{ customers() }}</strong></div>
          <div class="card kpi"><span>Entrega media</span>
            <strong>{{ k.avgLeadTimeMinutes === null ? '—' : (k.avgLeadTimeMinutes | number: '1.0-0') + ' min' }}</strong></div>
        </div>
      }
      @if (role() === 'Operador') {
        <div class="kpis">
          <div class="card kpi"><span>Por aceptar</span><strong>{{ pending() }}</strong></div>
          <div class="card kpi"><span>En curso</span><strong>{{ inProgress() }}</strong></div>
        </div>
      }
      @if (role() === 'Auditor') {
        <section class="card"><p>Puedes consultar la línea de tiempo de eventos en <a routerLink="/audit">Auditoría</a>.</p></section>
      }
      @if (role() === 'Admin' || role() === 'Operador' || role() === 'Cliente') {
        <section class="card table-wrap">
          <h3>{{ role() === 'Cliente' ? 'Tus últimos pedidos' : 'Últimos pedidos' }}</h3>
          <table>
            <thead><tr><th>#</th><th>Estado</th><th>Total</th><th>Fecha</th></tr></thead>
            <tbody>
              @for (o of latest(); track o.id) {
                <tr><td>{{ o.id }}</td><td><app-status-badge [status]="o.status" /></td>
                  <td>{{ o.total | currency: 'CLP':'symbol-narrow':'1.0-0' }}</td><td>{{ o.createdAt | date: 'short' }}</td></tr>
              } @empty { <tr><td colspan="4" class="muted">Sin pedidos.</td></tr> }
            </tbody>
          </table>
          <p><a routerLink="/orders">Ir a pedidos →</a></p>
        </section>
      }
    </div>
  `,
})
export class DashboardComponent implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly orders = inject(OrdersApi);
  private readonly reports = inject(ReportApi);
  protected readonly kpis = signal<Kpis | null>(null);
  protected readonly all = signal<Order[]>([]);
  protected readonly error = signal('');
  protected readonly role = computed(() => this.auth.primaryRole());
  protected readonly latest = computed(() => this.all().slice(0, 5));
  protected readonly customers = computed(() => new Set(this.all().map(o => o.customerEmail)).size);
  protected readonly pending = computed(() => this.all().filter(o => o.status === 'CREADO').length);
  protected readonly inProgress = computed(() =>
    this.all().filter(o => ['ACEPTADO', 'EN_PREPARACION', 'DESPACHADO'].includes(o.status)).length);

  ngOnInit(): void {
    const role = this.role();
    if (role === 'Admin' || role === 'Operador' || role === 'Cliente') {
      this.orders.list({}).subscribe({ next: o => this.all.set(o), error: e => this.error.set(errorMessage(e)) });
    }
    if (role === 'Admin') {
      this.reports.kpis('last24h').subscribe({ next: k => this.kpis.set(k), error: e => this.error.set(errorMessage(e)) });
    }
  }
}
