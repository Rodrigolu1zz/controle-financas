import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

export const jwtInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const token = authService.getToken();

  const ehRotaAuth = req.url.includes('/api/v1/auth/');
  const requisicao = token && !ehRotaAuth
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  return next(requisicao).pipe(
    catchError((err: HttpErrorResponse) => {
      if (err.status === 401 && !ehRotaAuth) {
        authService.sair();
      }
      return throwError(() => err);
    })
  );
};