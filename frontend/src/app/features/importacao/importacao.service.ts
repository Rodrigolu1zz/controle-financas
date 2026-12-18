import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { TipoMovimentacao } from '../extrato/movimentacoes.service';

export interface CategoriaSimples {
  id: string;
  nome: string;
  tipo: 'DESPESA' | 'RECEITA';
}

export interface ImportacaoPreviewItem {
  hashExterno: string;
  data: string;
  descricao: string;
  valor: number;
  tipo: TipoMovimentacao;
  categoriaSugerida: string;
  duplicado: boolean;
}

export interface ImportacaoPreviewResponse {
  formato: string;
  bancoDetectado: string | null;
  agenciaDetectada: string | null;
  contaDetectada: string | null;
  contaSugeridaId: string | null;
  totalItens: number;
  totalDuplicados: number;
  itens: ImportacaoPreviewItem[];
}

export interface ImportacaoConfirmarItemRequest {
  hashExterno: string;
  data: string;
  descricao: string;
  valor: number;
  tipo: TipoMovimentacao;
  categoria: string;
  salvarRegra: boolean;
}

export interface ImportacaoConfirmarRequest {
  contaId: string;
  itens: ImportacaoConfirmarItemRequest[];
}

export interface ImportacaoResultadoResponse {
  importados: number;
  ignoradosDuplicados: number;
  regrasAprendidas: number;
}

@Injectable({ providedIn: 'root' })
export class ImportacaoService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/importacoes`;

  gerarPreview(arquivo: File, contaId?: string): Observable<ImportacaoPreviewResponse> {
    const form = new FormData();
    form.append('arquivo', arquivo);
    if (contaId) {
      form.append('contaId', contaId);
    }
    return this.http.post<ImportacaoPreviewResponse>(`${this.apiUrl}/preview`, form);
  }

  confirmar(payload: ImportacaoConfirmarRequest): Observable<ImportacaoResultadoResponse> {
    return this.http.post<ImportacaoResultadoResponse>(`${this.apiUrl}/confirmar`, payload);
  }

  listarCategorias(): Observable<CategoriaSimples[]> {
    return this.http.get<CategoriaSimples[]>(`${environment.apiUrl}/categorias`);
  }
}