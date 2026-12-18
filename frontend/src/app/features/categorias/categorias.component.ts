import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Categoria, CategoriasService, TipoCategoria } from './categorias.service';
import { OrcamentoAcompanhamento, OrcamentosService } from '../orcamentos/orcamentos.service';

@Component({
  selector: 'app-categorias',
  standalone: true,
  imports: [CurrencyPipe, FormsModule],
  templateUrl: './categorias.component.html',
  styleUrl: './categorias.component.css'
})
export class CategoriasComponent implements OnInit {
  private readonly categoriasService = inject(CategoriasService);
  private readonly orcamentosService = inject(OrcamentosService);

  todas = signal<Categoria[]>([]);
  orcamentos = signal<OrcamentoAcompanhamento[]>([]);
  abaAtiva = signal<TipoCategoria>('DESPESA');
  mostrarForm = signal(false);

  nomeNovaCategoria = '';
  tipoNovaCategoria: TipoCategoria = 'DESPESA';

  carregando = signal(false);
  salvando = signal(false);
  erro = signal<string | null>(null);
  sucesso = signal<string | null>(null);

  // Modal de limite mensal
  categoriaLimite = signal<Categoria | null>(null);
  valorLimiteForm: number | null = null;
  salvandoLimite = signal(false);
  erroLimite = signal<string | null>(null);

  categoriasVisiveis = computed(() =>
    this.todas().filter((c) => c.tipo === this.abaAtiva())
  );

  totalDespesas = computed(() =>
    this.todas().filter((c) => c.tipo === 'DESPESA').length
  );

  totalReceitas = computed(() =>
    this.todas().filter((c) => c.tipo === 'RECEITA').length
  );

  ngOnInit(): void {
    this.carregar();
  }

  alternarForm(): void {
    const proximoEstado = !this.mostrarForm();
    this.mostrarForm.set(proximoEstado);
    if (proximoEstado) {
      this.tipoNovaCategoria = this.abaAtiva();
      this.erro.set(null);
      this.sucesso.set(null);
    }
  }

  selecionarAba(tipo: TipoCategoria): void {
    this.abaAtiva.set(tipo);
    this.tipoNovaCategoria = tipo;
    this.erro.set(null);
    this.sucesso.set(null);
  }

  carregar(): void {
    this.carregando.set(true);
    this.orcamentosService.acompanhar().subscribe({
      next: (lista) => this.orcamentos.set(lista)
    });
    this.categoriasService.listar().subscribe({
      next: (lista) => {
        this.todas.set(lista);
        this.carregando.set(false);
      },
      error: () => {
        this.erro.set('Não foi possível carregar as categorias.');
        this.carregando.set(false);
      }
    });
  }

  orcamentoDaCategoria(nome: string): OrcamentoAcompanhamento | undefined {
    return this.orcamentos().find(o => o.categoria.toLowerCase() === nome.toLowerCase());
  }

  abrirModalLimite(cat: Categoria): void {
    const atual = this.orcamentoDaCategoria(cat.nome);
    this.categoriaLimite.set(cat);
    this.valorLimiteForm = atual ? atual.valorLimite : null;
    this.erroLimite.set(null);
  }

  fecharModalLimite(): void {
    this.categoriaLimite.set(null);
    this.erroLimite.set(null);
  }

  salvarLimite(): void {
    const cat = this.categoriaLimite();
    if (!cat || !this.valorLimiteForm || this.valorLimiteForm <= 0) {
      this.erroLimite.set('Informe um limite mensal maior que zero.');
      return;
    }

    this.salvandoLimite.set(true);
    this.erroLimite.set(null);

    this.orcamentosService.salvar(cat.nome, Number(this.valorLimiteForm)).subscribe({
      next: () => {
        this.salvandoLimite.set(false);
        this.categoriaLimite.set(null);
        this.sucesso.set(`Limite mensal definido para "${cat.nome}".`);
        this.carregar();
      },
      error: (err) => {
        this.salvandoLimite.set(false);
        this.erroLimite.set(err?.error?.detail || 'Não foi possível salvar o limite.');
      }
    });
  }

  removerLimite(): void {
    const cat = this.categoriaLimite();
    if (!cat) return;
    const atual = this.orcamentoDaCategoria(cat.nome);
    if (!atual) return;

    this.orcamentosService.excluir(atual.id).subscribe({
      next: () => {
        this.categoriaLimite.set(null);
        this.sucesso.set(`Limite removido de "${cat.nome}".`);
        this.carregar();
      },
      error: () => this.erroLimite.set('Não foi possível remover o limite.')
    });
  }

  adicionar(): void {
    const nome = this.nomeNovaCategoria.trim();
    if (!nome) {
      this.erro.set('Informe o nome da categoria.');
      return;
    }

    this.erro.set(null);
    this.sucesso.set(null);
    this.salvando.set(true);

    const tipoEscolhido = this.tipoNovaCategoria;

    this.categoriasService.criar({ nome, tipo: tipoEscolhido }).subscribe({
      next: () => {
        this.nomeNovaCategoria = '';
        this.salvando.set(false);
        this.mostrarForm.set(false);
        this.abaAtiva.set(tipoEscolhido);
        this.sucesso.set('Categoria cadastrada com sucesso.');
        this.carregar();
      },
      error: (err) => {
        this.salvando.set(false);
        this.erro.set(err?.error?.mensagem || err?.error?.detail || 'Não foi possível cadastrar a categoria.');
      }
    });
  }

  excluir(categoria: Categoria): void {
    if (!confirm(`Excluir a categoria "${categoria.nome}"? Os lançamentos já cadastrados não serão alterados.`)) {
      return;
    }

    this.erro.set(null);
    this.sucesso.set(null);

    this.categoriasService.excluir(categoria.id).subscribe({
      next: () => {
        this.sucesso.set(`Categoria "${categoria.nome}" excluída.`);
        this.carregar();
      },
      error: () => {
        this.erro.set('Não foi possível excluir a categoria.');
      }
    });
  }
}