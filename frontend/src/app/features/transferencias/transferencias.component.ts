import { Component, OnInit, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ContasService } from '../contas/contas.service';
import { Conta } from '../contas/conta.model';
import { Transferencia, TransferenciasService } from './transferencias.service';

@Component({
  selector: 'app-transferencias',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, FormsModule],
  templateUrl: './transferencias.component.html',
  styleUrl: './transferencias.component.css'
})
export class TransferenciasComponent implements OnInit {
  private readonly transfService = inject(TransferenciasService);
  private readonly contasService = inject(ContasService);

  contas = signal<Conta[]>([]);
  transferencias = signal<Transferencia[]>([]);
  erro = signal<string | null>(null);
  sucesso = signal<string | null>(null);

  contaOrigemId = '';
  contaDestinoId = '';
  valor: number | null = null;
  data = new Date().toISOString().slice(0, 10);
  descricao = '';

  ngOnInit(): void {
    this.carregarTudo();
  }

  carregarTudo(): void {
    this.contasService.listarComSaldos().subscribe({
      next: (res) => {
        this.contas.set(res.contas);
        if (!this.contaOrigemId && res.contas.length > 0) this.contaOrigemId = res.contas[0].id;
        if (!this.contaDestinoId && res.contas.length > 1) this.contaDestinoId = res.contas[1].id;
      }
    });
    this.transfService.listar().subscribe({
      next: (lista) => this.transferencias.set(lista),
      error: () => this.erro.set('Erro ao carregar transferências.')
    });
  }

  transferir(): void {
    this.erro.set(null);
    this.sucesso.set(null);

    const faltando: string[] = [];
    if (!this.contaOrigemId) faltando.push('Conta de origem');
    if (!this.contaDestinoId) faltando.push('Conta de destino');
    if (!this.valor || this.valor <= 0) faltando.push('Valor (maior que zero)');
    if (!this.data) faltando.push('Data');

    if (faltando.length > 0) {
      this.erro.set(
        faltando.length === 1
          ? `Preencha o campo obrigatório: ${faltando[0]}.`
          : `Preencha os campos obrigatórios: ${faltando.join(', ')}.`
      );
      return;
    }

    if (this.contaOrigemId === this.contaDestinoId) {
      this.erro.set('A conta de destino deve ser diferente da conta de origem.');
      return;
    }

    this.transfService.executar({
      contaOrigemId: this.contaOrigemId,
      contaDestinoId: this.contaDestinoId,
      valor: Number(this.valor),
      data: this.data,
      descricao: this.descricao.trim() || undefined
    }).subscribe({
      next: () => {
        this.valor = null;
        this.descricao = '';
        this.sucesso.set('Transferência realizada! Saldos atualizados.');
        this.carregarTudo();
      },
      error: (err) => this.erro.set(err.error?.detail || 'Erro ao executar transferência.')
    });
  }

  estornar(id: string): void {
    if (!confirm('Estornar esta transferência? Ambas as movimentações serão removidas.')) return;
    this.transfService.estornar(id).subscribe({
      next: () => {
        this.sucesso.set('Transferência estornada com sucesso.');
        this.carregarTudo();
      },
      error: (err) => this.erro.set(err.error?.detail || 'Erro ao estornar transferência.')
    });
  }

  nomeDaConta(id: string): string {
    return this.contas().find(c => c.id === id)?.nome ?? 'Conta';
  }
}