import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ContasService } from '../contas/contas.service';
import { Conta } from '../contas/conta.model';
import { Categoria, CategoriasService } from '../categorias/categorias.service';
import { Despesa, DespesasService, StatusLancamento } from './despesas.service';
import { LiquidacaoPayload, ModalLiquidacaoComponent } from '../../shared/components/modal-liquidacao/modal-liquidacao.component';

@Component({
  selector: 'app-despesas',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, FormsModule, RouterLink, ModalLiquidacaoComponent],
  templateUrl: './despesas.component.html',
  styleUrl: './despesas.component.css'
})
export class DespesasComponent implements OnInit {
  private readonly despesasService = inject(DespesasService);
  private readonly contasService = inject(ContasService);
  private readonly categoriasService = inject(CategoriasService);

  despesas = signal<Despesa[]>([]);
  contas = signal<Conta[]>([]);
  categorias = signal<Categoria[]>([]);
  filtroStatus = signal<StatusLancamento | 'TODOS'>('TODOS');
  mostrarForm = signal(false);
  erro = signal<string | null>(null);

  // Modal de pagamento
  despesaSelecionada = signal<Despesa | null>(null);
  erroModal = signal<string | null>(null);

  // Formulário nova despesa
  descricao = '';
  categoria = '';
  valorTotal: number | null = null;
  dataVencimento = new Date().toISOString().slice(0, 10);
  contaIdPagamentoImediato = '';

  despesasFiltradas = computed(() => {
    const filtro = this.filtroStatus();
    if (filtro === 'TODOS') return this.despesas();
    return this.despesas().filter(d => d.status === filtro);
  });

  ngOnInit(): void {
    this.carregarTudo();
  }

  carregarTudo(): void {
    this.contasService.listarComSaldos().subscribe({ next: (res) => this.contas.set(res.contas) });
    this.categoriasService.listar('DESPESA').subscribe({ next: (lista) => this.categorias.set(lista) });
    this.despesasService.listar().subscribe({
      next: (lista) => this.despesas.set(lista),
      error: () => this.erro.set('Erro ao carregar despesas.')
    });
  }

  criar(): void {
    if (!this.descricao.trim() || !this.categoria.trim() || !this.valorTotal || this.valorTotal <= 0) return;

    this.despesasService.criar({
      descricao: this.descricao.trim(),
      categoria: this.categoria.trim(),
      valorTotal: Number(this.valorTotal),
      dataVencimento: this.dataVencimento,
      contaIdPagamentoImediato: this.contaIdPagamentoImediato || undefined
    }).subscribe({
      next: () => {
        this.descricao = '';
        this.categoria = '';
        this.valorTotal = null;
        this.contaIdPagamentoImediato = '';
        this.mostrarForm.set(false);
        this.carregarTudo();
      },
      error: (err) => this.erro.set(err.error?.detail || 'Erro ao criar despesa.')
    });
  }

  abrirModalPagamento(d: Despesa): void {
    this.erroModal.set(null);
    this.despesaSelecionada.set(d);
  }

  confirmarPagamento(payload: LiquidacaoPayload): void {
    const despesa = this.despesaSelecionada();
    if (!despesa) return;

    this.despesasService.registrarPagamento(despesa.id, payload).subscribe({
      next: () => {
        this.despesaSelecionada.set(null);
        this.carregarTudo();
      },
      error: (err) => this.erroModal.set(err.error?.detail || 'Erro ao registrar pagamento.')
    });
  }

  cancelar(d: Despesa): void {
    if (!confirm(`Cancelar a despesa "${d.descricao}"?`)) return;
    this.despesasService.cancelar(d.id).subscribe({
      next: () => this.carregarTudo(),
      error: (err) => this.erro.set(err.error?.detail || 'Não foi possível cancelar.')
    });
  }

  percentualPago(d: Despesa): number {
    return d.valorTotal > 0 ? Math.min(100, Math.round((d.valorPago / d.valorTotal) * 100)) : 0;
  }
}