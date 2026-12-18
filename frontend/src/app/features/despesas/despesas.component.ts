import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ContasService } from '../contas/contas.service';
import { Conta } from '../contas/conta.model';
import { Categoria, CategoriasService } from '../categorias/categorias.service';
import { Despesa, DespesasService, StatusLancamento } from './despesas.service';
import { LiquidacaoPayload, ModalLiquidacaoComponent } from '../../shared/components/modal-liquidacao/modal-liquidacao.component';

const MESES_CURTOS = ['Jan', 'Fev', 'Mar', 'Abr', 'Mai', 'Jun', 'Jul', 'Ago', 'Set', 'Out', 'Nov', 'Dez'];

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

  // Modal de pagamento
  despesaSelecionada = signal<Despesa | null>(null);
  erroModal = signal<string | null>(null);

  // Modal de edição
  despesaEditando = signal<Despesa | null>(null);
  editDescricao = '';
  editCategoria = '';
  editValorTotal: number | null = null;
  editDataVencimento = '';
  erroEdicao = signal<string | null>(null);
  salvandoEdicao = signal(false);

  opcoesCategoriaEdicao = computed(() => {
    const nomes = this.categorias().map(c => c.nome);
    const atual = this.despesaEditando()?.categoria;
    if (atual && !nomes.some(n => n.toLowerCase() === atual.toLowerCase())) {
      return [atual, ...nomes];
    }
    return nomes;
  });

  // Formulário nova despesa
  descricao = '';
  categoria = '';
  valorTotal: number | null = null;
  dataVencimento = new Date().toISOString().slice(0, 10);
  contaIdPagamentoImediato = '';
  recorrente = false;
  dataFimRecorrencia = '';

  despesasFiltradas = computed(() => {
    const filtro = this.filtroStatus();
    if (filtro === 'TODOS') return this.despesas().filter(d => d.status !== 'CANCELADA');
    return this.despesas().filter(d => d.status === filtro);
  });

  ngOnInit(): void {
    this.carregarTudo();
  }

  carregarTudo(): void {
    this.contasService.listarComSaldos().subscribe({ next: (res) => this.contas.set(res.contas) });
    this.categoriasService.listar('DESPESA').subscribe({ next: (lista) => this.categorias.set(lista) });
    this.carregarDespesas();
  }

  carregarDespesas(): void {
    this.erro.set(null);
    this.despesasService.listar({
      ano: this.filtrarPorMes() ? this.anoFiltro() : undefined,
      mes: this.filtrarPorMes() ? this.mesFiltro() : undefined,
      categoria: this.filtroCategoria || undefined
    }).subscribe({
      next: (lista) => this.despesas.set(lista),
      error: () => this.erro.set('Erro ao carregar despesas.')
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
    this.carregarDespesas();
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
    this.carregarDespesas();
  }

  criar(): void {
    this.erro.set(null);
    const faltando: string[] = [];
    if (!this.descricao.trim()) faltando.push('Descrição');
    if (!this.categoria.trim()) faltando.push('Categoria');
    if (!this.valorTotal || this.valorTotal <= 0) faltando.push('Valor total (maior que zero)');
    if (!this.dataVencimento) faltando.push('Data de vencimento');

    if (faltando.length > 0) {
      this.erro.set(
        faltando.length === 1
          ? `Preencha o campo obrigatório: ${faltando[0]}.`
          : `Preencha os campos obrigatórios: ${faltando.join(', ')}.`
      );
      return;
    }

    this.despesasService.criar({
      descricao: this.descricao.trim(),
      categoria: this.categoria.trim(),
      valorTotal: Number(this.valorTotal),
      dataVencimento: this.dataVencimento,
      contaIdPagamentoImediato: this.contaIdPagamentoImediato || undefined,
      recorrente: this.recorrente || undefined,
      dataFimRecorrencia: this.recorrente && this.dataFimRecorrencia ? this.dataFimRecorrencia : undefined
    }).subscribe({
      next: () => {
        this.descricao = '';
        this.categoria = '';
        this.valorTotal = null;
        this.contaIdPagamentoImediato = '';
        this.recorrente = false;
        this.dataFimRecorrencia = '';
        this.mostrarForm.set(false);
        this.carregarTudo();
      },
      error: (err) => this.erro.set(err.error?.detail || 'Erro ao criar despesa.')
    });
  }

  abrirEdicao(d: Despesa): void {
    this.erroEdicao.set(null);
    this.despesaEditando.set(d);
    this.editDescricao = d.descricao;
    this.editCategoria = d.categoria;
    this.editValorTotal = d.valorTotal;
    this.editDataVencimento = d.dataVencimento;
  }

  fecharEdicao(): void {
    this.despesaEditando.set(null);
    this.erroEdicao.set(null);
  }

  salvarEdicao(): void {
    const despesa = this.despesaEditando();
    if (!despesa) return;
    const faltando: string[] = [];
    if (!this.editDescricao.trim()) faltando.push('Descrição');
    if (!this.editCategoria.trim()) faltando.push('Categoria');
    if (!this.editValorTotal || this.editValorTotal <= 0) faltando.push('Valor total (maior que zero)');
    if (!this.editDataVencimento) faltando.push('Data de vencimento');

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

    this.despesasService.atualizar(despesa.id, {
      descricao: this.editDescricao.trim(),
      categoria: this.editCategoria.trim(),
      valorTotal: Number(this.editValorTotal),
      dataVencimento: this.editDataVencimento
    }).subscribe({
      next: () => {
        this.salvandoEdicao.set(false);
        this.despesaEditando.set(null);
        this.carregarDespesas();
      },
      error: (err) => {
        this.salvandoEdicao.set(false);
        this.erroEdicao.set(err.error?.detail || err.error?.mensagem || 'Não foi possível salvar a edição.');
      }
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