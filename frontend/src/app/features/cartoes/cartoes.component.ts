import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ContasService } from '../contas/contas.service';
import { Conta } from '../contas/conta.model';
import { Cartao, CartoesService, Fatura } from './cartoes.service';
import { LiquidacaoPayload, ModalLiquidacaoComponent } from '../../shared/components/modal-liquidacao/modal-liquidacao.component';
import { RouterLink } from '@angular/router';
import { Categoria, CategoriasService } from '../categorias/categorias.service';


@Component({
  selector: 'app-cartoes',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, FormsModule, RouterLink, ModalLiquidacaoComponent],
  templateUrl: './cartoes.component.html',
  styleUrl: './cartoes.component.css'

})
export class CartoesComponent implements OnInit {
  private readonly cartoesService = inject(CartoesService);
  private readonly contasService = inject(ContasService);

  cartoes = signal<Cartao[]>([]);
  contas = signal<Conta[]>([]);
  cartaoSelecionado = signal<Cartao | null>(null);
  faturas = signal<Fatura[]>([]);
  faturaDetalhe = signal<Fatura | null>(null);

  mostrarFormCartao = signal(false);
  mostrarFormCompra = signal(false);
  abrirModalPagamento = signal(false);
  erro = signal<string | null>(null);
  erroModal = signal<string | null>(null);

  // Novo cartão
  nomeCartao = '';
  limiteTotal: number | null = null;
  diaFechamento: number | null = null;
  diaVencimento: number | null = null;

  // Nova compra
  descCompra = '';
  catCompra = '';
  valorCompra: number | null = null;
  parcelasCompra = 1;
  dataCompra = new Date().toISOString().slice(0, 10);

  //Categoria de compras
  private readonly categoriasService = inject(CategoriasService);
  categorias = signal<Categoria[]>([]);


  ngOnInit(): void {
    this.contasService.listarComSaldos().subscribe({ next: (res) => this.contas.set(res.contas) });
    this.carregarCartoes();
    this.categoriasService.listar('DESPESA').subscribe({ next: (lista) => this.categorias.set(lista) });

  }

  carregarCartoes(manterCartaoId?: string, manterFaturaId?: string): void {
    this.cartoesService.listarCartoes().subscribe({
      next: (lista) => {
        this.cartoes.set(lista);
        const alvo = manterCartaoId
          ? lista.find(c => c.id === manterCartaoId) ?? lista[0] ?? null
          : this.cartaoSelecionado()
            ? lista.find(c => c.id === this.cartaoSelecionado()!.id) ?? lista[0] ?? null
            : lista[0] ?? null;
        if (alvo) this.selecionarCartao(alvo, manterFaturaId);
      },
      error: () => this.erro.set('Erro ao carregar cartões.')
    });
  }

  selecionarCartao(cartao: Cartao, manterFaturaId?: string): void {
    this.cartaoSelecionado.set(cartao);
    this.faturaDetalhe.set(null);
    this.cartoesService.listarFaturas(cartao.id).subscribe({
      next: (lista) => {
        this.faturas.set(lista);
        if (lista.length > 0) {
          const faturaAlvo = (manterFaturaId && lista.find(f => f.id === manterFaturaId))
            || this.escolherFaturaVigente(lista);
          this.selecionarFatura(faturaAlvo.id);
        }
      },
      error: () => this.erro.set('Erro ao carregar faturas do cartão.')
    });
  }

  private escolherFaturaVigente(lista: Fatura[]): Fatura {
    const hoje = new Date();
    const anoAtual = hoje.getFullYear();
    const mesAtual = hoje.getMonth() + 1;

    const vigente = lista.find(
      f => f.anoReferencia === anoAtual && f.mesReferencia === mesAtual
    );
    if (vigente) return vigente;

    const chaveAtual = anoAtual * 100 + mesAtual;
    const proxima = lista.find(
      f => (f.anoReferencia * 100 + f.mesReferencia) >= chaveAtual
    );
    if (proxima) return proxima;

    return lista[lista.length - 1];
  }

  selecionarFatura(faturaId: string): void {
    this.cartoesService.detalharFatura(faturaId).subscribe({
      next: (detalhe) => this.faturaDetalhe.set(detalhe),
      error: () => this.erro.set('Erro ao carregar detalhes da fatura.')
    });
  }

  criarCartao(): void {
    this.erro.set(null);
    const faltando: string[] = [];
    if (!this.nomeCartao.trim()) faltando.push('Nome do cartão');
    if (!this.limiteTotal || this.limiteTotal <= 0) faltando.push('Limite total (maior que zero)');
    if (!this.diaFechamento || this.diaFechamento < 1 || this.diaFechamento > 31) faltando.push('Dia de fechamento (1 a 31)');
    if (!this.diaVencimento || this.diaVencimento < 1 || this.diaVencimento > 31) faltando.push('Dia de vencimento (1 a 31)');

    if (faltando.length > 0) {
      this.erro.set(
        faltando.length === 1
          ? `Preencha o campo obrigatório: ${faltando[0]}.`
          : `Preencha os campos obrigatórios: ${faltando.join(', ')}.`
      );
      return;
    }
    this.erro.set(null);

    this.cartoesService.criarCartao({
      nome: this.nomeCartao.trim(),
      limiteTotal: Number(this.limiteTotal),
      diaFechamento: Number(this.diaFechamento),
      diaVencimento: Number(this.diaVencimento)
    }).subscribe({
      next: (criado) => {
        this.nomeCartao = '';
        this.limiteTotal = null;
        this.diaFechamento = null;
        this.diaVencimento = null;
        this.mostrarFormCartao.set(false);
        this.carregarCartoes(criado.id);
      },
      error: (err) => this.erro.set(err.error?.detail || 'Erro ao cadastrar cartão.')
    });
  }

  lancarCompra(): void {
    const cartao = this.cartaoSelecionado();
    if (!cartao) {
      this.erro.set('Selecione um cartão antes de lançar a compra.');
      return;
    }
    const faltando: string[] = [];
    if (!this.descCompra.trim()) faltando.push('Descrição');
    if (!this.catCompra.trim()) faltando.push('Categoria');
    if (!this.valorCompra || this.valorCompra <= 0) faltando.push('Valor da compra (maior que zero)');
    if (!this.dataCompra) faltando.push('Data da compra');

    if (faltando.length > 0) {
      this.erro.set(
        faltando.length === 1
          ? `Preencha o campo obrigatório: ${faltando[0]}.`
          : `Preencha os campos obrigatórios: ${faltando.join(', ')}.`
      );
      return;
    }
    this.erro.set(null);

    this.cartoesService.lancarCompra(cartao.id, {
      descricao: this.descCompra.trim(),
      categoria: this.catCompra.trim(),
      valorTotal: Number(this.valorCompra),
      totalParcelas: Number(this.parcelasCompra) || 1,
      dataCompra: this.dataCompra
    }).subscribe({
      next: () => {
        this.descCompra = '';
        this.catCompra = '';
        this.valorCompra = null;
        this.parcelasCompra = 1;
        this.mostrarFormCompra.set(false);
        this.carregarCartoes(cartao.id);
      },
      error: (err) => this.erro.set(err.error?.detail || 'Erro ao lançar compra.')
    });
  }

  confirmarPagamentoFatura(payload: LiquidacaoPayload): void {
    const fatura = this.faturaDetalhe();
    const cartao = this.cartaoSelecionado();
    if (!fatura || !cartao) return;

    this.erroModal.set(null);
    this.cartoesService.pagarFatura(fatura.id, payload).subscribe({
      next: (atualizada) => {
        this.abrirModalPagamento.set(false);
        this.faturaDetalhe.set(atualizada);
        this.carregarCartoes(cartao.id, fatura.id);
        this.contasService.listarComSaldos().subscribe({ next: (res) => this.contas.set(res.contas) });
      },
      error: (err) => this.erroModal.set(err.error?.detail || 'Erro ao pagar fatura.')
    });
  }

  percentualUso(c: Cartao): number {
    return c.limiteTotal > 0 ? Math.min(100, Math.round((c.limiteUsado / c.limiteTotal) * 100)) : 0;
  }

  percentualFatura(f: Fatura): number {
    return f.valorTotal > 0 ? Math.min(100, Math.round((f.valorPago / f.valorTotal) * 100)) : 0;
  }

  formatarMesAno(f: Fatura): string {
    return `${String(f.mesReferencia).padStart(2, '0')}/${f.anoReferencia}`;
  }
}
