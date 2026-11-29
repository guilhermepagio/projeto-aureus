-- Schema inicial consolidado da V1 do Aureus.
-- Cria todas as tabelas, chaves estrangeiras, constraints e índices do domínio.

CREATE TABLE IF NOT EXISTS usuarios (
    id BIGSERIAL PRIMARY KEY,
    google_subject_id VARCHAR(255) NOT NULL UNIQUE,
    email VARCHAR(255),
    nome VARCHAR(255),
    foto_perfil VARCHAR(1024)
);

CREATE TABLE IF NOT EXISTS contas (
    id BIGSERIAL PRIMARY KEY,
    usuario_id VARCHAR(255) NOT NULL,
    descricao VARCHAR(20) NOT NULL,
    observacoes VARCHAR(300)
);

CREATE TABLE IF NOT EXISTS categorias (
    id BIGSERIAL PRIMARY KEY,
    usuario_id VARCHAR(255) NOT NULL,
    descricao VARCHAR(20) NOT NULL,
    observacoes VARCHAR(300)
);

CREATE TABLE IF NOT EXISTS despesas_fixas (
    id BIGSERIAL PRIMARY KEY,
    usuario_id VARCHAR(255) NOT NULL,
    descricao VARCHAR(100) NOT NULL,
    valor NUMERIC(9, 2) NOT NULL,
    conta_id BIGINT NOT NULL REFERENCES contas(id),
    categoria_id BIGINT NOT NULL REFERENCES categorias(id),
    observacoes VARCHAR(300),
    data_inicio DATE
);

CREATE TABLE IF NOT EXISTS receitas_fixas (
    id BIGSERIAL PRIMARY KEY,
    usuario_id VARCHAR(255) NOT NULL,
    descricao VARCHAR(100) NOT NULL,
    valor NUMERIC(9, 2) NOT NULL,
    conta_id BIGINT NOT NULL REFERENCES contas(id),
    categoria_id BIGINT NOT NULL REFERENCES categorias(id),
    observacoes VARCHAR(300),
    data_inicio DATE
);

CREATE TABLE IF NOT EXISTS despesas_variaveis (
    id BIGSERIAL PRIMARY KEY,
    usuario_id VARCHAR(255) NOT NULL,
    descricao VARCHAR(100) NOT NULL,
    local_compra VARCHAR(100),
    data_compra DATE,
    valor_parcela NUMERIC(9, 2) NOT NULL,
    quantidade_parcelas INTEGER NOT NULL,
    data_inicio DATE NOT NULL,
    data_fim DATE NOT NULL,
    conta_id BIGINT NOT NULL REFERENCES contas(id),
    categoria_id BIGINT NOT NULL REFERENCES categorias(id),
    observacoes VARCHAR(300)
);

CREATE TABLE IF NOT EXISTS receitas_variaveis (
    id BIGSERIAL PRIMARY KEY,
    usuario_id VARCHAR(255) NOT NULL,
    descricao VARCHAR(100) NOT NULL,
    valor_parcela NUMERIC(9, 2) NOT NULL,
    quantidade_parcelas INTEGER NOT NULL,
    data_inicio DATE NOT NULL,
    data_fim DATE NOT NULL,
    conta_id BIGINT NOT NULL REFERENCES contas(id),
    categoria_id BIGINT NOT NULL REFERENCES categorias(id),
    observacoes VARCHAR(300)
);

-- Controle persistente de idempotência para os POSTs de negócio em /api/v1 (sem FK para usuarios e sem payload/valores financeiros)
CREATE TABLE IF NOT EXISTS idempotency_keys (
    id BIGSERIAL PRIMARY KEY,
    usuario_id VARCHAR(255) NOT NULL,
    metodo VARCHAR(16) NOT NULL,
    rota VARCHAR(128) NOT NULL,
    idempotency_key VARCHAR(36) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    recurso_tipo VARCHAR(64),
    recurso_id BIGINT,
    criado_em TIMESTAMPTZ NOT NULL,
    expira_em TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_idempotency_keys_tenant_route_key UNIQUE (usuario_id, metodo, rota, idempotency_key),
    CONSTRAINT chk_idempotency_keys_status CHECK (status IN ('EM_PROCESSAMENTO', 'CONCLUIDO')),
    CONSTRAINT chk_idempotency_keys_status_recurso CHECK (
        (status = 'EM_PROCESSAMENTO' AND recurso_tipo IS NULL AND recurso_id IS NULL)
        OR (status = 'CONCLUIDO' AND recurso_tipo IS NOT NULL AND recurso_id IS NOT NULL)
    )
);

-- Índices de isolamento multi-tenant (usuario_id)
CREATE INDEX IF NOT EXISTS idx_contas_usuario_id ON contas (usuario_id);
CREATE INDEX IF NOT EXISTS idx_categorias_usuario_id ON categorias (usuario_id);

-- Índices de performance simples e compostos com tenant (usuario_id)
CREATE INDEX IF NOT EXISTS idx_despesas_fixas_data_inicio ON despesas_fixas (data_inicio);
CREATE INDEX IF NOT EXISTS idx_despesas_fixas_usuario_data_inicio ON despesas_fixas (usuario_id, data_inicio);
CREATE INDEX IF NOT EXISTS idx_receitas_fixas_data_inicio ON receitas_fixas (data_inicio);
CREATE INDEX IF NOT EXISTS idx_receitas_fixas_usuario_data_inicio ON receitas_fixas (usuario_id, data_inicio);
CREATE INDEX IF NOT EXISTS idx_despesas_variaveis_datas ON despesas_variaveis (data_inicio, data_fim);
CREATE INDEX IF NOT EXISTS idx_despesas_variaveis_usuario_datas ON despesas_variaveis (usuario_id, data_inicio, data_fim);
CREATE INDEX IF NOT EXISTS idx_receitas_variaveis_datas ON receitas_variaveis (data_inicio, data_fim);
CREATE INDEX IF NOT EXISTS idx_receitas_variaveis_usuario_datas ON receitas_variaveis (usuario_id, data_inicio, data_fim);

-- Índices de chaves estrangeiras (conta_id e categoria_id) nas tabelas de movimentação
CREATE INDEX IF NOT EXISTS idx_despesas_fixas_conta_id ON despesas_fixas (conta_id);
CREATE INDEX IF NOT EXISTS idx_despesas_fixas_categoria_id ON despesas_fixas (categoria_id);
CREATE INDEX IF NOT EXISTS idx_receitas_fixas_conta_id ON receitas_fixas (conta_id);
CREATE INDEX IF NOT EXISTS idx_receitas_fixas_categoria_id ON receitas_fixas (categoria_id);
CREATE INDEX IF NOT EXISTS idx_despesas_variaveis_conta_id ON despesas_variaveis (conta_id);
CREATE INDEX IF NOT EXISTS idx_despesas_variaveis_categoria_id ON despesas_variaveis (categoria_id);
CREATE INDEX IF NOT EXISTS idx_receitas_variaveis_conta_id ON receitas_variaveis (conta_id);
CREATE INDEX IF NOT EXISTS idx_receitas_variaveis_categoria_id ON receitas_variaveis (categoria_id);

-- Índice de expiração para limpeza periódica das chaves de idempotência
CREATE INDEX IF NOT EXISTS idx_idempotency_keys_expira_em ON idempotency_keys (expira_em);
