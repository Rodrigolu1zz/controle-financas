import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ContasService } from '../contas/contas.service';
import { Conta } from '../contas/conta.model';
import { Movimentacao, MovimentacoesService, TipoMovimentacao } from './movimentacoes.service';

@Component({
  selector: 'app-extrato',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, FormsModule],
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

  carregarExtrato(): void {
    this.erro.set(null);
    this.movService.listar({
      contaId: this.filtroContaId || undefined,
      tipo: this.filtroTipo || undefined
    }).subscribe({
      next: (lista) => this.movimentacoes.set(lista),
      error: () => this.erro.set('Erro ao carregar o extrato.')
    });
  }

  registrar(): void {
    if (!this.novaContaId || !this.novoValor || this.novoValor <= 0) return;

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