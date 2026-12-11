# Configurar Azure AD (Entra ID)

Necesitas un tenant donde puedas registrar aplicaciones. Dos registros: uno para la API y otro para el frontend.

1. **App Registration "pedidos360-api"**
   - Authentication → no requiere redirect URI.
   - Manifest: `"requestedAccessTokenVersion": 2` (en `api.requestedAccessTokenVersion`), para que el issuer sea `https://login.microsoftonline.com/<TENANT_ID>/v2.0`.
   - Expose an API: Application ID URI `api://<API_CLIENT_ID>` y un scope `access_as_user`.
   - App roles: crea `Admin`, `Operador`, `Cliente` y `Auditor` (Allowed member types: Users/Groups, value igual al nombre).
2. **App Registration "pedidos360-frontend"**
   - Platform: Single-page application, redirect URI `http://localhost:4200/auth/callback` (y la URL pública cuando despliegues).
   - API permissions: añade el scope `access_as_user` de pedidos360-api y concede consentimiento.
3. **Asignar roles**: Enterprise applications → pedidos360-api → Users and groups → asigna un rol a cada usuario de prueba.
4. **Configurar el proyecto**
   - Backend: `OIDC_ISSUER_URI=https://login.microsoftonline.com/<TENANT_ID>/v2.0` y `OIDC_AUDIENCES=<API_CLIENT_ID>,api://<API_CLIENT_ID>` (en tokens v2 el `aud` es el GUID del API, no `api://...`).
   - Frontend: `src/environments/environment*.ts` con `clientId` (frontend), `tenantId` y `apiScope`.

Si el login funciona pero el backend responde 401, revisa en jwt.ms que el access token tenga `aud = <API_CLIENT_ID>` (GUID), `iss = https://login.microsoftonline.com/<TENANT_ID>/v2.0` y `ver = 2.0`; si responde 403, al usuario le falta el App Role (el claim `roles`).

Los roles se asignan en `pedidos360-api`, así que llegan en el **access token** del API (claim `roles`), no en el ID token del frontend. El frontend los lee de ese access token (`AuthService.loadApiRoles`); no hace falta duplicar los App Roles en `pedidos360-frontend`.
