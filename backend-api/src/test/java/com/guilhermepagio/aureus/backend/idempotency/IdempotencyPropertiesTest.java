package com.guilhermepagio.aureus.backend.idempotency;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Map;
import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.core.io.ClassPathResource;

class IdempotencyPropertiesTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
            .withUserConfiguration(PropertiesConfig.class);

    @Test
    void deveVincularPropriedadesValidasDeTtlIntervaloDeLimpezaELease() {
        contextRunner
                .withPropertyValues(
                        "app.idempotency.ttl=24h",
                        "app.idempotency.cleanup-interval=12h",
                        "app.idempotency.in-progress-lease=5m")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    final IdempotencyProperties props = context.getBean(IdempotencyProperties.class);
                    assertThat(props.ttl()).isEqualTo(Duration.ofHours(24));
                    assertThat(props.cleanupInterval()).isEqualTo(Duration.ofHours(12));
                    assertThat(props.inProgressLease()).isEqualTo(Duration.ofMinutes(5));
                });

        contextRunner
                .withPropertyValues(
                        "app.idempotency.ttl=1ms",
                        "app.idempotency.cleanup-interval=1ms",
                        "app.idempotency.in-progress-lease=1ms")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    final IdempotencyProperties props = context.getBean(IdempotencyProperties.class);
                    assertThat(props.ttl()).isEqualTo(Duration.ofMillis(1));
                    assertThat(props.cleanupInterval()).isEqualTo(Duration.ofMillis(1));
                    assertThat(props.inProgressLease()).isEqualTo(Duration.ofMillis(1));
                });
    }

    @Test
    void deveCarregarPadroesESobrescreverViaVariaveisDeAmbienteEmApplicationYaml() {
        final YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yaml"));
        final Properties rawProps = yaml.getObject();
        assertThat(rawProps).isNotNull();
        assertThat(rawProps.getProperty("app.idempotency.ttl")).isEqualTo("${IDEMPOTENCY_TTL:24h}");
        assertThat(rawProps.getProperty("app.idempotency.cleanup-interval"))
                .isEqualTo("${IDEMPOTENCY_CLEANUP_INTERVAL:24h}");
        assertThat(rawProps.getProperty("app.idempotency.in-progress-lease"))
                .isEqualTo("${IDEMPOTENCY_IN_PROGRESS_LEASE:5m}");

        contextRunner
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    final IdempotencyProperties props = context.getBean(IdempotencyProperties.class);
                    assertThat(props.ttl()).isEqualTo(Duration.ofHours(24));
                    assertThat(props.cleanupInterval()).isEqualTo(Duration.ofHours(24));
                    assertThat(props.inProgressLease()).isEqualTo(Duration.ofMinutes(5));
                });

        contextRunner
                .withInitializer(context -> {
                    context.getEnvironment().getPropertySources().addFirst(new SystemEnvironmentPropertySource(
                            "testEnv",
                            Map.of(
                                    "IDEMPOTENCY_TTL", "48h",
                                    "IDEMPOTENCY_CLEANUP_INTERVAL", "6h",
                                    "IDEMPOTENCY_IN_PROGRESS_LEASE", "2m"
                            )));
                    new ConfigDataApplicationContextInitializer().initialize(context);
                })
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    final IdempotencyProperties props = context.getBean(IdempotencyProperties.class);
                    assertThat(props.ttl()).isEqualTo(Duration.ofHours(48));
                    assertThat(props.cleanupInterval()).isEqualTo(Duration.ofHours(6));
                    assertThat(props.inProgressLease()).isEqualTo(Duration.ofMinutes(2));
                });
    }

    @Test
    void deveRejeitarQuandoTtlOuCleanupIntervalOuLeaseForemAusentes() {
        contextRunner.run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure())
                    .hasRootCauseInstanceOf(BindValidationException.class);
        });

        assertValidationFailure(
                "app.idempotency.ttl é obrigatório",
                "app.idempotency.cleanup-interval=24h",
                "app.idempotency.in-progress-lease=5m");
        assertValidationFailure(
                "app.idempotency.cleanup-interval é obrigatório",
                "app.idempotency.ttl=24h",
                "app.idempotency.in-progress-lease=5m");
        assertValidationFailure(
                "app.idempotency.in-progress-lease é obrigatório",
                "app.idempotency.ttl=24h",
                "app.idempotency.cleanup-interval=24h");
    }

    @Test
    void deveRejeitarQuandoTtlOuCleanupIntervalOuLeaseForemZeroNegativosOuAbaixoDeUmMilissegundo() {
        assertValidationFailure(
                "app.idempotency.ttl deve ser maior que zero",
                "app.idempotency.ttl=0s",
                "app.idempotency.cleanup-interval=24h",
                "app.idempotency.in-progress-lease=5m");
        assertValidationFailure(
                "app.idempotency.ttl deve ser maior que zero",
                "app.idempotency.ttl=-5s",
                "app.idempotency.cleanup-interval=24h",
                "app.idempotency.in-progress-lease=5m");
        assertValidationFailure(
                "app.idempotency.ttl deve ser maior que zero",
                "app.idempotency.ttl=500us",
                "app.idempotency.cleanup-interval=24h",
                "app.idempotency.in-progress-lease=5m");

        assertValidationFailure(
                "app.idempotency.cleanup-interval deve ser maior que zero",
                "app.idempotency.ttl=24h",
                "app.idempotency.cleanup-interval=0s",
                "app.idempotency.in-progress-lease=5m");
        assertValidationFailure(
                "app.idempotency.cleanup-interval deve ser maior que zero",
                "app.idempotency.ttl=24h",
                "app.idempotency.cleanup-interval=-10m",
                "app.idempotency.in-progress-lease=5m");

        assertValidationFailure(
                "app.idempotency.in-progress-lease deve ser maior que zero",
                "app.idempotency.ttl=24h",
                "app.idempotency.cleanup-interval=24h",
                "app.idempotency.in-progress-lease=0s");
        assertValidationFailure(
                "app.idempotency.in-progress-lease deve ser maior que zero",
                "app.idempotency.ttl=24h",
                "app.idempotency.cleanup-interval=24h",
                "app.idempotency.in-progress-lease=-2m");
        assertValidationFailure(
                "app.idempotency.in-progress-lease deve ser maior que zero",
                "app.idempotency.ttl=24h",
                "app.idempotency.cleanup-interval=24h",
                "app.idempotency.in-progress-lease=500us");
    }

    private void assertValidationFailure(final String expectedMessage, final String... propertyValues) {
        contextRunner
                .withPropertyValues(propertyValues)
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(BindValidationException.class)
                            .rootCause()
                            .hasMessageContaining(expectedMessage);
                });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(IdempotencyProperties.class)
    static class PropertiesConfig {
    }
}
