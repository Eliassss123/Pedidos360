import { Injectable } from '@angular/core';
import { environment } from '../../environments/environment';

export interface IdClaims {
  email?: string;
  name?: string;
  exp: number;
  'cognito:groups'?: string[];
}

const TOKENS = 'p360.tokens';
const PENDING = 'p360.login';

function base64Url(bytes: Uint8Array): string {
  return btoa(String.fromCharCode(...bytes)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

function decode(token: string): IdClaims {
  const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
  const bytes = Uint8Array.from(atob(payload), c => c.charCodeAt(0));
  return JSON.parse(new TextDecoder().decode(bytes)) as IdClaims;
}

/** Login con Amazon Cognito: OAuth2 authorization code + PKCE contra la página de login de Cognito. */
@Injectable({ providedIn: 'root' })
export class CognitoService {
  private readonly cfg = environment.cognito;
  private readonly redirectUri = `${window.location.origin}/auth/callback`;
  private refreshing: Promise<string | null> | null = null;

  async login(): Promise<void> {
    const verifier = base64Url(crypto.getRandomValues(new Uint8Array(48)));
    const state = base64Url(crypto.getRandomValues(new Uint8Array(16)));
    const hash = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier));
    sessionStorage.setItem(PENDING, JSON.stringify({ verifier, state }));
    const query = new URLSearchParams({
      response_type: 'code', client_id: this.cfg.clientId, redirect_uri: this.redirectUri,
      scope: 'openid email profile', state,
      code_challenge: base64Url(new Uint8Array(hash)), code_challenge_method: 'S256',
    });
    window.location.assign(`${this.cfg.domain}/oauth2/authorize?${query}`);
  }

  /** Se llama al arrancar: si venimos del login, canjea el code por tokens. */
  async handleRedirect(): Promise<void> {
    if (window.location.pathname !== '/auth/callback') { return; }
    const query = new URLSearchParams(window.location.search);
    const pending = JSON.parse(sessionStorage.getItem(PENDING) ?? 'null') as { verifier: string; state: string } | null;
    sessionStorage.removeItem(PENDING);
    const code = query.get('code');
    window.history.replaceState(null, '', '/auth/callback');
    if (!code || !pending || pending.state !== query.get('state')) { return; }
    await this.requestTokens({
      grant_type: 'authorization_code', code, redirect_uri: this.redirectUri, code_verifier: pending.verifier,
    });
  }

  /** ID token vigente (aud = client id, trae email y grupos); se renueva si está por vencer. */
  async token(): Promise<string | null> {
    const stored = this.stored();
    if (!stored) { return null; }
    if (decode(stored.id).exp * 1000 - Date.now() > 60_000) { return stored.id; }
    this.refreshing ??= this.requestTokens({ grant_type: 'refresh_token', refresh_token: stored.refresh })
      .finally(() => { this.refreshing = null; });
    return this.refreshing;
  }

  async claims(): Promise<IdClaims | null> {
    const token = await this.token();
    return token ? decode(token) : null;
  }

  logout(): void {
    sessionStorage.removeItem(TOKENS);
    const query = new URLSearchParams({ client_id: this.cfg.clientId, logout_uri: `${window.location.origin}/login` });
    window.location.assign(`${this.cfg.domain}/logout?${query}`);
  }

  private stored(): { id: string; refresh: string } | null {
    return JSON.parse(sessionStorage.getItem(TOKENS) ?? 'null');
  }

  private async requestTokens(body: Record<string, string>): Promise<string | null> {
    try {
      const response = await fetch(`${this.cfg.domain}/oauth2/token`, {
        method: 'POST', body: new URLSearchParams({ client_id: this.cfg.clientId, ...body }),
      });
      if (!response.ok) { throw new Error(`Cognito respondió ${response.status}`); }
      const json = await response.json() as { id_token: string; refresh_token?: string };
      const refresh = json.refresh_token ?? this.stored()?.refresh ?? '';
      sessionStorage.setItem(TOKENS, JSON.stringify({ id: json.id_token, refresh }));
      return json.id_token;
    } catch (error) {
      console.error('No se pudo obtener el token de Cognito', error);
      sessionStorage.removeItem(TOKENS);
      return null;
    }
  }
}
