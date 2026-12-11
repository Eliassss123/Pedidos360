import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Role } from './models';
import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.isAuthenticated() ? true : inject(Router).createUrlTree(['/login']);
};

/** Las rutas declaran los roles permitidos en `data: { roles: [...] }`. */
export const roleGuard: CanActivateFn = route => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.isAuthenticated()) {
    return router.createUrlTree(['/login']);
  }
  const allowed = (route.data['roles'] ?? []) as Role[];
  return allowed.length === 0 || auth.hasAnyRole(allowed) ? true : router.createUrlTree(['/dashboard']);
};
