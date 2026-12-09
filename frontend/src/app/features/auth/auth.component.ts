import { Component, OnDestroy, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';

@Component({
  selector: 'app-auth',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './auth.component.html',
  styleUrl: './auth.component.css'
})
export class AuthComponent implements OnDestroy {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private redirectTimer: ReturnType<typeof setTimeout> | null = null;

  modoCadastro = signal(false);
  carregando = signal(false);
  erro = signal<string | null>(null);
  sucessoModal = signal(false);

  nome = '';
  email = '';
  senha = '';

  alternarModo(): void {
    this.erro.set(null);
    this.modoCadastro.set(!this.modoCadastro());
  }

  enviar(): void {
    this.erro.set(null);
    this.carregando.set(true);

    const acao$ = this.modoCadastro()
      ? this.authService.registrar(this.nome.trim(), this.email.trim(), this.senha)
      : this.authService.login(this.email.trim(), this.senha);

    acao$.subscribe({
      next: () => {
        this.carregando.set(false);
        this.sucessoModal.set(true);
        this.redirectTimer = setTimeout(() => this.irParaInicio(), 1500);
      },
      error: (err) => {
        this.carregando.set(false);
        this.erro.set(err.error?.detail || 'Não foi possível autenticar. Confira seus dados.');
      }
    });
  }

  irParaInicio(): void {
    if (this.redirectTimer) {
      clearTimeout(this.redirectTimer);
      this.redirectTimer = null;
    }
    this.sucessoModal.set(false);
    this.router.navigate(['/']);
  }

  ngOnDestroy(): void {
    if (this.redirectTimer) {
      clearTimeout(this.redirectTimer);
    }
  }
}