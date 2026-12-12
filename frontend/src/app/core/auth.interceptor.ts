import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/** Agrega "Authorization: Bearer <token>" a cada llamada al API y cierra la sesión si el token ya no vale. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const token = auth.token;
  const esLogin = req.url.endsWith('/auth/login');
  const esLogout = req.url.endsWith('/auth/logout');
  const conToken = token && !esLogin ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;

  return next(conToken).pipe(
    catchError((err: HttpErrorResponse) => {
      if (err.status === 401 && !esLogin && !esLogout) {
        auth.cerrarSesion('expirada');
      }
      return throwError(() => err);
    })
  );
};
