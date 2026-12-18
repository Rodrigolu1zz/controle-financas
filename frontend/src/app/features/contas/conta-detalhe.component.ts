import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Conta, TipoConta } from './conta.model';
import { ContasService } from './contas.service';
import {
  Cofrinho,
  CofrinhosService,
  MovimentacaoCofrinho,
  TipoMovimentacaoCofrinho
} from './cofrinhos.service';

@Component({
  selector: 'app-conta-detalhe',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, FormsModule, RouterLink],
  templateUrl: './conta-detalhe.component.html',
  styleUrl: './conta-detalhe.component.css'
})
export class ContaDetalheComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly cofrinhosService = inject(CofrinhosService);
  private readonly contasService = inject(ContasService);

  contaId = '';
  conta = signal<Conta | null>(null);
  cofrinhos = signal<Cofrinho[]>([]);
  carregando = signal(true);
  erro = signal<string | null>(null);
  sucesso = signal<string | null>(null);

  // Novo cofrinho
  mostrarFormNovo = signal(false);
  novoNome = '';
  novaMeta: number | null = null;
  novaDataMeta = '';

  // Editar conta
  mostrarFormConta = signal(false);
  editContaNome = '';
  editContaTipo: TipoConta = 'CORRENTE';
  editContaIncluir = true;
  editCodigoBanco = '';
  editAgencia = '';
  editNumeroConta = '';
  readonly tiposConta: TipoConta[] = ['CORRENTE', 'POUPANCA', 'CARTEIRA', 'INVESTIMENTO', 'OUTRA'];

  // Modal de movimentação (Guardar / Resgatar / Rendimento)
  cofrinhoMov = signal<Cofrinho | null>(null);
  tipoMov: TipoMovimentacaoCofrinho = 'DEPOSITO';
  valorMov: number | null = null;
  dataMov = new Date().toISOString().slice(0, 10);
  obsMov = '';
  erroMov = signal<string | null>(null);
  salvandoMov = signal(false);

  // Modal de edição do cofrinho
  cofrinhoEdit = signal<Cofrinho | null>(null);
  editCofrinhoNome = '';
  editCofrinhoMeta: number | null = null;
  editCofrinhoDataMeta = '';
  erroEditCofrinho = signal<string | null>(null);

  // Modal de histórico
  cofrinhoHist = signal<Cofrinho | null>(null);
  historico = signal<MovimentacaoCofrinho[]>([]);
  carregandoHist = signal(false);

  ngOnInit(): void {
    this.contaId = this.route.snapshot.paramMap.get('id') || '';
    if (this.contaId) {
      this.carregar();
    }
  }

  carregar(): void {
    this.carregando.set(true);
    this.erro.set(null);

    this.cofrinhosService.obterDetalheConta(this.contaId).subscribe({
      next: (detalhe) => {
        this.conta.set(detalhe.conta);
        this.cofrinhos.set(detalhe.cofrinhos);
        this.carregando.set(false);
      },
      error: () => {
        this.erro.set('Não foi possível carregar os dados da conta.');
        this.carregando.set(false);
      }
    });
  }

  abrirEdicaoConta(): void {
    const c = this.conta();
    if (!c) return;
    this.editContaNome = c.nome;
    this.editContaTipo = c.tipo;
    this.editContaIncluir = c.incluirNoSaldoGeral;
    this.editCodigoBanco = c.codigoBanco || '';
    this.editAgencia = c.agencia || '';
    this.editNumeroConta = c.numeroConta || '';
    this.mostrarFormNovo.set(false);
    this.mostrarFormConta.set(!this.mostrarFormConta());
  }

  salvarConta(): void {
    const c = this.conta();
    if (!c) return;
    this.erro.set(null);
    this.sucesso.set(null);

    if (!this.editContaNome.trim()) {
      this.erro.set('Preencha o campo obrigatório: Nome da conta.');
      return;
    }

    this.contasService.atualizar(c.id, {
      nome: this.editContaNome.trim(),
      tipo: this.editContaTipo,
      saldoInicial: c.saldoInicial,
      incluirNoSaldoGeral: this.editContaIncluir,
      codigoBanco: this.editCodigoBanco.trim() || null,
      agencia: this.editAgencia.trim() || null,
      numeroConta: this.editNumeroConta.trim() || null
    }).subscribe({
      next: () => {
        this.mostrarFormConta.set(false);
        this.sucesso.set('Dados da conta atualizados.');
        this.carregar();
      },
      error: (err) => this.erro.set(err.error?.detail || 'Erro ao atualizar conta.')
    });
  }

  criarCofrinho(): void {
    this.erro.set(null);
    this.sucesso.set(null);

    if (!this.novoNome.trim()) {
      this.erro.set('Preencha o campo obrigatório: Nome do cofrinho.');
      return;
    }
    if (this.novaMeta !== null && this.novaMeta !== undefined && this.novaMeta <= 0) {
      this.erro.set('A meta de valor deve ser maior que zero (ou deixe em branco).');
      return;
    }

    this.cofrinhosService.criar(this.contaId, {
      nome: this.novoNome.trim(),
      metaValor: this.novaMeta ? Number(this.novaMeta) : null,
      dataMeta: this.novaDataMeta || null
    }).subscribe({
      next: () => {
        this.novoNome = '';
        this.novaMeta = null;
        this.novaDataMeta = '';
        this.mostrarFormNovo.set(false);
        this.sucesso.set('Cofrinho criado com sucesso!');
        this.carregar();
      },
      error: (err) => this.erro.set(err.error?.detail || 'Erro ao criar cofrinho.')
    });
  }

  abrirMovimentacao(cofrinho: Cofrinho, tipo: TipoMovimentacaoCofrinho): void {
    this.cofrinhoMov.set(cofrinho);
    this.tipoMov = tipo;
    this.valorMov = null;
    this.dataMov = new Date().toISOString().slice(0, 10);
    this.obsMov = '';
    this.erroMov.set(null);
  }

  fecharMovimentacao(): void {
    this.cofrinhoMov.set(null);
    this.erroMov.set(null);
  }

  confirmarMovimentacao(): void {
    const c = this.cofrinhoMov();
    if (!c) return;
    this.erroMov.set(null);

    const faltando: string[] = [];
    if (!this.valorMov || this.valorMov <= 0) faltando.push('Valor (maior que zero)');
    if (!this.dataMov) faltando.push('Data');
    if (faltando.length > 0) {
      this.erroMov.set(`Preencha: ${faltando.join(', ')}.`);
      return;
    }

    this.salvandoMov.set(true);
    this.cofrinhosService.movimentar(c.id, {
      tipo: this.tipoMov,
      valor: Number(this.valorMov),
      data: this.dataMov,
      observacao: this.obsMov.trim() || undefined
    }).subscribe({
      next: () => {
        this.salvandoMov.set(false);
        this.cofrinhoMov.set(null);
        const acao = this.tipoMov === 'DEPOSITO'
          ? 'Valor transferido para o cofrinho!'
          : this.tipoMov === 'RESGATE'
            ? 'Valor resgatado para o saldo livre da conta!'
            : 'Rendimento registrado no cofrinho!';
        this.sucesso.set(acao);
        this.carregar();
      },
      error: (err) => {
        this.salvandoMov.set(false);
        this.erroMov.set(err.error?.detail || 'Não foi possível concluir a operação.');
      }
    });
  }

  abrirEdicaoCofrinho(c: Cofrinho): void {
    this.cofrinhoEdit.set(c);
    this.editCofrinhoNome = c.nome;
    this.editCofrinhoMeta = c.metaValor;
    this.editCofrinhoDataMeta = c.dataMeta || '';
    this.erroEditCofrinho.set(null);
  }

  salvarEdicaoCofrinho(): void {
    const c = this.cofrinhoEdit();
    if (!c) return;
    if (!this.editCofrinhoNome.trim()) {
      this.erroEditCofrinho.set('Preencha o campo obrigatório: Nome do cofrinho.');
      return;
    }

    this.cofrinhosService.atualizar(c.id, {
      nome: this.editCofrinhoNome.trim(),
      metaValor: this.editCofrinhoMeta ? Number(this.editCofrinhoMeta) : null,
      dataMeta: this.editCofrinhoDataMeta || null
    }).subscribe({
      next: () => {
        this.cofrinhoEdit.set(null);
        this.sucesso.set('Cofrinho atualizado.');
        this.carregar();
      },
      error: (err) => this.erroEditCofrinho.set(err.error?.detail || 'Erro ao atualizar cofrinho.')
    });
  }

  abrirHistorico(c: Cofrinho): void {
    this.cofrinhoHist.set(c);
    this.carregandoHist.set(true);
    this.cofrinhosService.listarHistorico(c.id).subscribe({
      next: (lista) => {
        this.historico.set(lista);
        this.carregandoHist.set(false);
      },
      error: () => this.carregandoHist.set(false)
    });
  }

  estornarMov(mov: MovimentacaoCofrinho): void {
    const c = this.cofrinhoHist();
    if (!c || !confirm('Deseja estornar esta movimentação do cofrinho?')) return;
    this.cofrinhosService.estornarMovimentacao(c.id, mov.id).subscribe({
      next: () => {
        this.abrirHistorico(c);
        this.carregar();
      },
      error: (err) => this.erro.set(err.error?.detail || 'Não foi possível estornar.')
    });
  }

  encerrarCofrinho(c: Cofrinho): void {
    const msg = c.saldoAtual > 0
      ? `Encerrar o cofrinho "${c.nome}"? O saldo de R$ ${c.saldoAtual.toFixed(2)} voltará automaticamente para o saldo livre da conta.`
      : `Encerrar o cofrinho "${c.nome}"?`;
    if (!confirm(msg)) return;

    this.cofrinhosService.encerrar(c.id).subscribe({
      next: () => {
        this.sucesso.set(`Cofrinho "${c.nome}" encerrado.`);
        this.carregar();
      },
      error: (err) => this.erro.set(err.error?.detail || 'Erro ao encerrar cofrinho.')
    });
  }

  rotuloTipoMov(tipo: TipoMovimentacaoCofrinho): string {
    if (tipo === 'DEPOSITO') return 'Guardado';
    if (tipo === 'RESGATE') return 'Resgate';
    return 'Rendimento';
  }
}