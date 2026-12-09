# Fineasy

**Fineasy** é uma aplicação web full-stack para controle financeiro pessoal com suporte a múltiplas contas, cálculo dinâmico de **Saldo Geral**, lançamentos avulsos, **transferências atômicas entre contas**, **pagamentos e recebimentos parciais** em múltiplas contas e autenticação via **JWT**.

## Stack Tecnológica

- **Backend:** Java 21, Spring Boot 4, Spring Security (OAuth2 Resource Server / Nimbus JWT), Spring Data JPA, Flyway
- **Banco de Dados:** PostgreSQL 16 (via Docker) com `NUMERIC(12,2)`, `ENUM` nativos, `CHECK` constraints e `VIEW` de saldos
- **Frontend:** Angular (Standalone Components, Signals, Functional Interceptor e Route Guard)

## Funcionalidades

### MVP (v1 — Implementado)
- **Autenticação JWT:** Cadastro, login com senha criptografada (`BCrypt`), isolamento de dados por usuário e redirecionamento automático.
- **Contas e Saldo Geral:** Cadastro, edição e arquivamento de contas com saldo individual e **Saldo Geral** consolidado dinamicamente.
- **Movimentações e Extrato:** Saques e depósitos avulsos (sem vínculo), filtros por conta/tipo e estorno.
- **Transferências entre Contas:** Operação atômica que gera um par `SAIDA` + `ENTRADA` mantendo o Saldo Geral inalterado, com estorno atômico.
- **Despesas e Receitas (Pagamento Parcial):** Quitação total ou parcial usando uma ou várias contas diferentes, com barra de progresso e transição automática de status (`PENDENTE` → `PARCIAL` → `CONCLUIDA`).

### Próximos Passos (v2 — Planejado)
- **Cartões de Crédito e Faturas:** Controle de limite disponível, compras parceladas distribuídas automaticamente por ciclo de fechamento e pagamento parcial de faturas.
- **Dashboard Analítico:** Resumo mensal (entradas vs. saídas) e gráficos por categoria.

## Modelagem de Domínio (UML)

```mermaid
classDiagram
    class Usuario {
        +UUID id
        +String nome
        +String email
        +calcularSaldoGeral()
    }
    class Conta {
        +UUID id
        +String nome
        +TipoConta tipo
        +BigDecimal saldoInicial
        +Boolean incluirNoSaldoGeral
        +Boolean ativa
        +calcularSaldo()
    }
    class Movimentacao {
        +UUID id
        +TipoMovimentacao tipo
        +BigDecimal valor
        +LocalDate data
        +String descricao
        +estornar()
    }
    class Transferencia {
        +UUID id
        +BigDecimal valor
        +LocalDate data
        +executar()
        +estornar()
    }
    class Despesa {
        +UUID id
        +String descricao
        +String categoria
        +BigDecimal valorTotal
        +StatusLancamento status
        +registrarPagamento()
    }
    class Receita {
        +UUID id
        +String descricao
        +String categoria
        +BigDecimal valorPrevisto
        +StatusLancamento status
        +registrarRecebimento()
    }
    class CartaoCredito {
        +UUID id
        +String nome
        +BigDecimal limiteTotal
        +Short diaFechamento
        +Short diaVencimento
    }
    class Fatura {
        +UUID id
        +Short mesReferencia
        +Short anoReferencia
        +StatusFatura status
    }

    Usuario "1" --> "*" Conta
    Usuario "1" --> "*" CartaoCredito
    Conta "1" --> "0..*" Movimentacao
    Transferencia "1" --> "2" Movimentacao
    Movimentacao "0..*" --> "0..1" Despesa
    Movimentacao "0..*" --> "0..1" Receita
    Movimentacao "0..*" --> "0..1" Fatura
    CartaoCredito "1" --> "*" Fatura
    Fatura "1" --> "0..*" Despesa
```

## Estrutura do Monorepo

```text
controle-financas/
├── docker-compose.yml             # PostgreSQL 16 local
├── backend/                       # API REST em Java + Spring Boot
│   └── src/main/
│       ├── java/com/financas/
│       │   ├── auth/              # Login, cadastro e geração de JWT
│       │   ├── config/            # Spring Security e CORS
│       │   ├── conta/             # Contas e Saldo Geral
│       │   ├── movimentacao/      # Extrato, saques/depósitos avulsos
│       │   ├── transferencia/     # Transferências atômicas
│       │   ├── despesa/           # Despesas e pagamentos parciais
│       │   ├── receita/           # Receitas e recebimentos parciais
│       │   └── shared/            # Exceções (ProblemDetail) e helpers
│       └── resources/
│           ├── application.yml
│           └── db/migration/      # Migrações versionadas (Flyway)
└── frontend/                      # SPA em Angular
    └── src/app/
        ├── core/auth/             # AuthService, jwtInterceptor, authGuard
        ├── shared/components/     # Modal reutilizável de liquidação
        └── features/              # auth, dashboard, contas, extrato, transferencias, despesas, receitas
```

## Principais Endpoints REST (`/api/v1`)

| Método | Rota | Descrição |
| :--- | :--- | :--- |
| `POST` | `/auth/registrar` | Cadastra novo usuário e retorna JWT |
| `POST` | `/auth/login` | Autentica usuário e retorna JWT |
| `GET` | `/contas` | Lista contas ativas com saldo individual e **Saldo Geral** |
| `POST` | `/contas` | Cria nova conta |
| `PUT` | `/contas/{id}` | Atualiza dados cadastrais da conta |
| `PATCH` | `/contas/{id}/arquivar` | Arquiva conta preservando histórico |
| `GET` | `/movimentacoes` | Extrato filtrável por conta e tipo |
| `POST` | `/movimentacoes` | Registra saque ou depósito avulso |
| `DELETE` | `/movimentacoes/{id}` | Estorna movimentação |
| `GET` | `/transferencias` | Lista histórico de transferências |
| `POST` | `/transferencias` | Executa transferência atômica entre duas contas |
| `DELETE` | `/transferencias/{id}` | Estorna transferência e suas duas movimentações |
| `GET` / `POST` | `/despesas` | Lista ou cria despesas (pendentes ou pagas na hora) |
| `POST` | `/despesas/{id}/pagamentos` | Registra pagamento total ou parcial em uma conta |
| `PATCH` | `/despesas/{id}/cancelar` | Cancela despesa sem pagamentos |
| `GET` / `POST` | `/receitas` | Lista ou cria receitas |
| `POST` | `/receitas/{id}/recebimentos` | Registra recebimento total ou parcial em uma conta |
| `PATCH` | `/receitas/{id}/cancelar` | Cancela receita sem recebimentos |

## Como Rodar Localmente

### Pré-requisitos
- **Java 21 (JDK)**
- **Docker Desktop**
- **Node.js (LTS)** e **Angular CLI** (`npm install -g @angular/cli`)

### 1. Subir o PostgreSQL
Na raiz do projeto:
```bash
docker compose up -d
```

### 2. Rodar o Backend (Spring Boot)
```bash
cd backend
./mvnw spring-boot:run        # Linux / macOS
.\mvnw.cmd spring-boot:run    # Windows PowerShell
```
A API ficará disponível em `http://localhost:8080` e o Flyway aplicará as migrações automaticamente.

### 3. Rodar o Frontend (Angular)
Em outro terminal:
```bash
cd frontend
npm install
ng serve
```
Acesse `http://localhost:4200`, crie sua conta na tela inicial e comece a usar.