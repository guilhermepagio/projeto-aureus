-- Cria índices B-tree simples nas 8 chaves estrangeiras de conta_id e categoria_id das tabelas de movimentação
CREATE INDEX IF NOT EXISTS idx_despesas_fixas_conta_id ON despesas_fixas (conta_id);
CREATE INDEX IF NOT EXISTS idx_despesas_fixas_categoria_id ON despesas_fixas (categoria_id);
CREATE INDEX IF NOT EXISTS idx_receitas_fixas_conta_id ON receitas_fixas (conta_id);
CREATE INDEX IF NOT EXISTS idx_receitas_fixas_categoria_id ON receitas_fixas (categoria_id);
CREATE INDEX IF NOT EXISTS idx_despesas_variaveis_conta_id ON despesas_variaveis (conta_id);
CREATE INDEX IF NOT EXISTS idx_despesas_variaveis_categoria_id ON despesas_variaveis (categoria_id);
CREATE INDEX IF NOT EXISTS idx_receitas_variaveis_conta_id ON receitas_variaveis (conta_id);
CREATE INDEX IF NOT EXISTS idx_receitas_variaveis_categoria_id ON receitas_variaveis (categoria_id);
