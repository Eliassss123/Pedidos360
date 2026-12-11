import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CatalogApi, errorMessage, OrdersApi } from '../../core/api';
import { AuthService } from '../../core/auth.service';
import { Order, OrderStatus, Product, STATUS_LABEL } from '../../core/models';
import { StatusBadgeComponent } from '../../shared/status-badge.component';

interface Line { productId: number | null; quantity: number; }

@Component({
  selector: 'app-orders',
  imports: [FormsModule, DatePipe, CurrencyPipe, StatusBadgeComponent],
  template: `
    <div class="page">
      <div class="page-head">
        <div><h2>Pedidos</h2>
          <p class="muted">{{ isStaff() ? 'Todos los pedidos' : 'Tus pedidos' }}</p></div>
        <div class="row">
          <label>Estado
            <select [(ngModel)]="statusFilter" (ngModelChange)="load()">
              <option value="">Todos</option>
              @for (s of statuses; track s) { <option [value]="s">{{ label(s) }}</option> }
            </select>
          </label>
          <button class="button secondary" (click)="load()">Actualizar</button>
        </div>
      </div>

      <div class="cols">
        <section class="card table-wrap">
          <table>
            <thead><tr><th>#</th><th>Cliente</th><th>Estado</th><th>Total</th><th>Creado</th></tr></thead>
            <tbody>
              @for (o of orders(); track o.id) {
                <tr class="clickable" [class.selected]="selected()?.id === o.id" (click)="selected.set(o)">
                  <td>{{ o.id }}</td><td>{{ o.customerEmail }}</td>
                  <td><app-status-badge [status]="o.status" /></td>
                  <td>{{ o.total | currency: 'CLP':'symbol-narrow':'1.0-0' }}</td>
                  <td>{{ o.createdAt | date: 'short' }}</td>
                </tr>
              } @empty { <tr><td colspan="5" class="muted">Sin pedidos.</td></tr> }
            </tbody>
          </table>
        </section>

        <aside class="page">
          @if (selected(); as o) {
            <section class="card">
              <h3>Pedido #{{ o.id }} <app-status-badge [status]="o.status" /></h3>
              <ul>
                @for (i of o.items; track i.productId) {
                  <li>{{ i.quantity }} × {{ i.productName }} — {{ i.unitPrice | currency: 'CLP':'symbol-narrow':'1.0-0' }}</li>
                }
              </ul>
              <p><strong>Total: {{ o.total | currency: 'CLP':'symbol-narrow':'1.0-0' }}</strong></p>
              @if (o.deliveredAt) { <p class="muted">Entregado: {{ o.deliveredAt | date: 'short' }}</p> }
              <div class="row">
                @for (next of allowed(o); track next) {
                  <button class="button small" [class.danger]="next === 'CANCELADO'" [disabled]="busy()"
                          (click)="change(o, next)">{{ next === 'CANCELADO' ? 'Cancelar' : '→ ' + label(next) }}</button>
                }
              </div>
            </section>
          }

          <section class="card">
            <h3>Nuevo pedido</h3>
            <form class="form" (ngSubmit)="create()">
              @if (isStaff()) {
                <label>Email del cliente (opcional)
                  <input type="email" name="email" [(ngModel)]="customerEmail" placeholder="cliente@correo.cl"></label>
              }
              @for (line of lines; track $index) {
                <div class="row">
                  <label>Producto
                    <select [name]="'p' + $index" [(ngModel)]="line.productId">
                      <option [ngValue]="null">Selecciona…</option>
                      @for (p of products(); track p.id) {
                        <option [ngValue]="p.id">{{ p.name }} (stock {{ p.stock }})</option>
                      }
                    </select></label>
                  <label>Cant.
                    <input type="number" min="1" [name]="'q' + $index" [(ngModel)]="line.quantity"></label>
                </div>
              }
              <div class="row">
                <button type="button" class="button secondary small" (click)="lines.push({ productId: null, quantity: 1 })">+ Línea</button>
                <button class="button" [disabled]="busy()">Crear pedido</button>
              </div>
            </form>
          </section>
          @if (message()) { <p class="feedback" [class.error]="isError()" [class.success]="!isError()">{{ message() }}</p> }
        </aside>
      </div>
    </div>
  `,
})
export class OrdersComponent implements OnInit {
  private readonly api = inject(OrdersApi);
  private readonly catalog = inject(CatalogApi);
  protected readonly auth = inject(AuthService);

  protected readonly statuses = Object.keys(STATUS_LABEL) as OrderStatus[];
  protected readonly orders = signal<Order[]>([]);
  protected readonly products = signal<Product[]>([]);
  protected readonly selected = signal<Order | null>(null);
  protected readonly busy = signal(false);
  protected readonly message = signal('');
  protected readonly isError = signal(false);
  protected readonly isStaff = computed(() => this.auth.hasAnyRole(['Admin', 'Operador']));

  protected statusFilter = '';
  protected customerEmail = '';
  protected lines: Line[] = [{ productId: null, quantity: 1 }];

  ngOnInit(): void {
    this.load();
    this.catalog.list().subscribe({
      next: ps => this.products.set(ps.filter(p => p.active)),
      error: e => this.fail(e),
    });
  }

  protected label(s: OrderStatus) { return STATUS_LABEL[s]; }

  /** Cliente solo puede cancelar su pedido recién creado; el backend lo valida de nuevo. */
  protected allowed(o: Order): OrderStatus[] {
    if (this.isStaff()) { return o.allowedNextStatuses; }
    return o.status === 'CREADO' ? o.allowedNextStatuses.filter(s => s === 'CANCELADO') : [];
  }

  load(): void {
    this.api.list({ status: this.statusFilter || undefined }).subscribe({
      next: os => {
        this.orders.set(os);
        const current = this.selected();
        this.selected.set(current ? os.find(o => o.id === current.id) ?? null : null);
      },
      error: e => this.fail(e),
    });
  }

  protected change(order: Order, status: OrderStatus): void {
    this.busy.set(true);
    this.api.changeStatus(order.id, status).subscribe({
      next: updated => { this.busy.set(false); this.ok(`Pedido #${updated.id} ahora ${this.label(updated.status)}.`); this.selected.set(updated); this.load(); },
      error: e => { this.busy.set(false); this.fail(e); },
    });
  }

  protected create(): void {
    const items = this.lines.filter(l => l.productId !== null && l.quantity > 0)
      .map(l => ({ productId: l.productId as number, quantity: l.quantity }));
    if (items.length === 0) { this.isError.set(true); this.message.set('Agrega al menos un producto.'); return; }
    this.busy.set(true);
    this.api.create({ customerEmail: this.customerEmail || undefined, items }).subscribe({
      next: o => {
        this.busy.set(false); this.ok(`Pedido #${o.id} creado.`);
        this.lines = [{ productId: null, quantity: 1 }]; this.customerEmail = '';
        this.selected.set(o); this.load();
      },
      error: e => { this.busy.set(false); this.fail(e); },
    });
  }

  private ok(text: string) { this.isError.set(false); this.message.set(text); }
  private fail(e: unknown) { this.isError.set(true); this.message.set(errorMessage(e)); }
}
