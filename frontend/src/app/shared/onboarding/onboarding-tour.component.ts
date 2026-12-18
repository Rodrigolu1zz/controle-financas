import { Component, ElementRef, ViewChild, computed, effect, input, output, signal, untracked } from '@angular/core';

interface PassoTour {
  seletor?: string;
  noMenuLateral?: boolean;
  etiqueta: string;
  titulo: string;
  descricao: string;
  dica: string;
}

interface Retangulo {
  top: number;
  left: number;
  width: number;
  height: number;
}

const PASSOS_TOUR: PassoTour[] = [
  {
    etiqueta: 'Boas-vindas',
    titulo: 'Bem-vindo ao Fineasy!',
    descricao: 'Em menos de 1 minuto você vai conhecer todas as ferramentas para organizar contas, cartões, despesas, receitas, orçamentos e previsões em um só lugar.',
    dica: 'Você pode navegar usando as setas do teclado ou pular quando quiser.'
  },
  {
    seletor: '[data-tour="saldo-topo"]',
    etiqueta: 'Saldo em tempo real',
    titulo: 'Saldo consolidado e modo privacidade',
    descricao: 'Aqui aparece o saldo total somado das suas contas ativas, atualizado automaticamente a cada lançamento.',
    dica: 'Clique no ícone de olho para ocultar o saldo quando estiver usando o sistema perto de outras pessoas.'
  },
  {
    seletor: '[data-tour="nav-inicio"]',
    noMenuLateral: true,
    etiqueta: 'Dashboard',
    titulo: 'Início: resumo, previsão e insights',
    descricao: 'Sua central financeira: acompanhe entradas, saídas, gráficos, o saldo previsto para o fim do mês, projeção de fluxo de caixa dos próximos 3 meses, orçamentos e alertas automáticos.',
    dica: 'Comece cadastrando suas contas bancárias ou carteira no botão "+ Nova Conta" no topo do Início.'
  },
  {
    seletor: '[data-tour="minhas-contas"]',
    etiqueta: 'Cofrinhos',
    titulo: 'Cofrinhos e metas dentro das contas',
    descricao: 'Clique em qualquer conta em "Minhas Contas" para criar cofrinhos (como Reserva de Emergência ou Viagem), definir metas, transferir dinheiro do saldo livre para guardar, resgatar quando precisar e lançar rendimentos.',
    dica: 'Guardar ou resgatar de um cofrinho não entra como despesa nem receita, mantendo seus gráficos e orçamentos sempre exatos.'
  },
  {
    seletor: '[data-tour="nav-extrato"]',
    noMenuLateral: true,
    etiqueta: 'Movimentações',
    titulo: 'Extrato completo',
    descricao: 'Veja todo o histórico de entradas, saídas e transferências, filtre por mês, conta ou tipo, faça lançamentos avulsos (saques/depósitos) e estorne movimentações se precisar.',
    dica: 'Use o seletor de mês no topo do extrato para navegar rapidamente entre períodos.'
  },
  {
    seletor: '[data-tour="nav-importacao"]',
    noMenuLateral: true,
    etiqueta: 'Agilidade',
    titulo: 'Importar Extrato (OFX e CSV)',
    descricao: 'Envie o extrato exportado do seu banco (.ofx ou .csv) para lançar dezenas de movimentações de uma vez, com pré-visualização, proteção contra duplicidades e categorização automática.',
    dica: 'Clique em "Vincular dados bancários" dentro dessa tela para o Fineasy reconhecer sua conta automaticamente no OFX.'
  },
  {
    seletor: '[data-tour="nav-cartoes"]',
    noMenuLateral: true,
    etiqueta: 'Crédito',
    titulo: 'Cartões de Crédito e Faturas',
    descricao: 'Cadastre seus cartões com limite, dia de fechamento e vencimento. Compras parceladas são distribuídas automaticamente nas faturas certas, e ao pagar a fatura as despesas são quitadas juntas.',
    dica: 'A fatura do mês atual é aberta automaticamente ao selecionar um cartão.'
  },
  {
    seletor: '[data-tour="nav-transferencias"]',
    noMenuLateral: true,
    etiqueta: 'Entre contas',
    titulo: 'Transferências',
    descricao: 'Transfira dinheiro entre suas próprias contas (por exemplo, da Conta Corrente para a Poupança) mantendo os dois saldos corretos sem contar como gasto nem receita do mês.',
    dica: 'Transferências aparecem identificadas no Extrato e podem ser estornadas em um clique.'
  },
  {
    seletor: '[data-tour="nav-despesas"]',
    noMenuLateral: true,
    etiqueta: 'Contas a pagar',
    titulo: 'Despesas',
    descricao: 'Controle boletos, compras e contas a pagar com data de vencimento. Você pode dar baixa total ou parcial, editar lançamentos e filtrar por mês ou categoria.',
    dica: 'A barra colorida mostra na hora o que já foi pago (verde) e o que falta pagar (vermelho).'
  },
  {
    seletor: '[data-tour="nav-receitas"]',
    noMenuLateral: true,
    etiqueta: 'Valores a receber',
    titulo: 'Receitas',
    descricao: 'Registre salário, trabalhos extras, reembolsos e demais entradas previstas. Conforme o dinheiro cair na conta, basta registrar o recebimento.',
    dica: 'Receitas pendentes entram automaticamente no cálculo da previsão de saldo no Dashboard.'
  },
  {
    seletor: '[data-tour="nav-recorrencias"]',
    noMenuLateral: true,
    etiqueta: 'Automação',
    titulo: 'Lançamentos Recorrentes',
    descricao: 'Automatize contas fixas e receitas mensais (aluguel, internet, assinaturas, salário). O Fineasy cria os próximos meses automaticamente para você.',
    dica: 'Você também pode marcar "Repetir todo mês" direto ao criar uma nova Despesa ou Receita.'
  },
  {
    seletor: '[data-tour="nav-categorias"]',
    noMenuLateral: true,
    etiqueta: 'Planejamento',
    titulo: 'Categorias e Orçamento Mensal',
    descricao: 'Personalize suas categorias de despesas e receitas. Nas categorias de despesa, clique em "Limite" para definir um orçamento mensal e acompanhar a barra de consumo no Dashboard.',
    dica: 'Quando você atingir 80% ou ultrapassar o limite de uma categoria, um alerta aparece nos Insights.'
  },
  {
    seletor: '[data-tour="tema"]',
    noMenuLateral: true,
    etiqueta: 'Personalização',
    titulo: 'Modo Claro e Modo Escuro',
    descricao: 'Prefere trabalhar com a tela escura? Alterne entre o modo claro e o modo escuro a qualquer momento por aqui.',
    dica: 'Sua escolha fica salva automaticamente no navegador.'
  },
  {
    seletor: '[data-tour="perfil"]',
    etiqueta: 'Tudo pronto!',
    titulo: 'Seu perfil e acesso ao manual',
    descricao: 'Neste menu você pode trocar sua senha, sair da conta e abrir este Manual Interativo novamente sempre que quiser relembrar alguma função.',
    dica: 'Pronto para começar? Clique em "Começar a usar" e cadastre sua primeira conta!'
  }
];

@Component({
  selector: 'app-onboarding-tour',
  standalone: true,
  templateUrl: './onboarding-tour.component.html',
  styleUrl: './onboarding-tour.component.css',
  host: {
    '(window:resize)': 'atualizarPosicao()',
    '(window:scroll)': 'atualizarPosicao()',
    '(document:keydown)': 'aoTeclar($event)'
  }
})
export class OnboardingTourComponent {
  @ViewChild('tourCard') tourCard?: ElementRef<HTMLElement>;

  aberto = input<boolean>(false);
  fechar = output<boolean>();
  abrirSidebar = output<boolean>();

  readonly passos = PASSOS_TOUR;
  indice = signal(0);
  alvoRect = signal<Retangulo | null>(null);
  cardEstilo = signal<Record<string, string>>({});

  readonly passoAtual = computed(() => this.passos[this.indice()]);
  readonly progresso = computed(() => Math.round(((this.indice() + 1) / this.passos.length) * 100));
  readonly ehPrimeiro = computed(() => this.indice() === 0);
  readonly ehUltimo = computed(() => this.indice() === this.passos.length - 1);

  constructor() {
    effect(() => {
      const estaAberto = this.aberto();
      untracked(() => {
        if (estaAberto) {
          this.indice.set(0);
          this.sincronizarPasso();
        } else {
          this.alvoRect.set(null);
        }
      });
    });
  }

  anterior(): void {
    if (this.indice() > 0) {
      this.indice.update(i => i - 1);
      this.sincronizarPasso();
    }
  }

  proximo(): void {
    if (this.ehUltimo()) {
      this.concluir();
      return;
    }
    this.indice.update(i => i + 1);
    this.sincronizarPasso();
  }

  pular(): void {
    this.abrirSidebar.emit(false);
    this.fechar.emit(true);
  }

  concluir(): void {
    this.abrirSidebar.emit(false);
    this.fechar.emit(true);
  }

  aoTeclar(event: KeyboardEvent): void {
    if (!this.aberto()) return;
    if (event.key === 'Escape') {
      event.preventDefault();
      this.pular();
    } else if (event.key === 'ArrowRight' || event.key === 'Enter') {
      event.preventDefault();
      this.proximo();
    } else if (event.key === 'ArrowLeft') {
      event.preventDefault();
      this.anterior();
    }
  }

  private sincronizarPasso(): void {
    const passo = this.passos[this.indice()];
    const ehMobile = document.documentElement.clientWidth <= 900;

    if (ehMobile) {
      this.abrirSidebar.emit(!!passo.noMenuLateral);
    }

    setTimeout(() => {
      this.atualizarPosicao();
      requestAnimationFrame(() => this.atualizarPosicao());
    }, ehMobile ? 220 : 60);
  }

  atualizarPosicao(): void {
    if (!this.aberto()) return;
    const passo = this.passos[this.indice()];
    const vw = document.documentElement.clientWidth;
    const vh = document.documentElement.clientHeight;
    const margem = 24;
    const cardW = Math.min(380, vw - margem * 2);

    const cardRect = this.tourCard?.nativeElement.getBoundingClientRect();
    const realW = cardRect && cardRect.width > 0 ? Math.min(cardRect.width, vw - margem * 2) : cardW;
    const realH = cardRect && cardRect.height > 0 ? Math.min(cardRect.height, vh - margem * 2) : 340;

    const limitarTop = (y: number) => Math.max(margem, Math.min(y, vh - realH - margem));
    const limitarLeft = (x: number) => Math.max(margem, Math.min(x, vw - realW - margem));

    if (!passo.seletor) {
      this.alvoRect.set(null);
      this.cardEstilo.set({
        top: `${limitarTop((vh - realH) / 2)}px`,
        left: `${limitarLeft((vw - realW) / 2)}px`,
        width: `${cardW}px`
      });
      return;
    }

    const el = document.querySelector(passo.seletor) as HTMLElement | null;
    if (!el) {
      this.alvoRect.set(null);
      this.cardEstilo.set({
        top: `${limitarTop((vh - realH) / 2)}px`,
        left: `${limitarLeft((vw - realW) / 2)}px`,
        width: `${cardW}px`
      });
      return;
    }

    el.scrollIntoView({ block: 'nearest', inline: 'nearest' });
    const r = el.getBoundingClientRect();
    const pad = 6;
    const rect: Retangulo = {
      top: Math.max(4, r.top - pad),
      left: Math.max(4, r.left - pad),
      width: r.width + pad * 2,
      height: r.height + pad * 2
    };
    this.alvoRect.set(rect);

    let top: number;
    let left: number;

    if (passo.noMenuLateral && vw > 900) {
      left = limitarLeft(rect.left + rect.width + 18);
      top = limitarTop(rect.top + rect.height / 2 - realH / 2);
    } else if (rect.top + rect.height + realH + margem + 12 <= vh) {
      top = limitarTop(rect.top + rect.height + 16);
      left = limitarLeft(rect.left + rect.width - realW);
    } else if (rect.top - realH - margem - 12 >= 0) {
      top = limitarTop(rect.top - realH - 16);
      left = limitarLeft(rect.left + rect.width / 2 - realW / 2);
    } else {
      top = limitarTop((vh - realH) / 2);
      left = limitarLeft((vw - realW) / 2);
    }

    this.cardEstilo.set({
      top: `${top}px`,
      left: `${left}px`,
      width: `${cardW}px`
    });
  }
}