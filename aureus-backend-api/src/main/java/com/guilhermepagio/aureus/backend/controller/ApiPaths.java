package com.guilhermepagio.aureus.backend.controller;

/**
 * Constantes em tempo de compilação para os caminhos da API v1 e endpoints OAuth2.
 */
public final class ApiPaths {

    public static final String API_V1_PREFIX = "/api/v1";

    public static final String SUBPATH_ME = "/me";
    public static final String SUBPATH_LOGOUT = "/logout";
    public static final String SUBPATH_POR_CONTA = "/por-conta";
    public static final String SUBPATH_POR_CATEGORIA = "/por-categoria";

    public static final String V1_AUTH = API_V1_PREFIX + "/auth";
    public static final String V1_AUTH_ME = V1_AUTH + SUBPATH_ME;
    public static final String V1_AUTH_LOGOUT = V1_AUTH + SUBPATH_LOGOUT;

    public static final String V1_CONTAS = API_V1_PREFIX + "/contas";
    public static final String V1_CATEGORIAS = API_V1_PREFIX + "/categorias";
    public static final String V1_DESPESAS_FIXAS = API_V1_PREFIX + "/despesas-fixas";
    public static final String V1_DESPESAS_VARIAVEIS = API_V1_PREFIX + "/despesas-variaveis";
    public static final String V1_RECEITAS_FIXAS = API_V1_PREFIX + "/receitas-fixas";
    public static final String V1_RECEITAS_VARIAVEIS = API_V1_PREFIX + "/receitas-variaveis";
    public static final String V1_CONSOLIDACAO = API_V1_PREFIX + "/consolidacao";
    public static final String V1_CONSOLIDACAO_POR_CONTA = V1_CONSOLIDACAO + SUBPATH_POR_CONTA;
    public static final String V1_CONSOLIDACAO_POR_CATEGORIA = V1_CONSOLIDACAO + SUBPATH_POR_CATEGORIA;

    public static final String OAUTH2_AUTHORIZATION_BASE = "/api/oauth2/authorization";
    public static final String OAUTH2_AUTHORIZATION_PATTERN = OAUTH2_AUTHORIZATION_BASE + "/**";
    public static final String OAUTH2_GOOGLE_AUTHORIZATION = OAUTH2_AUTHORIZATION_BASE + "/google";
    public static final String OAUTH2_LOGIN_CALLBACK_BASE = "/login/oauth2/code";
    public static final String OAUTH2_LOGIN_CALLBACK_PATTERN = OAUTH2_LOGIN_CALLBACK_BASE + "/**";
    public static final String OAUTH2_GOOGLE_CALLBACK = OAUTH2_LOGIN_CALLBACK_BASE + "/google";

    private ApiPaths() {
    }
}
