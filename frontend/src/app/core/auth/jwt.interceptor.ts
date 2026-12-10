import { HttpErrorResponse, HttpInterceptorFn, HttpResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, tap, throwError } from 'rxjs';
import { AuthService } from './auth.service';
import { SaldoSyncService } from '../saldo/saldo-sync.service';

export const jwtInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const saldoSync = inject(SaldoSyncService);
  const token = authService.getToken();

  const ehRotaPublicaAuth =
    req.url.includes('/api/v1/auth/login') ||
    req.url.includes('/api/v1/auth/registrar');

  const requisicao = token && !ehRotaPublicaAuth
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  const ehMutacaoFinanceira =
    ['POST', 'PUT', 'PATCH', 'DELETE'].includes(req.method) &&
    !req.url.includes('/api/v1/auth/');

  return next(requisicao).pipe(
    tap((event) => {
      if (ehMutacaoFinanceira && event instanceof HttpResponse) {
        saldoSync.notificarMudanca();
      }
    }),
    catchError((err: HttpErrorResponse) => {
      if (err.status === 401 && !ehRotaPublicaAuth) {
        authService.sair();
      }
      return throwError(() => err);
    })
  );
};
