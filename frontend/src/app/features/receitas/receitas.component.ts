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

const MESES_CURTOS = ['Jan', 'Fev', 'Mar', 'Abr', 'Mai', 'Jun', 'Jul', 'Ago', 'Set', 'Out', 'Nov', 'Dez'];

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

  // Filtros de competência e categoria
  filtrarPorMes = signal(false);
  anoFiltro = signal(new Date().getFullYear());
  mesFiltro = signal(new Date().getMonth() + 1);
  filtroCategoria = '';

  rotuloMes = computed(() =>
    this.filtrarPorMes()
      ? `${MESES_CURTOS[this.mesFiltro() - 1]}/${this.anoFiltro()}`
      : 'Todos os meses'
  );

  receitaSelecionada = signal<Receita | null>(null);
  erroModal = signal<string | null>(null);

  // Modal de edição
  receitaEditando = signal<Receita | null>(null);
  editDescricao = '';
  editCategoria = '';
  editValorPrevisto: number | null = null;
  editDataPrevista = '';
  erroEdicao = signal<string | null>(null);
  salvandoEdicao = signal(false);

  opcoesCategoriaEdicao = computed(() => {
    const nomes = this.categorias().map(c => c.nome);
    const atual = this.receitaEditando()?.categoria;
    if (atual && !nomes.some(n => n.toLowerCase() === atual.toLowerCase())) {
      return [atual, ...nomes];
    }
    return nomes;
  });

  descricao = '';
  categoria = '';
  valorPrevisto: number | null = null;
  dataPrevista = new Date().toISOString().slice(0, 10);
  contaIdRecebimentoImediato = '';
  recorrente = false;
  dataFimRecorrencia = '';

  receitasFiltradas = computed(() => {
    const filtro = this.filtroStatus();
    if (filtro === 'TODOS') return this.receitas().filter(r => r.status !== 'CANCELADA');
    return this.receitas().filter(r => r.status === filtro);
  });

  ngOnInit(): void {
    this.carregarTudo();
  }

  carregarTudo(): void {
    this.contasService.listarComSaldos().subscribe({ next: (res) => this.contas.set(res.contas) });
    this.categoriasService.listar('RECEITA').subscribe({ next: (lista) => this.categorias.set(lista) });
    this.carregarReceitas();
  }

  carregarReceitas(): void {
    this.erro.set(null);
    this.receitasService.listar({
      ano: this.filtrarPorMes() ? this.anoFiltro() : undefined,
      mes: this.filtrarPorMes() ? this.mesFiltro() : undefined,
      categoria: this.filtroCategoria || undefined
    }).subscribe({
      next: (lista) => this.receitas.set(lista),
      error: () => this.erro.set('Erro ao carregar receitas.')
    });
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
    this.carregarReceitas();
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
    this.carregarReceitas();
  }

  criar(): void {
    this.erro.set(null);
    const faltando: string[] = [];
    if (!this.descricao.trim()) faltando.push('Descrição');
    if (!this.categoria.trim()) faltando.push('Categoria');
    if (!this.valorPrevisto || this.valorPrevisto <= 0) faltando.push('Valor previsto (maior que zero)');
    if (!this.dataPrevista) faltando.push('Data prevista');

    if (faltando.length > 0) {
      this.erro.set(
        faltando.length === 1
          ? `Preencha o campo obrigatório: ${faltando[0]}.`
          : `Preencha os campos obrigatórios: ${faltando.join(', ')}.`
      );
      return;
    }

    this.receitasService.criar({
      descricao: this.descricao.trim(),
      categoria: this.categoria.trim(),
      valorPrevisto: Number(this.valorPrevisto),
      dataPrevista: this.dataPrevista,
      contaIdRecebimentoImediato: this.contaIdRecebimentoImediato || undefined,
      recorrente: this.recorrente || undefined,
      dataFimRecorrencia: this.recorrente && this.dataFimRecorrencia ? this.dataFimRecorrencia : undefined
    }).subscribe({
      next: () => {
        this.descricao = '';
        this.categoria = '';
        this.valorPrevisto = null;
        this.contaIdRecebimentoImediato = '';
        this.recorrente = false;
        this.dataFimRecorrencia = '';
        this.mostrarForm.set(false);
        this.carregarTudo();
      },
      error: (err) => this.erro.set(err.error?.detail || 'Erro ao criar receita.')
    });
  }

  abrirEdicao(r: Receita): void {
    this.erroEdicao.set(null);
    this.receitaEditando.set(r);
    this.editDescricao = r.descricao;
    this.editCategoria = r.categoria;
    this.editValorPrevisto = r.valorPrevisto;
    this.editDataPrevista = r.dataPrevista;
  }

  fecharEdicao(): void {
    this.receitaEditando.set(null);
    this.erroEdicao.set(null);
  }

  salvarEdicao(): void {
    const receita = this.receitaEditando();
    if (!receita) return;
    const faltando: string[] = [];
    if (!this.editDescricao.trim()) faltando.push('Descrição');
    if (!this.editCategoria.trim()) faltando.push('Categoria');
    if (!this.editValorPrevisto || this.editValorPrevisto <= 0) faltando.push('Valor previsto (maior que zero)');
    if (!this.editDataPrevista) faltando.push('Data prevista');

    if (faltando.length > 0) {
      this.erroEdicao.set(
        faltando.length === 1
          ? `Preencha o campo obrigatório: ${faltando[0]}.`
          : `Preencha os campos obrigatórios: ${faltando.join(', ')}.`
      );
      return;
    }

    this.salvandoEdicao.set(true);
    this.erroEdicao.set(null);

    this.receitasService.atualizar(receita.id, {
      descricao: this.editDescricao.trim(),
      categoria: this.editCategoria.trim(),
      valorPrevisto: Number(this.editValorPrevisto),
      dataPrevista: this.editDataPrevista
    }).subscribe({
      next: () => {
        this.salvandoEdicao.set(false);
        this.receitaEditando.set(null);
        this.carregarReceitas();
      },
      error: (err) => {
        this.salvandoEdicao.set(false);
        this.erroEdicao.set(err.error?.detail || err.error?.mensagem || 'Não foi possível salvar a edição.');
      }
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