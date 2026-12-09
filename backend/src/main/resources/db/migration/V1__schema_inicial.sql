CREATE TYPE tipo_conta AS ENUM (
    'CORRENTE', 'POUPANCA', 'CARTEIRA', 'INVESTIMENTO', 'OUTRA'
);

CREATE TYPE tipo_movimentacao AS ENUM ('ENTRADA', 'SAIDA');

CREATE TYPE status_lancamento AS ENUM (
    'PENDENTE', 'PARCIAL', 'CONCLUIDA', 'CANCELADA'
);

CREATE TYPE status_fatura AS ENUM (
    'ABERTA', 'FECHADA', 'PARCIAL', 'PAGA'
);

CREATE TABLE usuarios (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nome       VARCHAR(120) NOT NULL,
    email      VARCHAR(255) NOT NULL UNIQUE,
    criado_em  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE contas (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id             UUID           NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    nome                   VARCHAR(100)   NOT NULL,
    tipo                   tipo_conta     NOT NULL DEFAULT 'CORRENTE',
    saldo_inicial          NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    incluir_no_saldo_geral BOOLEAN        NOT NULL DEFAULT TRUE,
    ativa                  BOOLEAN        NOT NULL DEFAULT TRUE,
    criado_em              TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE TABLE cartoes_credito (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id     UUID           NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    nome           VARCHAR(100)   NOT NULL,
    limite_total   NUMERIC(12, 2) NOT NULL CHECK (limite_total > 0),
    dia_fechamento SMALLINT       NOT NULL CHECK (dia_fechamento BETWEEN 1 AND 31),
    dia_vencimento SMALLINT       NOT NULL CHECK (dia_vencimento BETWEEN 1 AND 31),
    ativo          BOOLEAN        NOT NULL DEFAULT TRUE,
    criado_em      TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE TABLE faturas (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cartao_id       UUID          NOT NULL REFERENCES cartoes_credito(id) ON DELETE CASCADE,
    mes_referencia  SMALLINT      NOT NULL CHECK (mes_referencia BETWEEN 1 AND 12),
    ano_referencia  SMALLINT      NOT NULL CHECK (ano_referencia >= 2000),
    data_fechamento DATE          NOT NULL,
    data_vencimento DATE          NOT NULL,
    status          status_fatura NOT NULL DEFAULT 'ABERTA',
    UNIQUE (cartao_id, ano_referencia, mes_referencia)
);

CREATE TABLE despesas (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id      UUID              NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    fatura_id       UUID              REFERENCES faturas(id) ON DELETE RESTRICT,
    descricao       VARCHAR(200)      NOT NULL,
    categoria       VARCHAR(80)       NOT NULL,
    valor_total     NUMERIC(12, 2)    NOT NULL CHECK (valor_total > 0),
    data_vencimento DATE              NOT NULL,
    parcela_atual   SMALLINT,
    total_parcelas  SMALLINT,
    status          status_lancamento NOT NULL DEFAULT 'PENDENTE',
    criado_em       TIMESTAMPTZ       NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_despesa_parcelas CHECK (
        (parcela_atual IS NULL AND total_parcelas IS NULL) OR
        (parcela_atual >= 1 AND total_parcelas >= parcela_atual)
    )
);

CREATE TABLE receitas (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id     UUID              NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    descricao      VARCHAR(200)      NOT NULL,
    categoria      VARCHAR(80)       NOT NULL,
    valor_previsto NUMERIC(12, 2)    NOT NULL CHECK (valor_previsto > 0),
    data_prevista  DATE              NOT NULL,
    status         status_lancamento NOT NULL DEFAULT 'PENDENTE',
    criado_em      TIMESTAMPTZ       NOT NULL DEFAULT NOW()
);

CREATE TABLE transferencias (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id       UUID           NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    conta_origem_id  UUID           NOT NULL REFERENCES contas(id) ON DELETE RESTRICT,
    conta_destino_id UUID           NOT NULL REFERENCES contas(id) ON DELETE RESTRICT,
    valor            NUMERIC(12, 2) NOT NULL CHECK (valor > 0),
    data             DATE           NOT NULL,
    descricao        VARCHAR(200),
    criado_em        TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_transferencia_contas_distintas CHECK (conta_origem_id <> conta_destino_id)
);

CREATE TABLE movimentacoes (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    conta_id         UUID              NOT NULL REFERENCES contas(id) ON DELETE RESTRICT,
    tipo             tipo_movimentacao NOT NULL,
    valor            NUMERIC(12, 2)    NOT NULL CHECK (valor > 0),
    data             DATE              NOT NULL,
    descricao        VARCHAR(200),
    despesa_id       UUID              REFERENCES despesas(id) ON DELETE RESTRICT,
    receita_id       UUID              REFERENCES receitas(id) ON DELETE RESTRICT,
    fatura_id        UUID              REFERENCES faturas(id) ON DELETE RESTRICT,
    transferencia_id UUID              REFERENCES transferencias(id) ON DELETE CASCADE,
    criado_em        TIMESTAMPTZ       NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_mov_vinculo_exclusivo CHECK (
        num_nonnulls(despesa_id, receita_id, fatura_id, transferencia_id) <= 1
    ),
    CONSTRAINT chk_mov_direcao_coerente CHECK (
        (despesa_id IS NULL OR tipo = 'SAIDA') AND
        (fatura_id  IS NULL OR tipo = 'SAIDA') AND
        (receita_id IS NULL OR tipo = 'ENTRADA')
    ),
    CONSTRAINT uq_mov_transferencia_tipo UNIQUE (transferencia_id, tipo)
);

CREATE INDEX idx_mov_conta_data  ON movimentacoes (conta_id, data DESC);
CREATE INDEX idx_mov_despesa     ON movimentacoes (despesa_id) WHERE despesa_id IS NOT NULL;
CREATE INDEX idx_mov_receita     ON movimentacoes (receita_id) WHERE receita_id IS NOT NULL;
CREATE INDEX idx_mov_fatura      ON movimentacoes (fatura_id)  WHERE fatura_id  IS NOT NULL;
CREATE INDEX idx_despesas_fatura ON despesas (fatura_id)       WHERE fatura_id  IS NOT NULL;

CREATE VIEW vw_saldos_contas AS
SELECT
    c.id AS conta_id,
    c.usuario_id,
    c.nome,
    c.incluir_no_saldo_geral,
    c.saldo_inicial + COALESCE(
        SUM(CASE WHEN m.tipo = 'ENTRADA' THEN m.valor ELSE -m.valor END),
        0.00
    ) AS saldo_atual
FROM contas c
LEFT JOIN movimentacoes m ON m.conta_id = c.id
WHERE c.ativa = TRUE
GROUP BY c.id;