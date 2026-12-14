CREATE TABLE categorias (
    id UUID PRIMARY KEY,
    usuario_id UUID NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    nome VARCHAR(60) NOT NULL,
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('DESPESA', 'RECEITA')),
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uk_categorias_usuario_tipo_nome
    ON categorias (usuario_id, tipo, LOWER(nome));

CREATE INDEX idx_categorias_usuario_tipo
    ON categorias (usuario_id, tipo);