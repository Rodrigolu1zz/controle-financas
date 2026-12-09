import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Transferencia {
  id: string;
  contaOrigemId: string;
  contaDestinoId: string;
  valor: number;
  data: string;
  descricao: string | null;
}

export interface CriarTransferenciaRequest {
  contaOrigemId: string;
  contaDestinoId: string;
  valor: number;
  data?: string;
  descricao?: string;
}

@Injectable({ providedIn: 'root' })
export class TransferenciasService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = 'http://localhost:8080/api/v1/transferencias';

  listar(): Observable<Transferencia[]> {
    return this.http.get<Transferencia[]>(this.apiUrl);
  }

  executar(payload: CriarTransferenciaRequest): Observable<Transferencia> {
    return this.http.post<Transferencia>(this.apiUrl, payload);
  }

  estornar(id: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}