import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth.service';

/** Destino del redirect de Azure AD. El token ya fue procesado en el initializer; solo se enruta. */
@Component({
  selector: 'app-callback',
  template: `<p class="muted">Completando inicio de sesión…</p>`,
})
export class CallbackComponent {
  constructor() {
    const auth = inject(AuthService);
    inject(Router).navigateByUrl(auth.isAuthenticated() ? '/dashboard' : '/login');
  }
}
