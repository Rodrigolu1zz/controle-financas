import { environment } from '../../../environments/environment';
import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

export type TipoMovimentacao = 'ENTRADA' | 'SAIDA';

export interface Movimentacao {
  id: string;
  contaId: string;
  tipo: TipoMovimentacao;
  valor: number;
  data: string;
  descricao: string | null;
  origem: string;
  transferenciaId: string | null;
}

export interface CriarMovimentacaoRequest {
  contaId: string;
  tipo: TipoMovimentacao;
  valor: number;
  data?: string;
  descricao?: string;
}

@Injectable({ providedIn: 'root' })
export class MovimentacoesService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/movimentacoes`;

  listar(filtros?: {
    contaId?: string;
    tipo?: TipoMovimentacao | '';
    dataInicio?: string;
    dataFim?: string;
  }): Observable<Movimentacao[]> {
    let params = new HttpParams();
    if (filtros?.contaId) params = params.set('contaId', filtros.contaId);
    if (filtros?.tipo) params = params.set('tipo', filtros.tipo);
    if (filtros?.dataInicio) params = params.set('dataInicio', filtros.dataInicio);
    if (filtros?.dataFim) params = params.set('dataFim', filtros.dataFim);
    return this.http.get<Movimentacao[]>(this.apiUrl, { params });
  }

  registrarAvulsa(payload: CriarMovimentacaoRequest): Observable<Movimentacao> {
    return this.http.post<Movimentacao>(this.apiUrl, payload);
  }

  estornar(id: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}