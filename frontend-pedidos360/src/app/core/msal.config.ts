import { InteractionType, IPublicClientApplication, LogLevel, PublicClientApplication } from '@azure/msal-browser';
import { MsalGuardConfiguration, MsalInterceptorConfiguration } from '@azure/msal-angular';
import { environment } from '../../environments/environment';

export const loginScopes = ['openid', 'profile', 'email'];

export function msalInstanceFactory(): IPublicClientApplication {
  return new PublicClientApplication({
    auth: {
      clientId: environment.azure.clientId,
      authority: `https://login.microsoftonline.com/${environment.azure.tenantId}`,
      redirectUri: `${window.location.origin}/auth/callback`,
      postLogoutRedirectUri: `${window.location.origin}/login`,
    },
    cache: { cacheLocation: 'sessionStorage' },
    system: {
      loggerOptions: { logLevel: LogLevel.Warning, piiLoggingEnabled: false },
    },
  });
}

export function msalGuardConfigFactory(): MsalGuardConfiguration {
  return { interactionType: InteractionType.Redirect, authRequest: { scopes: loginScopes } };
}

/** El interceptor adjunta el access token del API solo a las llamadas /api/* del gateway. */
export function msalInterceptorConfigFactory(): MsalInterceptorConfiguration {
  const base = environment.apiBaseUrl || window.location.origin;
  const protectedResourceMap = new Map<string, string[]>();
  if (environment.authProvider === 'azure') {
    protectedResourceMap.set(`${base}/api/*`, [environment.azure.apiScope]);
  }
  return { interactionType: InteractionType.Redirect, protectedResourceMap };
}
