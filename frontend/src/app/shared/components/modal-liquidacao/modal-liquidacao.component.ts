import { Component, EventEmitter, Input, OnChanges, Output } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Conta } from '../../../features/contas/conta.model';

export interface LiquidacaoPayload {
  contaId: string;
  valor: number;
  data: string;
  descricao?: string;
}

@Component({
  selector: 'app-modal-liquidacao',
  standalone: true,
  imports: [CurrencyPipe, FormsModule],
  templateUrl: './modal-liquidacao.component.html',
  styleUrl: './modal-liquidacao.component.css'
})
export class ModalLiquidacaoComponent implements OnChanges {
  @Input() titulo = 'Registrar Pagamento';
  @Input() descricaoItem = '';
  @Input() valorRestante = 0;
  @Input() contas: Conta[] = [];
  @Input() erro: string | null = null;

  @Output() confirmar = new EventEmitter<LiquidacaoPayload>();
  @Output() fechar = new EventEmitter<void>();

  contaId = '';
  valor = 0;
  data = new Date().toISOString().slice(0, 10);
  descricao = '';

  ngOnChanges(): void {
    this.valor = this.valorRestante;
    if (!this.contaId && this.contas.length > 0) {
      this.contaId = this.contas[0].id;
    }
  }

  enviar(): void {
    if (!this.contaId || !this.valor || this.valor <= 0) return;
    this.confirmar.emit({
      contaId: this.contaId,
      valor: Number(this.valor),
      data: this.data,
      descricao: this.descricao.trim() || undefined
    });
  }
}