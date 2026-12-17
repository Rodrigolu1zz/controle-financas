import { environment } from '../../../environments/environment';
import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { LiquidacaoPayload } from '../../shared/components/modal-liquidacao/modal-liquidacao.component';

export type StatusLancamento = 'PENDENTE' | 'PARCIAL' | 'CONCLUIDA' | 'CANCELADA';

export interface Despesa {
  id: string;
  descricao: string;
  categoria: string;
  valorTotal: number;
  valorPago: number;
  valorRestante: number;
  dataVencimento: string;
  status: StatusLancamento;
}

export interface CriarDespesaRequest {
  descricao: string;
  categoria: string;
  valorTotal: number;
  dataVencimento?: string;
  contaIdPagamentoImediato?: string;
  recorrente?: boolean;
  dataFimRecorrencia?: string;
}

export interface FiltrosDespesa {
  ano?: number;
  mes?: number;
  categoria?: string;
}

@Injectable({ providedIn: 'root' })
export class DespesasService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/despesas`;

  listar(filtros?: FiltrosDespesa): Observable<Despesa[]> {
    let params = new HttpParams();
    if (filtros?.ano) params = params.set('ano', String(filtros.ano));
    if (filtros?.mes) params = params.set('mes', String(filtros.mes));
    if (filtros?.categoria) params = params.set('categoria', filtros.categoria);
    return this.http.get<Despesa[]>(this.apiUrl, { params });
  }

  criar(payload: CriarDespesaRequest): Observable<Despesa> {
    return this.http.post<Despesa>(this.apiUrl, payload);
  }

  atualizar(id: string, payload: CriarDespesaRequest): Observable<Despesa> {
    return this.http.put<Despesa>(`${this.apiUrl}/${id}`, payload);
  }

  registrarPagamento(id: string, payload: LiquidacaoPayload): Observable<Despesa> {
    return this.http.post<Despesa>(`${this.apiUrl}/${id}/pagamentos`, payload);
  }

  cancelar(id: string): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/${id}/cancelar`, {});
  }
}