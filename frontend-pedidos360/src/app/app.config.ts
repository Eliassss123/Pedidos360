import { ApplicationConfig, inject, provideAppInitializer } from '@angular/core';
import { HTTP_INTERCEPTORS, provideHttpClient, withInterceptors, withInterceptorsFromDi } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import {
  MSAL_GUARD_CONFIG, MSAL_INSTANCE, MSAL_INTERCEPTOR_CONFIG,
  MsalBroadcastService, MsalInterceptor, MsalService,
} from '@azure/msal-angular';
import { firstValueFrom } from 'rxjs';
import { AuthService } from './core/auth.service';
import { cognitoInterceptor } from './core/cognito.interceptor';
import { CognitoService } from './core/cognito.service';
import { environment } from '../environments/environment';
import { msalGuardConfigFactory, msalInstanceFactory, msalInterceptorConfigFactory } from './core/msal.config';
import { routes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [
    provideRouter(routes),
    provideHttpClient(withInterceptors([cognitoInterceptor]), withInterceptorsFromDi()),
    { provide: HTTP_INTERCEPTORS, useClass: MsalInterceptor, multi: true },
    { provide: MSAL_INSTANCE, useFactory: msalInstanceFactory },
    { provide: MSAL_GUARD_CONFIG, useFactory: msalGuardConfigFactory },
    { provide: MSAL_INTERCEPTOR_CONFIG, useFactory: msalInterceptorConfigFactory },
    MsalService,
    MsalBroadcastService,
    provideAppInitializer(async () => {
      const msal = inject(MsalService);
      const auth = inject(AuthService);
      const cognito = inject(CognitoService);
      if (environment.authProvider === 'cognito') {
        await cognito.handleRedirect();
      } else {
        await firstValueFrom(msal.initialize());
        await firstValueFrom(msal.handleRedirectObservable());
      }
      await auth.refresh();
    }),
  ],
};
