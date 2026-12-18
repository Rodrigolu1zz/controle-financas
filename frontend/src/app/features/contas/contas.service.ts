import { environment } from '../../../environments/environment';
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Conta, ContasResumo, CriarContaRequest } from './conta.model';

@Injectable({ providedIn: 'root' })
export class ContasService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/contas`;

  listarComSaldos(): Observable<ContasResumo> {
    return this.http.get<ContasResumo>(this.apiUrl);
  }

  criar(payload: CriarContaRequest): Observable<Conta> {
    return this.http.post<Conta>(this.apiUrl, payload);
  }

  atualizar(id: string, payload: CriarContaRequest): Observable<Conta> {
    return this.http.put<Conta>(`${this.apiUrl}/${id}`, payload);
  }

  arquivar(id: string): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/${id}/arquivar`, {});
  }
}