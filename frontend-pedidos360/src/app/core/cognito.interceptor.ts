import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { environment } from '../../environments/environment';
import { CognitoService } from './cognito.service';

/** Adjunta el token de Cognito solo a las llamadas /api/* (con Azure AD lo hace MsalInterceptor). */
export const cognitoInterceptor: HttpInterceptorFn = (req, next) => {
  if (environment.authProvider !== 'cognito' || !req.url.startsWith(`${environment.apiBaseUrl}/api/`)) {
    return next(req);
  }
  return from(inject(CognitoService).token()).pipe(
    switchMap(token => next(token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req)),
  );
};
