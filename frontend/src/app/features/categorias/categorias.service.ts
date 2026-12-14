import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

export type TipoCategoria = 'DESPESA' | 'RECEITA';

export interface Categoria {
  id: string;
  nome: string;
  tipo: TipoCategoria;
  criadoEm: string;
}

export interface CriarCategoriaRequest {
  nome: string;
  tipo: TipoCategoria;
}

@Injectable({ providedIn: 'root' })
export class CategoriasService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/categorias`;

  listar(tipo?: TipoCategoria): Observable<Categoria[]> {
    let params = new HttpParams();
    if (tipo) {
      params = params.set('tipo', tipo);
    }
    return this.http.get<Categoria[]>(this.apiUrl, { params });
  }

  criar(payload: CriarCategoriaRequest): Observable<Categoria> {
    return this.http.post<Categoria>(this.apiUrl, payload);
  }

  excluir(id: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}