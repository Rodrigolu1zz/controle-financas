import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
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
}

@Injectable({ providedIn: 'root' })
export class DespesasService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = 'http://localhost:8080/api/v1/despesas';

  listar(): Observable<Despesa[]> {
    return this.http.get<Despesa[]>(this.apiUrl);
  }

  criar(payload: CriarDespesaRequest): Observable<Despesa> {
    return this.http.post<Despesa>(this.apiUrl, payload);
  }

  registrarPagamento(id: string, payload: LiquidacaoPayload): Observable<Despesa> {
    return this.http.post<Despesa>(`${this.apiUrl}/${id}/pagamentos`, payload);
  }

  cancelar(id: string): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/${id}/cancelar`, {});
  }
}