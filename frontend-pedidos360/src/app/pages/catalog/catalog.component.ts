import { CurrencyPipe } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CatalogApi, errorMessage } from '../../core/api';
import { AuthService } from '../../core/auth.service';
import { Product, ProductRequest } from '../../core/models';

const EMPTY: ProductRequest = { sku: '', name: '', description: '', price: 0, stock: 0, active: true };

@Component({
  selector: 'app-catalog',
  imports: [FormsModule, CurrencyPipe],
  template: `
    <div class="page">
      <div class="page-head"><div><h2>Catálogo</h2>
        <p class="muted">{{ isAdmin() ? 'Puedes crear y editar productos.' : 'Solo lectura.' }}</p></div></div>
      <div class="cols">
        <section class="card table-wrap">
          <table>
            <thead><tr><th>SKU</th><th>Producto</th><th>Precio</th><th>Stock</th><th>Activo</th>@if (isAdmin()) { <th></th> }</tr></thead>
            <tbody>
              @for (p of products(); track p.id) {
                <tr>
                  <td>{{ p.sku }}</td><td>{{ p.name }}</td>
                  <td>{{ p.price | currency: 'CLP':'symbol-narrow':'1.0-0' }}</td>
                  <td>{{ p.stock }}</td><td>{{ p.active ? 'Sí' : 'No' }}</td>
                  @if (isAdmin()) {
                    <td class="row">
                      <button class="button secondary small" (click)="edit(p)">Editar</button>
                      @if (p.active) { <button class="button danger small" (click)="deactivate(p)">Desactivar</button> }
                    </td>
                  }
                </tr>
              } @empty { <tr><td colspan="6" class="muted">Sin productos.</td></tr> }
            </tbody>
          </table>
        </section>
        @if (isAdmin()) {
          <section class="card">
            <h3>{{ editingId() ? 'Editar producto' : 'Nuevo producto' }}</h3>
            <form class="form" (ngSubmit)="save()">
              <label>SKU <input name="sku" [(ngModel)]="form.sku" required maxlength="40"></label>
              <label>Nombre <input name="name" [(ngModel)]="form.name" required maxlength="120"></label>
              <label>Descripción <input name="description" [(ngModel)]="form.description" maxlength="400"></label>
              <div class="row">
                <label>Precio <input type="number" name="price" min="0.01" step="0.01" [(ngModel)]="form.price"></label>
                <label>Stock <input type="number" name="stock" min="0" [(ngModel)]="form.stock"></label>
              </div>
              <label><span><input type="checkbox" name="active" [(ngModel)]="form.active" style="width:auto"> Activo</span></label>
              <div class="row">
                <button class="button">Guardar</button>
                @if (editingId()) { <button type="button" class="button secondary" (click)="reset()">Cancelar</button> }
              </div>
            </form>
            @if (message()) { <p class="feedback" [class.error]="isError()" [class.success]="!isError()">{{ message() }}</p> }
          </section>
        }
      </div>
    </div>
  `,
})
export class CatalogComponent implements OnInit {
  private readonly api = inject(CatalogApi);
  private readonly auth = inject(AuthService);
  protected readonly products = signal<Product[]>([]);
  protected readonly editingId = signal<number | null>(null);
  protected readonly message = signal('');
  protected readonly isError = signal(false);
  protected readonly isAdmin = computed(() => this.auth.hasAnyRole(['Admin']));
  protected form: ProductRequest = { ...EMPTY };

  ngOnInit(): void { this.load(); }

  private load(): void {
    this.api.list().subscribe({ next: p => this.products.set(p), error: e => this.fail(e) });
  }

  protected edit(p: Product): void {
    this.editingId.set(p.id);
    this.form = { sku: p.sku, name: p.name, description: p.description, price: p.price, stock: p.stock, active: p.active };
  }

  protected reset(): void { this.editingId.set(null); this.form = { ...EMPTY }; }

  protected save(): void {
    const id = this.editingId();
    const call = id ? this.api.update(id, this.form) : this.api.create(this.form);
    call.subscribe({
      next: () => { this.ok('Producto guardado.'); this.reset(); this.load(); },
      error: e => this.fail(e),
    });
  }

  protected deactivate(p: Product): void {
    this.api.deactivate(p.id).subscribe({
      next: () => { this.ok(`${p.name} desactivado.`); this.load(); },
      error: e => this.fail(e),
    });
  }

  private ok(t: string) { this.isError.set(false); this.message.set(t); }
  private fail(e: unknown) { this.isError.set(true); this.message.set(errorMessage(e)); }
}
