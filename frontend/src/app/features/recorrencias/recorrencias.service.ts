import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export type TipoRecorrencia = 'DESPESA' | 'RECEITA';

export interface Recorrencia {
  id: string;
  tipo: TipoRecorrencia;
  descricao: string;
  categoria: string;
  valor: number;
  diaVencimento: number;
  dataInicio: string;
  dataFim: string | null;
  ativa: boolean;
}

export interface RecorrenciaRequest {
  tipo: TipoRecorrencia;
  descricao: string;
  categoria: string;
  valor: number;
  diaVencimento: number;
  dataInicio: string;
  dataFim?: string | null;
}

@Injectable({ providedIn: 'root' })
export class RecorrenciasService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/recorrencias`;

  listar(tipo?: TipoRecorrencia): Observable<Recorrencia[]> {
    let params = new HttpParams();
    if (tipo) params = params.set('tipo', tipo);
    return this.http.get<Recorrencia[]>(this.apiUrl, { params });
  }

  criar(payload: RecorrenciaRequest): Observable<Recorrencia> {
    return this.http.post<Recorrencia>(this.apiUrl, payload);
  }

  atualizar(id: string, payload: RecorrenciaRequest): Observable<Recorrencia> {
    return this.http.put<Recorrencia>(`${this.apiUrl}/${id}`, payload);
  }

  alternarStatus(id: string, ativa: boolean): Observable<Recorrencia> {
    return this.http.patch<Recorrencia>(`${this.apiUrl}/${id}/status`, {}, {
      params: new HttpParams().set('ativa', String(ativa))
    });
  }

  excluir(id: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}