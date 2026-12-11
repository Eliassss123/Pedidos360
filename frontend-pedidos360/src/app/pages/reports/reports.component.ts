import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { errorMessage, ReportApi } from '../../core/api';
import { Kpis, STATUS_LABEL, OrderStatus, TopProduct } from '../../core/models';

@Component({
  selector: 'app-reports',
  imports: [FormsModule, CurrencyPipe, DatePipe, DecimalPipe],
  template: `
    <div class="page">
      <div class="page-head">
        <div><h2>Reportes</h2><p class="muted">Calculados desde los eventos de Kafka (orders.events). Se refresca solo cada 15 s.</p></div>
        <label>Rango
          <select [(ngModel)]="range" (ngModelChange)="load()">
            <option value="last24h">Últimas 24 h</option><option value="last7d">Últimos 7 días</option><option value="last30d">Últimos 30 días</option>
          </select></label>
      </div>
      @if (error()) { <p class="feedback error">{{ error() }}</p> }
      @if (kpis(); as k) {
        <div class="kpis">
          <div class="card kpi"><span>Pedidos</span><strong>{{ k.orders }}</strong></div>
          <div class="card kpi"><span>Activos</span><strong>{{ k.activeOrders }}</strong></div>
          <div class="card kpi"><span>Entregados</span><strong>{{ k.delivered }}</strong></div>
          <div class="card kpi"><span>Cancelados</span><strong>{{ k.cancelled }}</strong></div>
          <div class="card kpi"><span>Ventas</span><strong>{{ k.sales | currency: 'CLP':'symbol-narrow':'1.0-0' }}</strong></div>
          <div class="card kpi"><span>Tiempo medio de entrega</span>
            <strong>{{ k.avgLeadTimeMinutes === null ? '—' : (k.avgLeadTimeMinutes | number: '1.0-0') + ' min' }}</strong></div>
        </div>
        <div class="cols">
          <section class="card">
            <h3>Ventas por hora</h3>
            @if (k.salesByHour.length === 0) { <p class="muted">Sin datos en el rango.</p> }
            <div class="bars">
              @for (h of k.salesByHour; track h.hour) {
                <div class="bar-col" [title]="(h.hour | date: 'short') + ' — ' + h.orders + ' pedidos'">
                  <div class="bar" [style.height.%]="pct(h.sales, maxSales(k))"></div>
                  <small>{{ h.hour | date: 'HH' }}</small>
                </div>
              }
            </div>
          </section>
          <section class="card">
            <h3>Pedidos por estado</h3>
            @for (s of statusEntries(k); track s[0]) {
              <div class="hbar"><span>{{ s[0] }}</span><div><i [style.width.%]="pct(s[1], k.orders)"></i></div><b>{{ s[1] }}</b></div>
            }
          </section>
        </div>
      }
      <section class="card table-wrap">
        <h3>Productos más vendidos</h3>
        <table>
          <thead><tr><th>Producto</th><th>Unidades</th><th>Ingresos</th></tr></thead>
          <tbody>
            @for (p of top(); track p.productId) {
              <tr><td>{{ p.name }}</td><td>{{ p.quantity }}</td><td>{{ p.revenue | currency: 'CLP':'symbol-narrow':'1.0-0' }}</td></tr>
            } @empty { <tr><td colspan="3" class="muted">Sin datos.</td></tr> }
          </tbody>
        </table>
      </section>
    </div>
  `,
  styles: `
    .bars { display: flex; align-items: end; gap: 4px; height: 180px; }
    .bar-col { flex: 1; display: flex; flex-direction: column; justify-content: end; height: 100%; align-items: center; min-width: 8px; }
    .bar { width: 100%; min-height: 2px; background: var(--brand); border-radius: 4px 4px 0 0; }
    .hbar { display: grid; grid-template-columns: 120px 1fr 32px; gap: 8px; align-items: center; margin-bottom: 8px; font-size: 13px; }
    .hbar div { height: 10px; background: #eef1f5; border-radius: 6px; overflow: hidden; }
    .hbar i { display: block; height: 100%; background: var(--brand); }
  `,
})
export class ReportsComponent implements OnInit, OnDestroy {
  private readonly api = inject(ReportApi);
  protected readonly kpis = signal<Kpis | null>(null);
  protected readonly top = signal<TopProduct[]>([]);
  protected readonly error = signal('');
  protected range = 'last24h';
  private timer?: ReturnType<typeof setInterval>;

  ngOnInit(): void { this.load(); this.timer = setInterval(() => this.load(), 15000); }
  ngOnDestroy(): void { clearInterval(this.timer); }

  load(): void {
    this.api.kpis(this.range).subscribe({
      next: k => { this.kpis.set(k); this.error.set(''); },
      error: e => this.error.set(errorMessage(e)),
    });
    this.api.topProducts(this.range).subscribe({ next: t => this.top.set(t), error: e => this.error.set(errorMessage(e)) });
  }

  protected maxSales(k: Kpis): number { return Math.max(1, ...k.salesByHour.map(h => h.sales)); }
  protected pct(value: number, max: number): number { return max > 0 ? Math.round((value / max) * 100) : 0; }
  protected statusEntries(k: Kpis): [string, number][] {
    return Object.entries(k.ordersByStatus).map(([s, n]) => [STATUS_LABEL[s as OrderStatus] ?? s, n]);
  }
}
