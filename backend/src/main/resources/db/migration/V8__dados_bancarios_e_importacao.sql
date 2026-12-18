ALTER TABLE contas
    ADD COLUMN codigo_banco VARCHAR(10),
    ADD COLUMN agencia VARCHAR(20),
    ADD COLUMN numero_conta VARCHAR(30);

ALTER TABLE movimentacoes
    ADD COLUMN hash_externo VARCHAR(120);

CREATE UNIQUE INDEX uq_movimentacoes_conta_hash_externo
    ON movimentacoes (conta_id, hash_externo)
    WHERE hash_externo IS NOT NULL;

CREATE TABLE regras_categorizacao (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id UUID NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    padrao_texto VARCHAR(120) NOT NULL,
    categoria VARCHAR(80) NOT NULL,
    tipo VARCHAR(15) NOT NULL CHECK (tipo IN ('ENTRADA', 'SAIDA')),
    criado_em TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uq_regras_cat_usuario_tipo_padrao
    ON regras_categorizacao (usuario_id, tipo, LOWER(padrao_texto));