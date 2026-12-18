export type TipoConta = 'CORRENTE' | 'POUPANCA' | 'CARTEIRA' | 'INVESTIMENTO' | 'OUTRA';

export interface Conta {
  id: string;
  nome: string;
  tipo: TipoConta;
  saldoInicial: number;
  saldoAtual: number;
  totalCofrinhos?: number;
  saldoLivre?: number;
  incluirNoSaldoGeral: boolean;
  codigoBanco?: string | null;
  agencia?: string | null;
  numeroConta?: string | null;
  ativa: boolean;
}

export interface ContasResumo {
  saldoGeral: number;
  contas: Conta[];
}

export interface CriarContaRequest {
  nome: string;
  tipo: TipoConta;
  saldoInicial: number;
  incluirNoSaldoGeral: boolean;
  codigoBanco?: string | null;
  agencia?: string | null;
  numeroConta?: string | null;
}