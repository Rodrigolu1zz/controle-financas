import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ContasService } from '../contas/contas.service';
import { Conta } from '../contas/conta.model';
import {
  CategoriaSimples,
  ImportacaoPreviewItem,
  ImportacaoPreviewResponse,
  ImportacaoResultadoResponse,
  ImportacaoService
} from './importacao.service';

interface LinhaImportacao extends ImportacaoPreviewItem {
  selecionado: boolean;
  categoriaEditada: string;
  descricaoEditada: string;
}

@Component({
  selector: 'app-importacao',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, FormsModule, RouterLink],
  templateUrl: './importacao.component.html',
  styleUrl: './importacao.component.css'
})
export class ImportacaoComponent implements OnInit {
  private readonly importacaoService = inject(ImportacaoService);
  private readonly contasService = inject(ContasService);

  contas = signal<Conta[]>([]);
  categorias = signal<CategoriaSimples[]>([]);

  arquivoSelecionado = signal<File | null>(null);
  contaDestinoId = '';
  aprenderRegras = true;

  carregandoPreview = signal(false);
  confirmando = signal(false);
  erro = signal<string | null>(null);

  preview = signal<ImportacaoPreviewResponse | null>(null);
  linhas = signal<LinhaImportacao[]>([]);
  resultado = signal<ImportacaoResultadoResponse | null>(null);

  mostrarVinculoBancario = signal(false);
  contaEditandoId = signal<string | null>(null);
  editCodigoBanco = '';
  editAgencia = '';
  editNumeroConta = '';
  salvandoVinculo = signal(false);
  sucessoVinculo = signal<string | null>(null);

  categoriasDespesa = computed(() =>
    this.categorias().filter(c => c.tipo === 'DESPESA').map(c => c.nome)
  );
  categoriasReceita = computed(() =>
    this.categorias().filter(c => c.tipo === 'RECEITA').map(c => c.nome)
  );

  qtdSelecionados = computed(() => this.linhas().filter(l => l.selecionado).length);

  ngOnInit(): void {
    this.carregarContas();
    this.importacaoService.listarCategorias().subscribe({
      next: (cats) => this.categorias.set(cats)
    });
  }

  carregarContas(): void {
    this.contasService.listarComSaldos().subscribe({
      next: (res) => {
        this.contas.set(res.contas);
        if (!this.contaDestinoId && res.contas.length === 1) {
          this.contaDestinoId = res.contas[0].id;
        }
      }
    });
  }

  aoSelecionarArquivo(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] || null;
    if (!file) return;
    this.arquivoSelecionado.set(file);
    this.resultado.set(null);
    this.processarPreview(file, this.contaDestinoId || undefined);
  }

  aoTrocarContaDestino(): void {
    const file = this.arquivoSelecionado();
    if (file) {
      this.processarPreview(file, this.contaDestinoId || undefined);
    }
  }

  private processarPreview(file: File, contaId?: string): void {
    this.erro.set(null);
    this.carregandoPreview.set(true);

    this.importacaoService.gerarPreview(file, contaId).subscribe({
      next: (res) => {
        this.preview.set(res);
        if (res.contaSugeridaId) {
          this.contaDestinoId = res.contaSugeridaId;
        }
        this.linhas.set(
          res.itens.map(item => ({
            ...item,
            selecionado: !item.duplicado,
            categoriaEditada: item.categoriaSugerida || 'Outros',
            descricaoEditada: item.descricao
          }))
        );
        this.carregandoPreview.set(false);
      },
      error: (err) => {
        this.erro.set(err.error?.detail || 'Não foi possível ler o arquivo enviado.');
        this.carregandoPreview.set(false);
      }
    });
  }

  opcoesCategoria(linha: LinhaImportacao): string[] {
    const base = linha.tipo === 'SAIDA' ? this.categoriasDespesa() : this.categoriasReceita();
    const set = new Set<string>(base);
    if (linha.categoriaEditada) set.add(linha.categoriaEditada);
    set.add('Outros');
    return Array.from(set);
  }

  alternarTodos(marcar: boolean): void {
    this.linhas.update(lista =>
      lista.map(l => ({ ...l, selecionado: l.duplicado ? false : marcar }))
    );
  }

  confirmarImportacao(): void {
    if (!this.contaDestinoId) {
      this.erro.set('Selecione a conta de destino antes de confirmar.');
      return;
    }

    const selecionados = this.linhas().filter(l => l.selecionado);
    if (selecionados.length === 0) {
      this.erro.set('Selecione pelo menos um lançamento para importar.');
      return;
    }

    this.erro.set(null);
    this.confirmando.set(true);

    this.importacaoService.confirmar({
      contaId: this.contaDestinoId,
      itens: selecionados.map(l => ({
        hashExterno: l.hashExterno,
        data: l.data,
        descricao: l.descricaoEditada.trim() || l.descricao,
        valor: l.valor,
        tipo: l.tipo,
        categoria: l.categoriaEditada || 'Outros',
        salvarRegra: this.aprenderRegras
      }))
    }).subscribe({
      next: (res) => {
        this.resultado.set(res);
        this.preview.set(null);
        this.linhas.set([]);
        this.arquivoSelecionado.set(null);
        this.confirmando.set(false);
      },
      error: (err) => {
        this.erro.set(err.error?.detail || 'Erro ao confirmar a importação.');
        this.confirmando.set(false);
      }
    });
  }

  iniciarEdicaoVinculo(conta: Conta): void {
    this.sucessoVinculo.set(null);
    this.contaEditandoId.set(conta.id);
    this.editCodigoBanco = conta.codigoBanco || '';
    this.editAgencia = conta.agencia || '';
    this.editNumeroConta = conta.numeroConta || '';
  }

  cancelarEdicaoVinculo(): void {
    this.contaEditandoId.set(null);
  }

  salvarVinculo(conta: Conta): void {
    this.salvandoVinculo.set(true);
    this.erro.set(null);

    this.contasService.atualizar(conta.id, {
      nome: conta.nome,
      tipo: conta.tipo,
      saldoInicial: conta.saldoInicial,
      incluirNoSaldoGeral: conta.incluirNoSaldoGeral,
      codigoBanco: this.editCodigoBanco.trim() || null,
      agencia: this.editAgencia.trim() || null,
      numeroConta: this.editNumeroConta.trim() || null
    }).subscribe({
      next: () => {
        this.salvandoVinculo.set(false);
        this.contaEditandoId.set(null);
        this.sucessoVinculo.set(`Dados bancários de "${conta.nome}" atualizados.`);
        this.carregarContas();
      },
      error: (err) => {
        this.salvandoVinculo.set(false);
        this.erro.set(err.error?.detail || 'Erro ao salvar dados bancários.');
      }
    });
  }
}