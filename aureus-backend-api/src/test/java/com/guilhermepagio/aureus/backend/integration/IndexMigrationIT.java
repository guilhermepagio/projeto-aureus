package com.guilhermepagio.aureus.backend.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.guilhermepagio.aureus.backend.BackendApplication;

/** Valida a migração inicial consolidada V1 em esquema PostgreSQL isolado. */
@Testcontainers
class IndexMigrationIT {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    private static final List<String> MOVIMENTACOES = List.of(
            "despesas_fixas", "receitas_fixas", "despesas_variaveis", "receitas_variaveis");

    private static final List<String> TABELAS_ESPERADAS = List.of(
            "usuarios", "contas", "categorias", "despesas_fixas", "receitas_fixas",
            "despesas_variaveis", "receitas_variaveis", "idempotency_keys");

    private String schema;
    private String url;

    @BeforeEach
    void criarEsquemaIsolado() throws SQLException {
        schema = "indices_" + UUID.randomUUID().toString().replace("-", "");
        try (var connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                var statement = connection.createStatement()) {
            statement.execute("CREATE SCHEMA " + schema);
        }
        url = POSTGRES.getJdbcUrl() + (POSTGRES.getJdbcUrl().contains("?") ? "&" : "?")
                + "currentSchema=" + schema;
    }

    @AfterEach
    void removerSomenteEsquemaDoCenario() throws SQLException {
        try (var connection = conectar(); var statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA " + schema + " CASCADE");
        }
    }

    @Test
    void v1ConsolidadaCriaTabelasIndicesEConstraintsSemRedundancia() throws SQLException {
        var flyway = flyway();
        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(1);
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
        assertThat(flyway.migrate().migrationsExecuted).isZero();
        assertThat(flyway.info().pending()).isEmpty();
        assertThat(flyway.info().applied()).hasSize(1);
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("1");

        for (var tabela : TABELAS_ESPERADAS) {
            assertThat(tabelaExiste(tabela)).as("Tabela esperada: " + tabela).isTrue();
        }

        verificarCatalogoIndices();
        assertThat(indiceExiste("idx_usuarios_google_subject_id")).isFalse();
        assertThat(indiceExiste("idx_idempotency_keys_expira_em")).isTrue();
        verificarIntegridadeRelacionalEIdempotencia();
    }

    @Test
    void aplicacaoSpringBootSobeComDdlValidateEUpdateNaoAlteraCatalogo() throws SQLException {
        flyway().migrate();
        var indicesAntes = resumoCatalogoIndices();

        try (var context = subirAplicacao("validate")) {
            var flywayBean = context.getBean(Flyway.class);
            assertThat(flywayBean.info().applied()).hasSize(1);
            assertThat(flywayBean.info().pending()).isEmpty();
        }

        try (var context = subirAplicacao("update")) {
            var flywayBean = context.getBean(Flyway.class);
            assertThat(flywayBean.info().applied()).hasSize(1);
            assertThat(flywayBean.info().pending()).isEmpty();
        }

        assertThat(resumoCatalogoIndices()).isEqualTo(indicesAntes);
        assertThat(indiceExiste("idx_usuarios_google_subject_id")).isFalse();
        verificarCatalogoIndices();
    }

    private org.springframework.context.ConfigurableApplicationContext subirAplicacao(String ddlAuto) {
        return new SpringApplicationBuilder(BackendApplication.class)
                .web(WebApplicationType.SERVLET)
                .run("--server.port=0",
                        "--spring.datasource.url=" + url,
                        "--spring.datasource.username=" + POSTGRES.getUsername(),
                        "--spring.datasource.password=" + POSTGRES.getPassword(),
                        "--spring.flyway.schemas=" + schema,
                        "--spring.flyway.default-schema=" + schema,
                        "--spring.jpa.hibernate.ddl-auto=" + ddlAuto,
                        "--jwt.secret=8f8a8473822a4d70b33b006a6b82b9937b8b4abcf35e408dbb0a1d4a04791e84",
                        "--app.frontend.url=http://localhost:5173",
                        "--spring.security.oauth2.client.registration.google.client-id=fake-client-id",
                        "--spring.security.oauth2.client.registration.google.client-secret=fake-client-secret");
    }

    private void verificarCatalogoIndices() throws SQLException {
        var tabelasTenant = new ArrayList<>(MOVIMENTACOES);
        tabelasTenant.addAll(List.of("contas", "categorias"));
        for (var tabela : tabelasTenant) {
            assertThat(numero("SELECT count(*) FROM pg_index i JOIN pg_attribute a "
                    + "ON a.attrelid=i.indrelid AND a.attnum=i.indkey[0] "
                    + "WHERE i.indrelid='" + tabela + "'::regclass AND i.indisvalid AND i.indisready "
                    + "AND i.indislive AND i.indpred IS NULL AND a.attname='usuario_id' "
                    + "AND i.indcollation[0]=a.attcollation")).as(tabela).isEqualTo(1);
        }
        assertThat(indiceExiste("idx_contas_usuario_id")).isTrue();
        assertThat(indiceExiste("idx_categorias_usuario_id")).isTrue();

        for (var tabela : MOVIMENTACOES) {
            String sufixo = tabela.endsWith("fixas") ? "data_inicio" : "datas";
            assertThat(indiceExiste("idx_" + tabela + "_usuario_" + sufixo)).isTrue();
            assertThat(indiceExiste("idx_" + tabela + "_" + sufixo)).isTrue();
            assertThat(indiceExiste("idx_" + tabela + "_conta_id")).as("FK conta_id em " + tabela).isTrue();
            assertThat(indiceExiste("idx_" + tabela + "_categoria_id")).as("FK categoria_id em " + tabela).isTrue();
            assertThat(numero("SELECT count(*) FROM pg_index i JOIN pg_attribute a "
                    + "ON a.attrelid=i.indrelid AND a.attnum=i.indkey[0] "
                    + "WHERE i.indrelid='" + tabela + "'::regclass AND i.indnkeyatts=1 "
                    + "AND a.attname='usuario_id'")).isZero();
        }
    }

    private void verificarIntegridadeRelacionalEIdempotencia() throws SQLException {
        executar("INSERT INTO usuarios(google_subject_id, nome) VALUES ('teste-unique', 'Original')");
        assertThat(violacao("INSERT INTO usuarios(google_subject_id) VALUES ('teste-unique')")).isEqualTo("23505");
        assertThat(numero("SELECT count(*) FROM pg_index i JOIN pg_attribute a "
                + "ON a.attrelid=i.indrelid AND a.attnum=i.indkey[0] "
                + "WHERE i.indrelid='usuarios'::regclass AND i.indisunique AND i.indisvalid "
                + "AND i.indnkeyatts=1 AND i.indnatts=1 AND a.attname='google_subject_id'")).isEqualTo(1);
        assertThat(numero("SELECT count(*) FROM pg_constraint WHERE connamespace=current_schema()::regnamespace "
                + "AND contype='f' AND convalidated")).isEqualTo(8);

        executar("INSERT INTO contas(id,usuario_id,descricao) VALUES (10,'tenant-a','Conta A')");
        executar("INSERT INTO categorias(id,usuario_id,descricao) VALUES (20,'tenant-a','Categoria A')");
        for (var tabela : MOVIMENTACOES) {
            String valores = tabela.endsWith("fixas") ? "valor" : "valor_parcela,quantidade_parcelas,data_fim";
            String dados = tabela.endsWith("fixas") ? "123.45" : "123.45,3,DATE '2026-12-01'";
            executar("INSERT INTO " + tabela + "(usuario_id,descricao,conta_id,categoria_id,data_inicio," + valores
                    + ") VALUES ('tenant-a','Original',10,20,DATE '2026-10-01'," + dados + ")");
            assertThat(violacao("DELETE FROM contas WHERE id=10")).isEqualTo("23503");
            assertThat(violacao("DELETE FROM categorias WHERE id=20")).isEqualTo("23503");
            assertThat(violacao("UPDATE " + tabela + " SET conta_id=9999")).isEqualTo("23503");
            assertThat(violacao("UPDATE " + tabela + " SET categoria_id=9999")).isEqualTo("23503");
        }

        assertThat(violacao("INSERT INTO idempotency_keys(usuario_id,metodo,rota,idempotency_key,"
                + "request_hash,status,recurso_tipo,recurso_id,criado_em,expira_em) VALUES "
                + "('tenant-a','POST','/api/v1/contas','00000000-0000-0000-0000-000000000001',"
                + "'hash','CONCLUIDO',NULL,NULL,now(),now() + interval '1 day')")).isEqualTo("23514");
    }

    private String resumoCatalogoIndices() throws SQLException {
        return texto("SELECT string_agg(pg_get_indexdef(i.indexrelid) || ':' || i.indisvalid "
                + "|| ':' || i.indisready || ':' || i.indcollation::text, ';' ORDER BY c.relname) "
                + "FROM pg_index i JOIN pg_class c ON c.oid=i.indexrelid "
                + "WHERE c.relnamespace=current_schema()::regnamespace");
    }

    private String violacao(String sql) {
        return assertThrows(SQLException.class, () -> executar(sql)).getSQLState();
    }

    private boolean tabelaExiste(String nome) throws SQLException {
        return numero("SELECT count(*) FROM information_schema.tables WHERE table_schema=current_schema() "
                + "AND table_name='" + nome + "'") == 1;
    }

    private boolean indiceExiste(String nome) throws SQLException {
        return numero("SELECT count(*) FROM pg_class WHERE relnamespace=current_schema()::regnamespace "
                + "AND relkind='i' AND relname='" + nome + "'") == 1;
    }

    private Flyway flyway() {
        return Flyway.configure().dataSource(url, POSTGRES.getUsername(), POSTGRES.getPassword())
                .schemas(schema).defaultSchema(schema).locations("classpath:db/migration").load();
    }

    private Connection conectar() throws SQLException {
        return DriverManager.getConnection(url, POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    private void executar(String sql) throws SQLException {
        try (var connection = conectar(); var statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private String texto(String sql) throws SQLException {
        try (var connection = conectar(); var statement = connection.createStatement();
                var result = statement.executeQuery(sql)) {
            assertThat(result.next()).isTrue();
            return result.getString(1);
        }
    }

    private long numero(String sql) throws SQLException {
        return Long.parseLong(texto(sql));
    }
}
