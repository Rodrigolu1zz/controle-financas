import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Categoria, CategoriasService } from '../categorias/categorias.service';
import { Recorrencia, RecorrenciasService, TipoRecorrencia } from './recorrencias.service';

@Component({
  selector: 'app-recorrencias',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, FormsModule, RouterLink],
  templateUrl: './recorrencias.component.html',
  styleUrl: './recorrencias.component.css'
})
export class RecorrenciasComponent implements OnInit {
  private readonly recorrenciasService = inject(RecorrenciasService);
  private readonly categoriasService = inject(CategoriasService);

  todas = signal<Recorrencia[]>([]);
  todasCategorias = signal<Categoria[]>([]);
  abaAtiva = signal<TipoRecorrencia>('DESPESA');
  mostrarForm = signal(false);
  carregando = signal(false);
  salvando = signal(false);
  erro = signal<string | null>(null);
  sucesso = signal<string | null>(null);

  // Formulário nova recorrência
  tipoForm: TipoRecorrencia = 'DESPESA';
  descricao = '';
  categoria = '';
  valor: number | null = null;
  diaVencimento: number = new Date().getDate();
  dataInicio = new Date().toISOString().slice(0, 10);
  dataFim = '';

  // Modal de edição
  editando = signal<Recorrencia | null>(null);
  editDescricao = '';
  editCategoria = '';
  editValor: number | null = null;
  editDiaVencimento = 1;
  editDataFim = '';
  erroEdicao = signal<string | null>(null);
  salvandoEdicao = signal(false);

  visiveis = computed(() =>
    this.todas().filter(r => r.tipo === this.abaAtiva())
  );

  totalDespesas = computed(() =>
    this.todas().filter(r => r.tipo === 'DESPESA').length
  );

  totalReceitas = computed(() =>
    this.todas().filter(r => r.tipo === 'RECEITA').length
  );

  categoriasDoForm = computed(() =>
    this.todasCategorias().filter(c => c.tipo === this.tipoForm)
  );

  opcoesCategoriaEdicao = computed(() => {
    const rec = this.editando();
    if (!rec) return [];
    const nomes = this.todasCategorias()
      .filter(c => c.tipo === rec.tipo)
      .map(c => c.nome);
    if (rec.categoria && !nomes.some(n => n.toLowerCase() === rec.categoria.toLowerCase())) {
      return [rec.categoria, ...nomes];
    }
    return nomes;
  });

  ngOnInit(): void {
    this.carregarTudo();
  }

  carregarTudo(): void {
    this.carregando.set(true);
    this.categoriasService.listar().subscribe({
      next: (lista) => this.todasCategorias.set(lista)
    });
    this.recorrenciasService.listar().subscribe({
      next: (lista) => {
        this.todas.set(lista);
        this.carregando.set(false);
      },
      error: () => {
        this.erro.set('Não foi possível carregar as recorrências.');
        this.carregando.set(false);
      }
    });
  }

  alternarForm(): void {
    const abrir = !this.mostrarForm();
    this.mostrarForm.set(abrir);
    if (abrir) {
      this.tipoForm = this.abaAtiva();
      this.categoria = '';
      this.erro.set(null);
      this.sucesso.set(null);
    }
  }

  selecionarAba(tipo: TipoRecorrencia): void {
    this.abaAtiva.set(tipo);
    this.tipoForm = tipo;
    this.erro.set(null);
    this.sucesso.set(null);
  }

  aoMudarTipoForm(): void {
    this.categoria = '';
  }

  criar(): void {
    if (!this.descricao.trim() || !this.categoria.trim() || !this.valor || this.valor <= 0) return;

    this.salvando.set(true);
    this.erro.set(null);
    this.sucesso.set(null);

    const tipoEscolhido = this.tipoForm;
    this.recorrenciasService.criar({
      tipo: tipoEscolhido,
      descricao: this.descricao.trim(),
      categoria: this.categoria.trim(),
      valor: Number(this.valor),
      diaVencimento: Number(this.diaVencimento),
      dataInicio: this.dataInicio,
      dataFim: this.dataFim || null
    }).subscribe({
      next: () => {
        this.salvando.set(false);
        this.descricao = '';
        this.categoria = '';
        this.valor = null;
        this.dataFim = '';
        this.mostrarForm.set(false);
        this.abaAtiva.set(tipoEscolhido);
        this.sucesso.set('Recorrência criada e próximos meses gerados automaticamente.');
        this.carregarTudo();
      },
      error: (err) => {
        this.salvando.set(false);
        this.erro.set(err.error?.detail || err.error?.mensagem || 'Não foi possível criar a recorrência.');
      }
    });
  }

  abrirEdicao(rec: Recorrencia): void {
    this.erroEdicao.set(null);
    this.editando.set(rec);
    this.editDescricao = rec.descricao;
    this.editCategoria = rec.categoria;
    this.editValor = rec.valor;
    this.editDiaVencimento = rec.diaVencimento;
    this.editDataFim = rec.dataFim ?? '';
  }

  fecharEdicao(): void {
    this.editando.set(null);
    this.erroEdicao.set(null);
  }

  salvarEdicao(): void {
    const rec = this.editando();
    if (!rec || !this.editDescricao.trim() || !this.editCategoria.trim() || !this.editValor || this.editValor <= 0) return;

    this.salvandoEdicao.set(true);
    this.erroEdicao.set(null);

    this.recorrenciasService.atualizar(rec.id, {
      tipo: rec.tipo,
      descricao: this.editDescricao.trim(),
      categoria: this.editCategoria.trim(),
      valor: Number(this.editValor),
      diaVencimento: Number(this.editDiaVencimento),
      dataInicio: rec.dataInicio,
      dataFim: this.editDataFim || null
    }).subscribe({
      next: () => {
        this.salvandoEdicao.set(false);
        this.editando.set(null);
        this.sucesso.set('Recorrência atualizada para os próximos meses pendentes.');
        this.carregarTudo();
      },
      error: (err) => {
        this.salvandoEdicao.set(false);
        this.erroEdicao.set(err.error?.detail || err.error?.mensagem || 'Não foi possível salvar a edição.');
      }
    });
  }

  alternarAtiva(rec: Recorrencia): void {
    this.erro.set(null);
    this.sucesso.set(null);
    this.recorrenciasService.alternarStatus(rec.id, !rec.ativa).subscribe({
      next: () => {
        this.sucesso.set(rec.ativa ? 'Recorrência pausada.' : 'Recorrência reativada.');
        this.carregarTudo();
      },
      error: () => this.erro.set('Não foi possível alterar o status da recorrência.')
    });
  }

  excluir(rec: Recorrencia): void {
    if (!confirm(`Excluir a recorrência "${rec.descricao}"? Os lançamentos já gerados serão mantidos.`)) return;
    this.recorrenciasService.excluir(rec.id).subscribe({
      next: () => {
        this.sucesso.set('Recorrência excluída.');
        this.carregarTudo();
      },
      error: () => this.erro.set('Não foi possível excluir a recorrência.')
    });
  }
}