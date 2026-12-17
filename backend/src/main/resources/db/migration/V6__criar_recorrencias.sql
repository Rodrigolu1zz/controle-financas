CREATE TABLE recorrencias (
    id UUID PRIMARY KEY,
    usuario_id UUID NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('DESPESA', 'RECEITA')),
    descricao VARCHAR(200) NOT NULL,
    categoria VARCHAR(80) NOT NULL,
    valor NUMERIC(12, 2) NOT NULL CHECK (valor > 0),
    dia_vencimento SMALLINT NOT NULL CHECK (dia_vencimento BETWEEN 1 AND 31),
    data_inicio DATE NOT NULL,
    data_fim DATE,
    ativa BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_recorrencias_usuario_tipo
    ON recorrencias (usuario_id, tipo);

ALTER TABLE despesas
    ADD COLUMN recorrencia_id UUID REFERENCES recorrencias(id) ON DELETE SET NULL,
    ADD COLUMN competencia_ano SMALLINT,
    ADD COLUMN competencia_mes SMALLINT;

CREATE UNIQUE INDEX uk_despesas_recorrencia_competencia
    ON despesas (recorrencia_id, competencia_ano, competencia_mes)
    WHERE recorrencia_id IS NOT NULL;

ALTER TABLE receitas
    ADD COLUMN recorrencia_id UUID REFERENCES recorrencias(id) ON DELETE SET NULL,
    ADD COLUMN competencia_ano SMALLINT,
    ADD COLUMN competencia_mes SMALLINT;

CREATE UNIQUE INDEX uk_receitas_recorrencia_competencia
    ON receitas (recorrencia_id, competencia_ano, competencia_mes)
    WHERE recorrencia_id IS NOT NULL;