import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Categoria, CategoriasService, TipoCategoria } from './categorias.service';

@Component({
  selector: 'app-categorias',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './categorias.component.html',
  styleUrl: './categorias.component.css'
})
export class CategoriasComponent implements OnInit {
  private readonly categoriasService = inject(CategoriasService);

  todas = signal<Categoria[]>([]);
  abaAtiva = signal<TipoCategoria>('DESPESA');
  mostrarForm = signal(false);

  nomeNovaCategoria = '';
  tipoNovaCategoria: TipoCategoria = 'DESPESA';

  carregando = signal(false);
  salvando = signal(false);
  erro = signal<string | null>(null);
  sucesso = signal<string | null>(null);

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