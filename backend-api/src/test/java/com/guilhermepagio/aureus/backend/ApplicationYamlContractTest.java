package com.guilhermepagio.aureus.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.core.io.ClassPathResource;

class ApplicationYamlContractTest {

    private static final Map<String, String> REQUIRED_PROPERTY_TO_ENV = Map.of(
            "spring.datasource.url", "DB_URL",
            "spring.datasource.username", "DB_USER",
            "spring.datasource.password", "DB_PASS",
            "spring.security.oauth2.client.registration.google.client-id", "GOOGLE_CLIENT_ID",
            "spring.security.oauth2.client.registration.google.client-secret", "GOOGLE_CLIENT_SECRET",
            "jwt.secret", "JWT_SECRET",
            "app.frontend.url", "FRONTEND_URL"
    );

    private static final Map<String, Object> COMPLETE_REQUIRED_ENV = Map.of(
            "DB_URL", "jdbc:postgresql://localhost:5432/aureus",
            "DB_USER", "aureus_test",
            "DB_PASS", "segredo_test",
            "GOOGLE_CLIENT_ID", "client-id-test",
            "GOOGLE_CLIENT_SECRET", "client-secret-test",
            "JWT_SECRET", "chave-jwt-teste-com-pelo-menos-32-bytes-segura",
            "FRONTEND_URL", "http://localhost:5173"
    );

    @Test
    void deveManterPlaceholdersEstritosSemFallbackDefaultEmApplicationYaml() {
        final YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yaml"));
        final Properties rawProps = yaml.getObject();

        assertThat(rawProps).isNotNull();
        REQUIRED_PROPERTY_TO_ENV.forEach((propertyKey, envVar) ->
                assertThat(rawProps.getProperty(propertyKey)).isEqualTo("${" + envVar + "}"));
        assertThat(rawProps.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("${JPA_DDL_AUTO:validate}");
        assertThat(rawProps.getProperty("server.forward-headers-strategy")).isEqualTo("${FORWARD_HEADERS_STRATEGY:none}");
    }

    @Test
    void deveSubirContextoQuandoTodasAsVariaveisObrigatoriasEstiveremPresentes() {
        runnerWithEnv(COMPLETE_REQUIRED_ENV).run(context -> {
            assertThat(context).hasNotFailed();
            final RequiredPlaceholdersBean bean = context.getBean(RequiredPlaceholdersBean.class);
            assertThat(bean.dbUrl).isEqualTo("jdbc:postgresql://localhost:5432/aureus");
            assertThat(bean.frontendUrl).isEqualTo("http://localhost:5173");
            assertThat(bean.ddlAuto).isEqualTo("validate");
            assertThat(bean.forwardHeadersStrategy).isEqualTo("none");
        });
    }

    @Test
    void deveFalharAoSubirContextoQuandoQualquerVariavelObrigatoriaEstiverAusente() {
        for (final String missingEnvVar : REQUIRED_PROPERTY_TO_ENV.values()) {
            final Map<String, Object> partialEnv = new LinkedHashMap<>(COMPLETE_REQUIRED_ENV);
            partialEnv.remove(missingEnvVar);

            runnerWithEnv(partialEnv).run(context -> {
                assertThat(context)
                        .as("Contexto deveria falhar quando %s está ausente", missingEnvVar)
                        .hasFailed();
                assertThat(context.getStartupFailure())
                        .hasStackTraceContaining(missingEnvVar);
            });
        }
    }

    private ApplicationContextRunner runnerWithEnv(final Map<String, Object> env) {
        return new ApplicationContextRunner()
                .withInitializer(context -> {
                    final MutablePropertySources sources = context.getEnvironment().getPropertySources();
                    sources.remove("systemEnvironment");
                    sources.addLast(new SystemEnvironmentPropertySource("systemEnvironment", env));
                    new ConfigDataApplicationContextInitializer().initialize(context);
                })
                .withUserConfiguration(RequiredPlaceholdersBean.class);
    }

    @Configuration
    static class RequiredPlaceholdersBean {
        @Bean
        static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
            return new PropertySourcesPlaceholderConfigurer();
        }

        @Value("${spring.datasource.url}")
        String dbUrl;

        @Value("${spring.datasource.username}")
        String dbUser;

        @Value("${spring.datasource.password}")
        String dbPass;

        @Value("${spring.security.oauth2.client.registration.google.client-id}")
        String googleClientId;

        @Value("${spring.security.oauth2.client.registration.google.client-secret}")
        String googleClientSecret;

        @Value("${jwt.secret}")
        String jwtSecret;

        @Value("${app.frontend.url}")
        String frontendUrl;

        @Value("${spring.jpa.hibernate.ddl-auto}")
        String ddlAuto;

        @Value("${server.forward-headers-strategy}")
        String forwardHeadersStrategy;
    }
}
