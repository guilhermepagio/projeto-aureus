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

CREATE INDEX IF NOT EXISTS idx_idempotency_keys_expira_em ON idempotency_keys (expira_em);
