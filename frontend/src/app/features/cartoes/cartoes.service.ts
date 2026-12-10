import { environment } from '../../../environments/environment';
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { LiquidacaoPayload } from '../../shared/components/modal-liquidacao/modal-liquidacao.component';
import { Movimentacao } from '../extrato/movimentacoes.service';

export type StatusFatura = 'ABERTA' | 'FECHADA' | 'PARCIAL' | 'PAGA';

export interface Cartao {
  id: string;
  nome: string;
  limiteTotal: number;
  limiteUsado: number;
  limiteDisponivel: number;
  diaFechamento: number;
  diaVencimento: number;
}

export interface CriarCartaoRequest {
  nome: string;
  limiteTotal: number;
  diaFechamento: number;
  diaVencimento: number;
}

export interface CompraCartaoRequest {
  descricao: string;
  categoria: string;
  valorTotal: number;
  totalParcelas: number;
  dataCompra?: string;
}

export interface ItemFatura {
  id: string;
  descricao: string;
  categoria: string;
  valor: number;
  parcelaAtual: number | null;
  totalParcelas: number | null;
  dataVencimento: string;
}

export interface Fatura {
  id: string;
  cartaoId: string;
  mesReferencia: number;
  anoReferencia: number;
  dataFechamento: string;
  dataVencimento: string;
  status: StatusFatura;
  valorTotal: number;
  valorPago: number;
  valorRestante: number;
  itens: ItemFatura[];
  pagamentos: Movimentacao[];
}

@Injectable({ providedIn: 'root' })
export class CartoesService {
  private readonly http = inject(HttpClient);
  private readonly apiBase = environment.apiUrl;

  listarCartoes(): Observable<Cartao[]> {
    return this.http.get<Cartao[]>(`${this.apiBase}/cartoes`);
  }

  criarCartao(payload: CriarCartaoRequest): Observable<Cartao> {
    return this.http.post<Cartao>(`${this.apiBase}/cartoes`, payload);
  }

  lancarCompra(cartaoId: string, payload: CompraCartaoRequest): Observable<ItemFatura[]> {
    return this.http.post<ItemFatura[]>(`${this.apiBase}/cartoes/${cartaoId}/compras`, payload);
  }

  listarFaturas(cartaoId: string): Observable<Fatura[]> {
    return this.http.get<Fatura[]>(`${this.apiBase}/cartoes/${cartaoId}/faturas`);
  }

  detalharFatura(faturaId: string): Observable<Fatura> {
    return this.http.get<Fatura>(`${this.apiBase}/faturas/${faturaId}`);
  }

  pagarFatura(faturaId: string, payload: LiquidacaoPayload): Observable<Fatura> {
    return this.http.post<Fatura>(`${this.apiBase}/faturas/${faturaId}/pagamentos`, payload);
  }
}