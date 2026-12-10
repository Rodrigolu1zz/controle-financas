import { Component, effect, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth/auth.service';
import { ThemeService } from './core/theme/theme.service';
import { ContasService } from './features/contas/contas.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, CurrencyPipe, FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.css',
  host: {
    '(document:click)': 'fecharMenus()',
    '(document:keydown.escape)': 'aoPressionarEsc()'
  }
})
export class App {
  readonly auth = inject(AuthService);
  readonly theme = inject(ThemeService);
  private readonly contasService = inject(ContasService);

  saldoTopo = signal<number | null>(null);
  ocultarSaldo = signal(false);

  sidebarMobileAberta = signal(false);
  menuPerfilAberto = signal(false);
  menuNotificacoesAberto = signal(false);

  modalSenhaAberto = signal(false);
  senhaAtual = '';
  novaSenha = '';
  confirmarSenha = '';
  erroSenha = signal<string | null>(null);
  sucessoSenha = signal<string | null>(null);

  constructor() {
    effect(() => {
      if (this.auth.autenticado()) {
        this.contasService.listarComSaldos().subscribe({
          next: (res) => this.saldoTopo.set(res.saldoGeral),
          error: () => this.saldoTopo.set(null)
        });
      } else {
        this.saldoTopo.set(null);
        this.fecharMenus();
        this.fecharSidebarMobile();
      }
    });
  }

  iniciais(): string {
    const nome = this.auth.sessao()?.nome?.trim() ?? 'U';
    const partes = nome.split(/\s+/);
    return (partes[0][0] + (partes[1]?.[0] ?? '')).toUpperCase();
  }

  alternarSaldo(): void {
    this.ocultarSaldo.update((v) => !v);
  }

  alternarSidebarMobile(): void {
    this.sidebarMobileAberta.update((v) => !v);
  }

  fecharSidebarMobile(): void {
    this.sidebarMobileAberta.set(false);
  }

  alternarMenuPerfil(event: Event): void {
    event.stopPropagation();
    this.menuNotificacoesAberto.set(false);
    this.menuPerfilAberto.update((v) => !v);
  }

  alternarNotificacoes(event: Event): void {
    event.stopPropagation();
    this.menuPerfilAberto.set(false);
    this.menuNotificacoesAberto.update((v) => !v);
  }

  fecharMenus(): void {
    this.menuPerfilAberto.set(false);
    this.menuNotificacoesAberto.set(false);
  }

  aoPressionarEsc(): void {
    this.fecharMenus();
    this.fecharSidebarMobile();
    this.fecharModalSenha();
  }

  abrirModalSenha(): void {
    this.fecharMenus();
    this.senhaAtual = '';
    this.novaSenha = '';
    this.confirmarSenha = '';
    this.erroSenha.set(null);
    this.sucessoSenha.set(null);
    this.modalSenhaAberto.set(true);
  }

  fecharModalSenha(): void {
    this.modalSenhaAberto.set(false);
  }

  salvarNovaSenha(): void {
    this.erroSenha.set(null);
    this.sucessoSenha.set(null);

    if (!this.senhaAtual || !this.novaSenha || !this.confirmarSenha) {
      this.erroSenha.set('Preencha todos os campos.');
      return;
    }

    if (this.novaSenha.length < 6) {
      this.erroSenha.set('A nova senha deve ter pelo menos 6 caracteres.');
      return;
    }

    if (this.novaSenha !== this.confirmarSenha) {
      this.erroSenha.set('A confirmação não confere com a nova senha.');
      return;
    }

    // Próximo passo: conectar ao endpoint PATCH /api/v1/auth/senha
    this.sucessoSenha.set('Formulário validado! Falta apenas conectar ao endpoint no backend.');
  }

  sair(): void {
    this.fecharMenus();
    this.fecharSidebarMobile();
    this.auth.sair();
  }
}
