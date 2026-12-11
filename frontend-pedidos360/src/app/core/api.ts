import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuditEntry, CreateOrderRequest, Kpis, Order, Product, ProductRequest, TopProduct } from './models';

function params(values: Record<string, string | number | null | undefined>): HttpParams {
  let p = new HttpParams();
  for (const [k, v] of Object.entries(values)) {
    if (v !== null && v !== undefined && v !== '') {
      p = p.set(k, String(v));
    }
  }
  return p;
}

@Injectable({ providedIn: 'root' })
export class OrdersApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiBaseUrl}/api/orders`;

  list(filters: { status?: string; from?: string; to?: string }): Observable<Order[]> {
    return this.http.get<Order[]>(this.base, { params: params(filters) });
  }
  create(request: CreateOrderRequest): Observable<Order> {
    return this.http.post<Order>(this.base, request);
  }
  changeStatus(id: number, status: string): Observable<Order> {
    return this.http.put<Order>(`${this.base}/${id}/status`, { status });
  }
}

@Injectable({ providedIn: 'root' })
export class CatalogApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiBaseUrl}/api/catalog/products`;

  list(): Observable<Product[]> { return this.http.get<Product[]>(this.base); }
  create(body: ProductRequest): Observable<Product> { return this.http.post<Product>(this.base, body); }
  update(id: number, body: ProductRequest): Observable<Product> { return this.http.put<Product>(`${this.base}/${id}`, body); }
  deactivate(id: number): Observable<void> { return this.http.delete<void>(`${this.base}/${id}`); }
}

@Injectable({ providedIn: 'root' })
export class ReportApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiBaseUrl}/api/report`;

  kpis(range: string): Observable<Kpis> { return this.http.get<Kpis>(`${this.base}/kpis`, { params: params({ range }) }); }
  topProducts(range: string, limit = 10): Observable<TopProduct[]> {
    return this.http.get<TopProduct[]>(`${this.base}/top-products`, { params: params({ range, limit }) });
  }
}

@Injectable({ providedIn: 'root' })
export class AuditApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiBaseUrl}/api/audit`;

  events(filters: Record<string, string | undefined>): Observable<AuditEntry[]> {
    return this.http.get<AuditEntry[]>(`${this.base}/events`, { params: params(filters) });
  }
  timeline(orderId: string): Observable<AuditEntry[]> {
    return this.http.get<AuditEntry[]>(`${this.base}/orders/${encodeURIComponent(orderId)}/timeline`);
  }
}

export function errorMessage(error: unknown): string {
  const e = error as { error?: { detail?: string; title?: string }; status?: number; message?: string };
  if (e?.status === 403) { return 'No tienes permiso para esta acción.'; }
  if (e?.status === 401) { return 'Tu sesión expiró. Vuelve a iniciar sesión.'; }
  return e?.error?.detail ?? e?.error?.title ?? e?.message ?? 'Error inesperado.';
}
