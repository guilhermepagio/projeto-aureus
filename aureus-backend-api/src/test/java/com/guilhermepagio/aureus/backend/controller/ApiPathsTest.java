package com.guilhermepagio.aureus.backend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Modifier;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

public class ApiPathsTest {

    @Test
    void deveExporLiteraisExatosParaRotasV1SubcaminhosEOAuth2() {
        assertEquals("/api/v1", ApiPaths.API_V1_PREFIX);

        assertEquals("/me", ApiPaths.SUBPATH_ME);
        assertEquals("/logout", ApiPaths.SUBPATH_LOGOUT);
        assertEquals("/por-conta", ApiPaths.SUBPATH_POR_CONTA);
        assertEquals("/por-categoria", ApiPaths.SUBPATH_POR_CATEGORIA);

        assertEquals("/api/v1/auth", ApiPaths.V1_AUTH);
        assertEquals("/api/v1/auth/me", ApiPaths.V1_AUTH_ME);
        assertEquals("/api/v1/auth/logout", ApiPaths.V1_AUTH_LOGOUT);

        assertEquals("/api/v1/contas", ApiPaths.V1_CONTAS);
        assertEquals("/api/v1/categorias", ApiPaths.V1_CATEGORIAS);
        assertEquals("/api/v1/despesas-fixas", ApiPaths.V1_DESPESAS_FIXAS);
        assertEquals("/api/v1/despesas-variaveis", ApiPaths.V1_DESPESAS_VARIAVEIS);
        assertEquals("/api/v1/receitas-fixas", ApiPaths.V1_RECEITAS_FIXAS);
        assertEquals("/api/v1/receitas-variaveis", ApiPaths.V1_RECEITAS_VARIAVEIS);
        assertEquals("/api/v1/consolidacao", ApiPaths.V1_CONSOLIDACAO);
        assertEquals("/api/v1/consolidacao/por-conta", ApiPaths.V1_CONSOLIDACAO_POR_CONTA);
        assertEquals("/api/v1/consolidacao/por-categoria", ApiPaths.V1_CONSOLIDACAO_POR_CATEGORIA);

        assertEquals("/api/oauth2/authorization", ApiPaths.OAUTH2_AUTHORIZATION_BASE);
        assertEquals("/api/oauth2/authorization/**", ApiPaths.OAUTH2_AUTHORIZATION_PATTERN);
        assertEquals("/api/oauth2/authorization/google", ApiPaths.OAUTH2_GOOGLE_AUTHORIZATION);
        assertEquals("/login/oauth2/code", ApiPaths.OAUTH2_LOGIN_CALLBACK_BASE);
        assertEquals("/login/oauth2/code/**", ApiPaths.OAUTH2_LOGIN_CALLBACK_PATTERN);
        assertEquals("/login/oauth2/code/google", ApiPaths.OAUTH2_GOOGLE_CALLBACK);

        final long totalConstantesPublicas = Arrays.stream(ApiPaths.class.getDeclaredFields())
                .filter(f -> Modifier.isPublic(f.getModifiers())
                        && Modifier.isStatic(f.getModifiers())
                        && Modifier.isFinal(f.getModifiers()))
                .count();
        assertEquals(23L, totalConstantesPublicas);
    }
}
