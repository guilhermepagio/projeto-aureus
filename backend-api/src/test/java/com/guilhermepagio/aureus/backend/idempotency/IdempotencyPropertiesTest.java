package com.guilhermepagio.aureus.backend.idempotency;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;
import org.springframework.context.annotation.Configuration;

class IdempotencyPropertiesTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
            .withUserConfiguration(PropertiesConfig.class);

    @Test
    void deveVincularPropriedadesValidasDeTtlEIntervaloDeLimpeza() {
        contextRunner
                .withPropertyValues(
                        "app.idempotency.ttl=24h",
                        "app.idempotency.cleanup-interval=12h")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    final IdempotencyProperties props = context.getBean(IdempotencyProperties.class);
                    assertThat(props.ttl()).isEqualTo(Duration.ofHours(24));
                    assertThat(props.cleanupInterval()).isEqualTo(Duration.ofHours(12));
                });
    }

    @Test
    void deveRejeitarQuandoTtlOuCleanupIntervalForemAusentes() {
        contextRunner
                .withPropertyValues("app.idempotency.cleanup-interval=24h")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(BindValidationException.class)
                            .rootCause()
                            .hasMessageContaining("app.idempotency.ttl é obrigatório");
                });

        contextRunner
                .withPropertyValues("app.idempotency.ttl=24h")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(BindValidationException.class)
                            .rootCause()
                            .hasMessageContaining("app.idempotency.cleanup-interval é obrigatório");
                });
    }

    @Test
    void deveRejeitarQuandoTtlOuCleanupIntervalForemZeroOuNegativos() {
        contextRunner
                .withPropertyValues(
                        "app.idempotency.ttl=0s",
                        "app.idempotency.cleanup-interval=24h")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(BindValidationException.class)
                            .rootCause()
                            .hasMessageContaining("app.idempotency.ttl deve ser maior que zero");
                });

        contextRunner
                .withPropertyValues(
                        "app.idempotency.ttl=-5s",
                        "app.idempotency.cleanup-interval=24h")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(BindValidationException.class)
                            .rootCause()
                            .hasMessageContaining("app.idempotency.ttl deve ser maior que zero");
                });

        contextRunner
                .withPropertyValues(
                        "app.idempotency.ttl=24h",
                        "app.idempotency.cleanup-interval=0s")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(BindValidationException.class)
                            .rootCause()
                            .hasMessageContaining("app.idempotency.cleanup-interval deve ser maior que zero");
                });

        contextRunner
                .withPropertyValues(
                        "app.idempotency.ttl=24h",
                        "app.idempotency.cleanup-interval=-10m")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(BindValidationException.class)
                            .rootCause()
                            .hasMessageContaining("app.idempotency.cleanup-interval deve ser maior que zero");
                });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(IdempotencyProperties.class)
    static class PropertiesConfig {
    }
}
