/**
 * Desarrollo local: las llamadas /api/* pasan por proxy.conf.json hacia los microservicios.
 * Reemplaza los valores <...> con los de tu App Registration de Azure AD (ver docs/azure-ad.md).
 */
export const environment = {
  production: false,
  /** URL base del API Gateway (sin /api). Vacío = mismo origen (proxy de desarrollo). */
  apiBaseUrl: '',
  /** Proveedor de login: 'cognito' (AWS) o 'azure' (Azure AD). */
  authProvider: 'cognito' as 'cognito' | 'azure',
  cognito: {
    domain: 'https://pedidos360-430279002283.auth.us-east-1.amazoncognito.com',
    clientId: '5iqui7ptajdkvkq0k216k2i36n',
  },
  azure: {
    clientId: '<FRONTEND_CLIENT_ID>',
    tenantId: '<TENANT_ID>',
    /** Scope del API expuesto en Azure AD: api://<API_CLIENT_ID>/access_as_user */
    apiScope: 'api://<API_CLIENT_ID>/access_as_user',
  },
};
