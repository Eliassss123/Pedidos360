import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { environment } from "../../../environments/environment";

@Component({
  selector: 'app-login',
  template: `
    <section class="card box">
      <h2>Pedidos360</h2>
      <p class="muted">{{ cognito ? "Inicia sesión con tu cuenta de Pedidos360." : "Inicia sesión con tu cuenta institucional (Microsoft Entra ID / Azure AD)." }}</p>
      <button class="button" (click)="auth.login()">{{ cognito ? "Iniciar sesión" : "Iniciar sesión con Microsoft" }}</button>
    </section>
  `,
  styles: `.box { max-width: 420px; margin: 80px auto; display: grid; gap: 14px; text-align: center; }`,
})
export class LoginComponent {
  protected readonly auth = inject(AuthService);
  protected readonly cognito = environment.authProvider === "cognito";
  constructor() {
    if (this.auth.isAuthenticated()) {
      inject(Router).navigateByUrl('/dashboard');
    }
  }
}
