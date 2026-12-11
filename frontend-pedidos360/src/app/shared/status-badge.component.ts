import { Component, input } from '@angular/core';
import { OrderStatus, STATUS_LABEL } from '../core/models';

@Component({
  selector: 'app-status-badge',
  template: `<span class="badge" [class]="status()">{{ label() }}</span>`,
})
export class StatusBadgeComponent {
  readonly status = input.required<OrderStatus>();
  protected label() { return STATUS_LABEL[this.status()] ?? this.status(); }
}
