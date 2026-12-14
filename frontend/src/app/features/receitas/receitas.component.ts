import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ContasService } from '../contas/contas.service';
import { Conta } from '../contas/conta.model';
import { Categoria, CategoriasService } from '../categorias/categorias.service';
import { StatusLancamento } from '../despesas/despesas.service';
import { Receita, ReceitasService } from './receitas.service';
import { LiquidacaoPayload, ModalLiquidacaoComponent } from '../../shared/components/modal-liquidacao/modal-liquidacao.component';

@Component({
  selector: 'app-receitas',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, FormsModule, RouterLink, ModalLiquidacaoComponent],
  templateUrl: './receitas.component.html',
  styleUrl: './receitas.component.css'
})
export class ReceitasComponent implements OnInit {
  private readonly receitasService = inject(ReceitasService);
  private readonly contasService = inject(ContasService);
  private readonly categoriasService = inject(CategoriasService);

  receitas = signal<Receita[]>([]);
  contas = signal<Conta[]>([]);
  categorias = signal<Categoria[]>([]);
  filtroStatus = signal<StatusLancamento | 'TODOS'>('TODOS');
  mostrarForm = signal(false);
  erro = signal<string | null>(null);

  receitaSelecionada = signal<Receita | null>(null);
  erroModal = signal<string | null>(null);

  descricao = '';
  categoria = '';
  valorPrevisto: number | null = null;
  dataPrevista = new Date().toISOString().slice(0, 10);
  contaIdRecebimentoImediato = '';

  receitasFiltradas = computed(() => {
    const filtro = this.filtroStatus();
    if (filtro === 'TODOS') return this.receitas();
    return this.receitas().filter(r => r.status === filtro);
  });

  ngOnInit(): void {
    this.carregarTudo();
  }

  carregarTudo(): void {
    this.contasService.listarComSaldos().subscribe({ next: (res) => this.contas.set(res.contas) });
    this.categoriasService.listar('RECEITA').subscribe({ next: (lista) => this.categorias.set(lista) });
    this.receitasService.listar().subscribe({
      next: (lista) => this.receitas.set(lista),
      error: () => this.erro.set('Erro ao carregar receitas.')
    });
  }

  criar(): void {
    if (!this.descricao.trim() || !this.categoria.trim() || !this.valorPrevisto || this.valorPrevisto <= 0) return;

    this.receitasService.criar({
      descricao: this.descricao.trim(),
      categoria: this.categoria.trim(),
      valorPrevisto: Number(this.valorPrevisto),
      dataPrevista: this.dataPrevista,
      contaIdRecebimentoImediato: this.contaIdRecebimentoImediato || undefined
    }).subscribe({
      next: () => {
        this.descricao = '';
        this.categoria = '';
        this.valorPrevisto = null;
        this.contaIdRecebimentoImediato = '';
        this.mostrarForm.set(false);
        this.carregarTudo();
      },
      error: (err) => this.erro.set(err.error?.detail || 'Erro ao criar receita.')
    });
  }

  abrirModalRecebimento(r: Receita): void {
    this.erroModal.set(null);
    this.receitaSelecionada.set(r);
  }

  confirmarRecebimento(payload: LiquidacaoPayload): void {
    const receita = this.receitaSelecionada();
    if (!receita) return;

    this.receitasService.registrarRecebimento(receita.id, payload).subscribe({
      next: () => {
        this.receitaSelecionada.set(null);
        this.carregarTudo();
      },
      error: (err) => this.erroModal.set(err.error?.detail || 'Erro ao registrar recebimento.')
    });
  }

  cancelar(r: Receita): void {
    if (!confirm(`Cancelar a receita "${r.descricao}"?`)) return;
    this.receitasService.cancelar(r.id).subscribe({
      next: () => this.carregarTudo(),
      error: (err) => this.erro.set(err.error?.detail || 'Não foi possível cancelar.')
    });
  }

  percentualRecebido(r: Receita): number {
    return r.valorPrevisto > 0 ? Math.min(100, Math.round((r.valorRecebido / r.valorPrevisto) * 100)) : 0;
  }
}