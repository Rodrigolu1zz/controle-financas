import { Component, computed, effect, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { AuthService } from './core/auth/auth.service';
import { ThemeService } from './core/theme/theme.service';
import { SaldoSyncService } from './core/saldo/saldo-sync.service';
import { ContasService } from './features/contas/contas.service';
import { OnboardingTourComponent } from './shared/onboarding/onboarding-tour.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, CurrencyPipe, FormsModule, OnboardingTourComponent],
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
  private readonly saldoSync = inject(SaldoSyncService);
  private readonly router = inject(Router);

  urlAtual = signal(this.router.url);
  readonly mostrarShell = computed(
    () => this.auth.autenticado() && !this.urlAtual().startsWith('/login')
  );

  saldoTopo = signal<number | null>(null);
  ocultarSaldo = signal(false);

  sidebarMobileAberta = signal(false);
  menuPerfilAberto = signal(false);
  menuNotificacoesAberto = signal(false);

  tourAberto = signal(false);
  private tourJaDisparadoParaUsuario = signal<string | null>(null);

  modalSenhaAberto = signal(false);
  senhaAtual = '';
  novaSenha = '';
  confirmarSenha = '';
  salvandoSenha = signal(false);
  erroSenha = signal<string | null>(null);
  sucessoSenha = signal<string | null>(null);

  constructor() {
    this.router.events
      .pipe(filter((e): e is NavigationEnd => e instanceof NavigationEnd))
      .subscribe((e) => this.urlAtual.set(e.urlAfterRedirects));

    effect(() => {
      this.saldoSync.versao();
      if (this.mostrarShell()) {
        this.contasService.listarComSaldos().subscribe({
          next: (res) => this.saldoTopo.set(res.saldoGeral),
          error: () => this.saldoTopo.set(null)
        });
      } else {
        this.saldoTopo.set(null);
        this.fecharMenus();
        this.fecharSidebarMobile();
        this.tourAberto.set(false);
      }
    });

    effect(() => {
      const sessao = this.auth.sessao();
      if (
        this.mostrarShell() &&
        sessao &&
        sessao.tutorialConcluido === false &&
        this.tourJaDisparadoParaUsuario() !== sessao.usuarioId
      ) {
        this.tourJaDisparadoParaUsuario.set(sessao.usuarioId);
        setTimeout(() => this.tourAberto.set(true), 450);
      }
    });
  }

  abrirTour(): void {
    this.fecharMenus();
    this.tourAberto.set(true);
  }

  finalizarTour(concluir: boolean): void {
    this.tourAberto.set(false);
    this.fecharSidebarMobile();
    if (concluir && this.auth.sessao()?.tutorialConcluido === false) {
      this.auth.marcarTutorialConcluido().subscribe({ error: () => {} });
    }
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
    this.salvandoSenha.set(false);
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

    this.salvandoSenha.set(true);
    this.auth.alterarSenha(this.senhaAtual, this.novaSenha).subscribe({
      next: () => {
        this.salvandoSenha.set(false);
        this.sucessoSenha.set('Senha alterada com sucesso!');
        this.senhaAtual = '';
        this.novaSenha = '';
        this.confirmarSenha = '';
        setTimeout(() => this.fecharModalSenha(), 1200);
      },
      error: (err) => {
        this.salvandoSenha.set(false);
        this.erroSenha.set(err?.error?.detail ?? 'Não foi possível alterar a senha.');
      }
    });
  }

  sair(): void {
    this.fecharMenus();
    this.fecharSidebarMobile();
    this.tourJaDisparadoParaUsuario.set(null);
    this.auth.sair();
  }
}