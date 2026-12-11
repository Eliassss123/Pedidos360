export type Role = 'Admin' | 'Operador' | 'Cliente' | 'Auditor';

export type OrderStatus = 'CREADO' | 'ACEPTADO' | 'EN_PREPARACION' | 'DESPACHADO' | 'ENTREGADO' | 'CANCELADO';

export interface OrderItem { productId: number; productName: string; quantity: number; unitPrice: number; }

export interface Order {
  id: number;
  customerEmail: string;
  status: OrderStatus;
  total: number;
  items: OrderItem[];
  allowedNextStatuses: OrderStatus[];
  createdAt: string;
  updatedAt: string;
  deliveredAt: string | null;
}

export interface CreateOrderRequest {
  customerEmail?: string;
  items: { productId: number; quantity: number }[];
}

export interface Product {
  id: number; sku: string; name: string; description: string | null;
  price: number; stock: number; active: boolean; updatedAt: string;
}

export interface ProductRequest {
  sku: string; name: string; description: string | null; price: number; stock: number; active: boolean;
}

export interface HourlySales { hour: string; orders: number; sales: number; }

export interface Kpis {
  range: string; from: string; to: string;
  orders: number; activeOrders: number; delivered: number; cancelled: number;
  sales: number; avgLeadTimeMinutes: number | null;
  ordersByStatus: Record<string, number>;
  salesByHour: HourlySales[];
}

export interface TopProduct { productId: number; name: string; quantity: number; revenue: number; }

export interface AuditEntry {
  id: number; eventId: string; entityType: string; entityId: string; action: string;
  actor: string; actorRole: string; origin: string; detail: string; occurredAt: string;
}

export const STATUS_LABEL: Record<OrderStatus, string> = {
  CREADO: 'Creado', ACEPTADO: 'Aceptado', EN_PREPARACION: 'En preparación',
  DESPACHADO: 'Despachado', ENTREGADO: 'Entregado', CANCELADO: 'Cancelado',
};
