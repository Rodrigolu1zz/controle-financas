import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Conta } from './conta.model';

export type TipoMovimentacaoCofrinho = 'DEPOSITO' | 'RESGATE' | 'RENDIMENTO';

export interface Cofrinho {
  id: string;
  contaId: string;
  nome: string;
  saldoAtual: number;
  metaValor: number | null;
  dataMeta: string | null;
  percentualMeta: number;
  ativo: boolean;
}

export interface MovimentacaoCofrinho {
  id: string;
  cofrinhoId: string;
  tipo: TipoMovimentacaoCofrinho;
  valor: number;
  data: string;
  observacao: string | null;
}

export interface ContaDetalhe {
  conta: Conta;
  cofrinhos: Cofrinho[];
}

export interface CofrinhoRequest {
  nome: string;
  metaValor?: number | null;
  dataMeta?: string | null;
}

export interface MovimentacaoCofrinhoRequest {
  tipo: TipoMovimentacaoCofrinho;
  valor: number;
  data?: string;
  observacao?: string;
}

@Injectable({ providedIn: 'root' })
export class CofrinhosService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = environment.apiUrl;

  obterDetalheConta(contaId: string): Observable<ContaDetalhe> {
    return this.http.get<ContaDetalhe>(`${this.apiUrl}/contas/${contaId}/cofrinhos`);
  }

  criar(contaId: string, payload: CofrinhoRequest): Observable<Cofrinho> {
    return this.http.post<Cofrinho>(`${this.apiUrl}/contas/${contaId}/cofrinhos`, payload);
  }

  atualizar(cofrinhoId: string, payload: CofrinhoRequest): Observable<Cofrinho> {
    return this.http.put<Cofrinho>(`${this.apiUrl}/cofrinhos/${cofrinhoId}`, payload);
  }

  movimentar(cofrinhoId: string, payload: MovimentacaoCofrinhoRequest): Observable<Cofrinho> {
    return this.http.post<Cofrinho>(`${this.apiUrl}/cofrinhos/${cofrinhoId}/movimentacoes`, payload);
  }

  listarHistorico(cofrinhoId: string): Observable<MovimentacaoCofrinho[]> {
    return this.http.get<MovimentacaoCofrinho[]>(`${this.apiUrl}/cofrinhos/${cofrinhoId}/movimentacoes`);
  }

  estornarMovimentacao(cofrinhoId: string, movId: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/cofrinhos/${cofrinhoId}/movimentacoes/${movId}`);
  }

  encerrar(cofrinhoId: string): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/cofrinhos/${cofrinhoId}/encerrar`, {});
  }
}