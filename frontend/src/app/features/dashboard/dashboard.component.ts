import { Component, ElementRef, OnDestroy, OnInit, ViewChild, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Chart, registerables } from 'chart.js';
import { AuthService } from '../../core/auth/auth.service';
import { ContasService } from '../contas/contas.service';
import { TipoConta } from '../contas/conta.model';
import { OrcamentoAcompanhamento, OrcamentosService } from '../orcamentos/orcamentos.service';
import { DashboardInsight, DashboardPrevisao, DashboardResumo, DashboardService } from './dashboard.service';

Chart.register(...registerables);

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, FormsModule, RouterLink],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.css'
})
export class DashboardComponent implements OnInit, OnDestroy {
  private readonly dashboardService = inject(DashboardService);
  private readonly contasService = inject(ContasService);
  private readonly orcamentosService = inject(OrcamentosService);
  readonly auth = inject(AuthService);

  @ViewChild('canvasSaldo') canvasSaldo?: ElementRef<HTMLCanvasElement>;
  @ViewChild('canvasCategorias') canvasCategorias?: ElementRef<HTMLCanvasElement>;

  private chartSaldo?: Chart;
  private chartCategorias?: Chart;

  resumo = signal<DashboardResumo | null>(null);
  previsao = signal<DashboardPrevisao | null>(null);
  insights = signal<DashboardInsight[]>([]);
  orcamentos = signal<OrcamentoAcompanhamento[]>([]);
  meses = signal(6);
  carregando = signal(true);
  erro = signal<string | null>(null);
  mostrarFormulario = signal(false);

  // Nova conta
  novoNome = '';
  novoTipo: TipoConta = 'CORRENTE';
  novoSaldoInicial = 0;
  incluirNoSaldoGeral = true;
  novoCodigoBanco = '';
  novaAgencia = '';
  novoNumeroConta = '';
  readonly tiposConta: TipoConta[] = ['CORRENTE', 'POUPANCA', 'CARTEIRA', 'INVESTIMENTO', 'OUTRA'];

  readonly coresCategorias = ['#102A43', '#2563EB', '#3B82F6', '#60A5FA', '#93C5FD', '#CBD5E1'];

  ngOnInit(): void {
    this.carregarDados();
  }

  alterarPeriodo(qtd: number): void {
    this.meses.set(qtd);
    this.carregarDados();
  }

  carregarDados(): void {
    this.carregando.set(true);
    this.erro.set(null);

    this.orcamentosService.acompanhar().subscribe({
      next: (lista) => this.orcamentos.set(lista)
    });

    this.dashboardService.obterPrevisao(3).subscribe({
      next: (prev) => this.previsao.set(prev)
    });

    this.dashboardService.obterInsights().subscribe({
      next: (lista) => this.insights.set(lista)
    });

    this.dashboardService.obterResumo(this.meses()).subscribe({
      next: (dados) => {
        this.resumo.set(dados);
        this.carregando.set(false);
        setTimeout(() => this.renderizarGraficos(dados), 0);
      },
      error: () => {
        this.erro.set('Não foi possível carregar o resumo financeiro.');
        this.carregando.set(false);
      }
    });
  }

  larguraBarra(percentual: number): number {
    return Math.min(100, Math.max(0, percentual));
  }

  valorAbsoluto(valor: number): number {
    return Math.abs(valor);
  }

  criarConta(): void {
    this.erro.set(null);
    const faltando: string[] = [];
    if (!this.novoNome.trim()) faltando.push('Nome da conta');
    if (!this.novoTipo) faltando.push('Tipo da conta');

    if (faltando.length > 0) {
      this.erro.set(
        faltando.length === 1
          ? `Preencha o campo obrigatório: ${faltando[0]}.`
          : `Preencha os campos obrigatórios: ${faltando.join(', ')}.`
      );
      return;
    }
    this.contasService.criar({
      nome: this.novoNome.trim(),
      tipo: this.novoTipo,
      saldoInicial: Number(this.novoSaldoInicial) || 0,
      incluirNoSaldoGeral: this.incluirNoSaldoGeral,
      codigoBanco: this.novoCodigoBanco.trim() || null,
      agencia: this.novaAgencia.trim() || null,
      numeroConta: this.novoNumeroConta.trim() || null
    }).subscribe({
      next: () => {
        this.novoNome = '';
        this.novoSaldoInicial = 0;
        this.novoCodigoBanco = '';
        this.novaAgencia = '';
        this.novoNumeroConta = '';
        this.mostrarFormulario.set(false);
        this.carregarDados();
      },
      error: () => this.erro.set('Erro ao criar conta.')
    });
  }

  private renderizarGraficos(dados: DashboardResumo): void {
    this.chartSaldo?.destroy();
    this.chartCategorias?.destroy();

    if (this.canvasSaldo) {
      const ctx = this.canvasSaldo.nativeElement.getContext('2d');
      if (ctx) {
        const grad = ctx.createLinearGradient(0, 0, 0, 220);
        grad.addColorStop(0, 'rgba(37, 99, 235, 0.25)');
        grad.addColorStop(1, 'rgba(37, 99, 235, 0.0)');

        this.chartSaldo = new Chart(ctx, {
          type: 'line',
          data: {
            labels: dados.evolucaoMensal.map(p => p.label),
            datasets: [{
              label: 'Saldo',
              data: dados.evolucaoMensal.map(p => p.saldo),
              borderColor: '#2563EB',
              backgroundColor: grad,
              fill: true,
              tension: 0.35,
              pointRadius: 4,
              pointBackgroundColor: '#2563EB'
            }]
          },
          options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: { legend: { display: false } },
            scales: {
              x: { grid: { display: false } },
              y: { grid: { color: 'rgba(148, 163, 184, 0.15)' } }
            }
          }
        });
      }
    }

    if (this.canvasCategorias && dados.gastosPorCategoria.length > 0) {
      const ctx = this.canvasCategorias.nativeElement.getContext('2d');
      if (ctx) {
        this.chartCategorias = new Chart(ctx, {
          type: 'doughnut',
          data: {
            labels: dados.gastosPorCategoria.map(c => c.categoria),
            datasets: [{
              data: dados.gastosPorCategoria.map(c => c.total),
              backgroundColor: dados.gastosPorCategoria.map((_, i) => this.coresCategorias[i % this.coresCategorias.length]),
              borderWidth: 0
            }]
          },
          options: {
            responsive: true,
            maintainAspectRatio: false,
            cutout: '68%',
            plugins: { legend: { display: false } }
          }
        });
      }
    }
  }

  ngOnDestroy(): void {
    this.chartSaldo?.destroy();
    this.chartCategorias?.destroy();
  }
}