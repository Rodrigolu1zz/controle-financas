import { environment } from '../../../environments/environment';
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Conta } from '../contas/conta.model';

export interface PontoMensal {
  label: string;
  saldo: number;
  entradas: number;
  saidas: number;
}

export interface CategoriaResumo {
  categoria: string;
  total: number;
  percentual: number;
}

export interface MovimentacaoRecente {
  id: string;
  contaNome: string;
  tipo: 'ENTRADA' | 'SAIDA';
  origem: string;
  descricao: string;
  valor: number;
  data: string;
}

export interface DashboardResumo {
  saldoGeral: number;
  entradasMes: number;
  saidasMes: number;
  resultadoMes: number;
  contas: Conta[];
  evolucaoMensal: PontoMensal[];
  gastosPorCategoria: CategoriaResumo[];
  ultimasMovimentacoes: MovimentacaoRecente[];
}

export interface MesPrevisao {
  label: string;
  receitasPendentes: number;
  despesasAvulsasPendentes: number;
  faturasPendentes: number;
  saldoPrevisto: number;
}

export interface DashboardPrevisao {
  saldoAtual: number;
  saldoPrevistoFimMes: number;
  meses: MesPrevisao[];
}

export interface DashboardInsight {
  tipo: 'POSITIVO' | 'ATENCAO' | 'ALERTA' | 'INFO';
  titulo: string;
  descricao: string;
}

@Injectable({ providedIn: 'root' })
export class DashboardService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/dashboard`;

  obterResumo(meses = 6): Observable<DashboardResumo> {
    return this.http.get<DashboardResumo>(`${this.baseUrl}/resumo?meses=${meses}`);
  }

  obterPrevisao(meses = 3): Observable<DashboardPrevisao> {
    return this.http.get<DashboardPrevisao>(`${this.baseUrl}/previsao?meses=${meses}`);
  }

  obterInsights(): Observable<DashboardInsight[]> {
    return this.http.get<DashboardInsight[]>(`${this.baseUrl}/insights`);
  }
}