import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ContasService } from '../contas/contas.service';
import { Conta, TipoConta } from '../contas/conta.model';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CurrencyPipe, FormsModule],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.css'
})
export class DashboardComponent implements OnInit {
  private readonly contasService = inject(ContasService);

  saldoGeral = signal(0);
  contas = signal<Conta[]>([]);
  carregando = signal(true);
  erro = signal<string | null>(null);
  mostrarFormulario = signal(false);

  // Campos do formulário rápido de nova conta
  novoNome = '';
  novoTipo: TipoConta = 'CORRENTE';
  novoSaldoInicial = 0;
  incluirNoSaldoGeral = true;

  readonly tiposConta: TipoConta[] = ['CORRENTE', 'POUPANCA', 'CARTEIRA', 'INVESTIMENTO', 'OUTRA'];

  ngOnInit(): void {
    this.carregarDados();
  }

  carregarDados(): void {
    this.carregando.set(true);
    this.erro.set(null);

    this.contasService.listarComSaldos().subscribe({
      next: (resumo) => {
        this.saldoGeral.set(resumo.saldoGeral);
        this.contas.set(resumo.contas);
        this.carregando.set(false);
      },
      error: () => {
        this.erro.set('Não foi possível conectar à API em http://localhost:8080.');
        this.carregando.set(false);
      }
    });
  }

  criarConta(): void {
    if (!this.novoNome.trim()) return;

    this.contasService.criar({
      nome: this.novoNome.trim(),
      tipo: this.novoTipo,
      saldoInicial: Number(this.novoSaldoInicial) || 0,
      incluirNoSaldoGeral: this.incluirNoSaldoGeral
    }).subscribe({
      next: () => {
        this.novoNome = '';
        this.novoSaldoInicial = 0;
        this.mostrarFormulario.set(false);
        this.carregarDados();
      },
      error: () => this.erro.set('Erro ao criar conta.')
    });
  }
}