import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export type StatusOrcamento = 'OK' | 'ATENCAO' | 'ESTOURADO';

export interface OrcamentoAcompanhamento {
  id: string;
  categoria: string;
  valorLimite: number;
  valorGasto: number;
  valorDisponivel: number;
  percentual: number;
  status: StatusOrcamento;
}

@Injectable({ providedIn: 'root' })
export class OrcamentosService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/orcamentos`;

  acompanhar(ano?: number, mes?: number): Observable<OrcamentoAcompanhamento[]> {
    let params = new HttpParams();
    if (ano) params = params.set('ano', String(ano));
    if (mes) params = params.set('mes', String(mes));
    return this.http.get<OrcamentoAcompanhamento[]>(`${this.apiUrl}/acompanhamento`, { params });
  }

  salvar(categoria: string, valorLimite: number): Observable<OrcamentoAcompanhamento> {
    return this.http.post<OrcamentoAcompanhamento>(this.apiUrl, { categoria, valorLimite });
  }

  excluir(id: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}