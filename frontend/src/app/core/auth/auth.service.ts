import { environment } from '../../../environments/environment';
import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';

export interface AuthResponse {
  token: string;
  usuarioId: string;
  nome: string;
  email: string;
  tutorialConcluido?: boolean;
}

const STORAGE_KEY = 'financas_auth';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly apiUrl = `${environment.apiUrl}/auth`;

  private readonly _sessao = signal<AuthResponse | null>(this.carregarSessao());

  readonly sessao = this._sessao.asReadonly();
  readonly autenticado = computed(() => this._sessao() !== null);

  login(email: string, senha: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.apiUrl}/login`, { email, senha }).pipe(
      tap((res) => this.salvarSessao(res))
    );
  }

  registrar(nome: string, email: string, senha: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.apiUrl}/registrar`, { nome, email, senha }).pipe(
      tap((res) => this.salvarSessao(res))
    );
  }

  alterarSenha(senhaAtual: string, novaSenha: string): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/senha`, { senhaAtual, novaSenha });
  }

  marcarTutorialConcluido(): Observable<void> {
    const atual = this._sessao();
    if (atual) {
      this.salvarSessao({ ...atual, tutorialConcluido: true });
    }
    return this.http.patch<void>(`${this.apiUrl}/tutorial-concluido`, {});
  }

  getToken(): string | null {
    return this._sessao()?.token ?? null;
  }

  sair(): void {
    localStorage.removeItem(STORAGE_KEY);
    this._sessao.set(null);
    this.router.navigate(['/login']);
  }

  private salvarSessao(res: AuthResponse): void {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(res));
    this._sessao.set(res);
  }

  private carregarSessao(): AuthResponse | null {
    const salvo = localStorage.getItem(STORAGE_KEY);
    if (!salvo) return null;
    try {
      return JSON.parse(salvo) as AuthResponse;
    } catch {
      return null;
    }
  }
}