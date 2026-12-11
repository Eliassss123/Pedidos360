import { DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuditApi, errorMessage } from '../../core/api';
import { AuditEntry } from '../../core/models';

@Component({
  selector: 'app-audit',
  imports: [FormsModule, DatePipe],
  template: `
    <div class="page">
      <div class="page-head"><div><h2>Auditoría</h2>
        <p class="muted">Línea de tiempo consumida desde Kafka (audit.timeline). Solo lectura.</p></div></div>
      <section class="card">
        <form class="row" (ngSubmit)="search()">
          <label>Usuario <input name="user" [(ngModel)]="user"></label>
          <label>Acción <input name="action" [(ngModel)]="action" placeholder="ORDER_ACEPTADO"></label>
          <label>Entidad
            <select name="entityType" [(ngModel)]="entityType">
              <option value="">Todas</option><option value="ORDER">Pedido</option><option value="PRODUCT">Producto</option>
            </select></label>
          <label>ID entidad <input name="entityId" [(ngModel)]="entityId"></label>
          <button class="button">Buscar</button>
        </form>
      </section>
      @if (error()) { <p class="feedback error">{{ error() }}</p> }
      <section class="card table-wrap">
        <table>
          <thead><tr><th>Fecha</th><th>Entidad</th><th>Acción</th><th>Actor</th><th>Rol</th><th>Origen</th><th>Detalle</th></tr></thead>
          <tbody>
            @for (e of entries(); track e.id) {
              <tr>
                <td>{{ e.occurredAt | date: 'short' }}</td><td>{{ e.entityType }} {{ e.entityId }}</td>
                <td>{{ e.action }}</td><td>{{ e.actor }}</td><td>{{ e.actorRole }}</td><td>{{ e.origin }}</td><td>{{ e.detail }}</td>
              </tr>
            } @empty { <tr><td colspan="7" class="muted">Sin eventos.</td></tr> }
          </tbody>
        </table>
      </section>
    </div>
  `,
})
export class AuditComponent implements OnInit {
  private readonly api = inject(AuditApi);
  protected readonly entries = signal<AuditEntry[]>([]);
  protected readonly error = signal('');
  protected user = ''; protected action = ''; protected entityType = ''; protected entityId = '';

  ngOnInit(): void { this.search(); }

  search(): void {
    this.api.events({ user: this.user || undefined, action: this.action || undefined,
      entityType: this.entityType || undefined, entityId: this.entityId || undefined }).subscribe({
      next: e => { this.entries.set(e); this.error.set(''); },
      error: e => this.error.set(errorMessage(e)),
    });
  }
}
