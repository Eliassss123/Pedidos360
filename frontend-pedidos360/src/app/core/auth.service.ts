import { Injectable, computed, inject, signal } from '@angular/core';
import { MsalService } from '@azure/msal-angular';
import { AccountInfo } from '@azure/msal-browser';
import { environment } from '../../environments/environment';
import { CognitoService } from './cognito.service';
import { Role } from './models';
import { loginScopes } from './msal.config';

const ROLE_ORDER: Role[] = ['Admin', 'Operador', 'Auditor', 'Cliente'];

interface SessionUser { name: string; email: string; roles: string[]; }

/** Sesión del usuario. El proveedor (Azure AD o Cognito) se elige en `environment.authProvider`. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly msal = inject(MsalService);
  private readonly cognito = inject(CognitoService);
  private readonly user = signal<SessionUser | null>(null);

  readonly isAuthenticated = computed(() => this.user() !== null);
  readonly name = computed(() => this.user()?.name ?? '');
  readonly email = computed(() => (this.user()?.email ?? '').toLowerCase());
  readonly roles = computed<Role[]>(() => ROLE_ORDER.filter(r => this.user()?.roles.includes(r)));
  /** Rol de mayor privilegio; define la vista inicial del dashboard. */
  readonly primaryRole = computed<Role | null>(() => this.roles()[0] ?? null);

  /** Se llama al arrancar y después de cada redirect del proveedor de identidad. */
  async refresh(): Promise<void> {
    this.user.set(environment.authProvider === 'cognito' ? await this.cognitoUser() : await this.azureUser());
  }

  private async cognitoUser(): Promise<SessionUser | null> {
    const claims = await this.cognito.claims();
    if (!claims) { return null; }
    const email = claims.email ?? '';
    return { name: claims.name ?? email, email, roles: claims['cognito:groups'] ?? [] };
  }

  private async azureUser(): Promise<SessionUser | null> {
    const accounts = this.msal.instance.getAllAccounts();
    const active = this.msal.instance.getActiveAccount() ?? accounts[0] ?? null;
    if (!active) { return null; }
    this.msal.instance.setActiveAccount(active);
    const idClaims = active.idTokenClaims as { roles?: string[] } | undefined;
    return {
      name: active.name ?? active.username,
      email: active.username,
      roles: [...await this.loadApiRoles(active), ...(idClaims?.roles ?? [])],
    };
  }

  /**
   * Los App Roles se asignan en el registro "pedidos360-api", así que Azure AD los emite en el
   * access token del API (el mismo que valida el backend), no en el ID token del frontend.
   */
  private async loadApiRoles(account: AccountInfo): Promise<string[]> {
    try {
      const result = await this.msal.instance.acquireTokenSilent({ account, scopes: [environment.azure.apiScope] });
      const payload = result.accessToken.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
      const bytes = Uint8Array.from(atob(payload), c => c.charCodeAt(0));
      const claims = JSON.parse(new TextDecoder().decode(bytes)) as { roles?: string[] };
      return claims.roles ?? [];
    } catch {
      return [];
    }
  }

  hasAnyRole(allowed: readonly Role[]): boolean {
    return this.roles().some(r => allowed.includes(r));
  }

  login(): void {
    if (environment.authProvider === 'cognito') {
      void this.cognito.login();
    } else {
      this.msal.loginRedirect({ scopes: [...loginScopes, environment.azure.apiScope] });
    }
  }

  logout(): void {
    if (environment.authProvider === 'cognito') {
      this.cognito.logout();
    } else {
      this.msal.logoutRedirect({ account: this.msal.instance.getActiveAccount() ?? undefined });
    }
  }
}
