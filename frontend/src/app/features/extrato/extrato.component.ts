import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ContasService } from '../contas/contas.service';
import { Conta } from '../contas/conta.model';
import { Movimentacao, MovimentacoesService, TipoMovimentacao } from './movimentacoes.service';

const MESES_CURTOS = ['Jan', 'Fev', 'Mar', 'Abr', 'Mai', 'Jun', 'Jul', 'Ago', 'Set', 'Out', 'Nov', 'Dez'];

@Component({
  selector: 'app-extrato',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, FormsModule, RouterLink],
  templateUrl: './extrato.component.html',
  styleUrl: './extrato.component.css'
})
export class ExtratoComponent implements OnInit {
  private readonly movService = inject(MovimentacoesService);
  private readonly contasService = inject(ContasService);

  contas = signal<Conta[]>([]);
  movimentacoes = signal<Movimentacao[]>([]);
  erro = signal<string | null>(null);
  mostrarForm = signal(false);

  // Filtros
  filtroContaId = '';
  filtroTipo: TipoMovimentacao | '' = '';
  filtrarPorMes = signal(false);
  anoFiltro = signal(new Date().getFullYear());
  mesFiltro = signal(new Date().getMonth() + 1);

  rotuloMes = computed(() =>
    this.filtrarPorMes()
      ? `${MESES_CURTOS[this.mesFiltro() - 1]}/${this.anoFiltro()}`
      : 'Todos os meses'
  );

  // Formulário de lançamento avulso
  novaContaId = '';
  novoTipo: TipoMovimentacao = 'SAIDA';
  novoValor: number | null = null;
  novaData = new Date().toISOString().slice(0, 10);
  novaDescricao = '';

  ngOnInit(): void {
    this.contasService.listarComSaldos().subscribe({
      next: (res) => {
        this.contas.set(res.contas);
        if (res.contas.length > 0) this.novaContaId = res.contas[0].id;
      }
    });
    this.carregarExtrato();
  }

  alternarFiltroMes(): void {
    if (!this.filtrarPorMes()) {
      const hoje = new Date();
      this.anoFiltro.set(hoje.getFullYear());
      this.mesFiltro.set(hoje.getMonth() + 1);
      this.filtrarPorMes.set(true);
    } else {
      this.filtrarPorMes.set(false);
    }
    this.carregarExtrato();
  }

  mudarMes(delta: number): void {
    if (!this.filtrarPorMes()) {
      const hoje = new Date();
      this.anoFiltro.set(hoje.getFullYear());
      this.mesFiltro.set(hoje.getMonth() + 1);
      this.filtrarPorMes.set(true);
    } else {
      const data = new Date(this.anoFiltro(), this.mesFiltro() - 1 + delta, 1);
      this.anoFiltro.set(data.getFullYear());
      this.mesFiltro.set(data.getMonth() + 1);
    }
    this.carregarExtrato();
  }

  carregarExtrato(): void {
    this.erro.set(null);

    let dataInicio: string | undefined;
    let dataFim: string | undefined;
    if (this.filtrarPorMes()) {
      const ano = this.anoFiltro();
      const mes = this.mesFiltro();
      const mesStr = String(mes).padStart(2, '0');
      const ultimoDia = new Date(ano, mes, 0).getDate();
      dataInicio = `${ano}-${mesStr}-01`;
      dataFim = `${ano}-${mesStr}-${String(ultimoDia).padStart(2, '0')}`;
    }

    this.movService.listar({
      contaId: this.filtroContaId || undefined,
      tipo: this.filtroTipo || undefined,
      dataInicio,
      dataFim
    }).subscribe({
      next: (lista) => this.movimentacoes.set(lista),
      error: () => this.erro.set('Erro ao carregar o extrato.')
    });
  }

  registrar(): void {
    this.erro.set(null);
    const faltando: string[] = [];
    if (!this.novaContaId) faltando.push('Conta');
    if (!this.novoValor || this.novoValor <= 0) faltando.push('Valor (maior que zero)');
    if (!this.novaData) faltando.push('Data');

    if (faltando.length > 0) {
      this.erro.set(
        faltando.length === 1
          ? `Preencha o campo obrigatório: ${faltando[0]}.`
          : `Preencha os campos obrigatórios: ${faltando.join(', ')}.`
      );
      return;
    }

    this.movService.registrarAvulsa({
      contaId: this.novaContaId,
      tipo: this.novoTipo,
      valor: Number(this.novoValor),
      data: this.novaData,
      descricao: this.novaDescricao.trim() || undefined
    }).subscribe({
      next: () => {
        this.novoValor = null;
        this.novaDescricao = '';
        this.mostrarForm.set(false);
        this.carregarExtrato();
      },
      error: (err) => this.erro.set(err.error?.detail || 'Erro ao registrar movimentação.')
    });
  }

  estornar(mov: Movimentacao): void {
    if (!confirm('Deseja estornar esta movimentação?')) return;
    this.movService.estornar(mov.id).subscribe({
      next: () => this.carregarExtrato(),
      error: (err) => this.erro.set(err.error?.detail || 'Não foi possível estornar.')
    });
  }

  nomeDaConta(contaId: string): string {
    return this.contas().find(c => c.id === contaId)?.nome ?? 'Conta';
  }
}