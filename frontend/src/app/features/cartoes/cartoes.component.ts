import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ContasService } from '../contas/contas.service';
import { Conta } from '../contas/conta.model';
import { Cartao, CartoesService, Fatura } from './cartoes.service';
import { LiquidacaoPayload, ModalLiquidacaoComponent } from '../../shared/components/modal-liquidacao/modal-liquidacao.component';

@Component({
  selector: 'app-cartoes',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, FormsModule, ModalLiquidacaoComponent],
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

  ngOnInit(): void {
    this.contasService.listarComSaldos().subscribe({ next: (res) => this.contas.set(res.contas) });
    this.carregarCartoes();
  }

  carregarCartoes(manterCartaoId?: string): void {
    this.cartoesService.listarCartoes().subscribe({
      next: (lista) => {
        this.cartoes.set(lista);
        const alvo = manterCartaoId
          ? lista.find(c => c.id === manterCartaoId) ?? lista[0] ?? null
          : this.cartaoSelecionado()
            ? lista.find(c => c.id === this.cartaoSelecionado()!.id) ?? lista[0] ?? null
            : lista[0] ?? null;
        if (alvo) this.selecionarCartao(alvo);
      },
      error: () => this.erro.set('Erro ao carregar cartões.')
    });
  }

  selecionarCartao(cartao: Cartao): void {
    this.cartaoSelecionado.set(cartao);
    this.faturaDetalhe.set(null);
    this.cartoesService.listarFaturas(cartao.id).subscribe({
      next: (lista) => {
        this.faturas.set(lista);
        if (lista.length > 0) this.selecionarFatura(lista[0].id);
      },
      error: () => this.erro.set('Erro ao carregar faturas do cartão.')
    });
  }

  selecionarFatura(faturaId: string): void {
    this.cartoesService.detalharFatura(faturaId).subscribe({
      next: (detalhe) => this.faturaDetalhe.set(detalhe),
      error: () => this.erro.set('Erro ao carregar detalhes da fatura.')
    });
  }

  criarCartao(): void {
    if (
      !this.nomeCartao.trim() ||
      !this.limiteTotal || this.limiteTotal <= 0 ||
      !this.diaFechamento ||
      !this.diaVencimento
    ) {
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
    if (!cartao || !this.descCompra.trim() || !this.catCompra.trim() || !this.valorCompra || this.valorCompra <= 0) return;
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
        this.carregarCartoes(cartao.id);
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