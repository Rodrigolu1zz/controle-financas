import { environment } from '../../../environments/environment';
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { StatusLancamento } from '../despesas/despesas.service';
import { LiquidacaoPayload } from '../../shared/components/modal-liquidacao/modal-liquidacao.component';

export interface Receita {
  id: string;
  descricao: string;
  categoria: string;
  valorPrevisto: number;
  valorRecebido: number;
  valorRestante: number;
  dataPrevista: string;
  status: StatusLancamento;
}

export interface CriarReceitaRequest {
  descricao: string;
  categoria: string;
  valorPrevisto: number;
  dataPrevista?: string;
  contaIdRecebimentoImediato?: string;
}

@Injectable({ providedIn: 'root' })
export class ReceitasService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/receitas`;

  listar(): Observable<Receita[]> {
    return this.http.get<Receita[]>(this.apiUrl);
  }

  criar(payload: CriarReceitaRequest): Observable<Receita> {
    return this.http.post<Receita>(this.apiUrl, payload);
  }

  registrarRecebimento(id: string, payload: LiquidacaoPayload): Observable<Receita> {
    return this.http.post<Receita>(`${this.apiUrl}/${id}/recebimentos`, payload);
  }

  cancelar(id: string): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/${id}/cancelar`, {});
  }
}