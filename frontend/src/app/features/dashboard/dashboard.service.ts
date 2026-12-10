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

@Injectable({ providedIn: 'root' })
export class DashboardService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/dashboard/resumo`;

  obterResumo(meses = 6): Observable<DashboardResumo> {
    return this.http.get<DashboardResumo>(`${this.apiUrl}?meses=${meses}`);
  }
}