CREATE TABLE orcamentos (
    id UUID PRIMARY KEY,
    usuario_id UUID NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    categoria VARCHAR(80) NOT NULL,
    valor_limite NUMERIC(12, 2) NOT NULL CHECK (valor_limite > 0),
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uk_orcamentos_usuario_categoria
    ON orcamentos (usuario_id, LOWER(categoria));