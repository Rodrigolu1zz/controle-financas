CREATE TABLE cofrinhos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id UUID NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    conta_id UUID NOT NULL REFERENCES contas(id) ON DELETE CASCADE,
    nome VARCHAR(100) NOT NULL,
    meta_valor NUMERIC(12, 2),
    data_meta DATE,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_cofrinhos_conta ON cofrinhos (conta_id) WHERE ativo = TRUE;

CREATE TABLE movimentacoes_cofrinho (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cofrinho_id UUID NOT NULL REFERENCES cofrinhos(id) ON DELETE CASCADE,
    tipo VARCHAR(15) NOT NULL CHECK (tipo IN ('DEPOSITO', 'RESGATE', 'RENDIMENTO')),
    valor NUMERIC(12, 2) NOT NULL CHECK (valor > 0),
    data DATE NOT NULL,
    observacao VARCHAR(200),
    movimentacao_id UUID REFERENCES movimentacoes(id) ON DELETE SET NULL,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_mov_cofrinho_cofrinho
    ON movimentacoes_cofrinho (cofrinho_id, data DESC, criado_em DESC);