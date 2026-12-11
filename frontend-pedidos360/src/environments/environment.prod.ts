/** Producción en AWS: API Gateway sirve el frontend y valida el JWT de /api/*. */
export const environment = {
  production: true,
  // Vacío = mismo origen: API Gateway sirve el frontend y las rutas /api/*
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
    apiScope: 'api://<API_CLIENT_ID>/access_as_user',
  },
};
