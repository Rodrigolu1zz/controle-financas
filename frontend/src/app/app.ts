import { Component, effect, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth/auth.service';
import { ThemeService } from './core/theme/theme.service';
import { ContasService } from './features/contas/contas.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, CurrencyPipe],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  readonly auth = inject(AuthService);
  readonly theme = inject(ThemeService);
  private readonly contasService = inject(ContasService);

  saldoTopo = signal<number | null>(null);

  constructor() {
    effect(() => {
      if (this.auth.autenticado()) {
        this.contasService.listarComSaldos().subscribe({
          next: (res) => this.saldoTopo.set(res.saldoGeral),
          error: () => this.saldoTopo.set(null)
        });
      } else {
        this.saldoTopo.set(null);
      }
    });
  }

  iniciais(): string {
    const nome = this.auth.sessao()?.nome?.trim() ?? 'U';
    const partes = nome.split(/\s+/);
    return (partes[0][0] + (partes[1]?.[0] ?? '')).toUpperCase();
  }
}