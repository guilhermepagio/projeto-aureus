# 🏛️ Aureus

![Status](https://img.shields.io/badge/Status-Em_Andamento-yellow?style=for-the-badge) 
![License](https://img.shields.io/badge/License-MIT-green?style=for-the-badge)

---

## 📄 Sobre o Projeto

**Aureus** é uma plataforma Fullstack para gestão de finanças pessoais. O nome remete à moeda de ouro da Roma Antiga, simbolizando valor e estabilidade.

## 🎯 Objetivo

O objetivo principal do **Aureus** é ser um portfólio das minhas habilidades como desenvolvedor. Para este projeto, escolhi o tema finanças pessoais por ser um assunto que tenho certa experiência e sei o que dá certo ou errado, tendo em vista que já faço um controle fino das minhas finanças por conta própria. Isso me permitiu ter regras de negócio reais para o projeto, em vez de criar cenários hipotéticos e criar implementações aleatórias.

## 🤖 Desenvolvimento AI First

Este projeto atualmente está sendo construído sob o paradigma **AI First**, fazendo uso intenso da arquitetura de agentes [**`BMAD`**](https://github.com/bmad-code-org/bmad-method). 

O planejamento, refinamento de requisitos, arquitetura técnica e UX foram orquestrados lado a lado com a Inteligência Artificial. Isso significa que a documentação, fluxos e contratos gerados contam com a IA atuando como uma parceira ativa durante todo o ciclo de vida e planejamento do projeto.

A trilha completa do trabalho dos agentes fica registrada no repositório na pasta [**`_bmad-output`**](./_bmad-output/).

## 📚 Índice

Abaixo está a organização da estrutura do projeto. Por aqui é possível navegar e conheçer cada parte do **Aureus**.

| Disponível | Componente (Hiperlink) | Descrição | O que você vai encontrar |
| :--- | :--- | :--- | :--- |
| 🟢 | **[📂 /aureus-backend-api](./aureus-backend-api/)** | **Backend API** | O código-fonte da API Rest do projeto (Spring Boot). |
| 🟢 | **[📂 /aureus-frontend-web](./aureus-frontend-web/)** | **Frontend Web** | Código-fonte da aplicação web (React + Vite + Tailwind). |
| 🔴 | [![GitHub](https://img.shields.io/badge/🚧_(Em_breve)-black?style=for-the-badge)](https://github.com/guilhermepagio/projeto-aureus) | **Frontend App** | App multiplataforma (Flutter para Mobile e Desktop). |
| 🟢 | **[📂 /_bmad-output](./_bmad-output/)** | **Artefatos BMad** | Planejamento, requisitos, PRD, arquitetura e UX gerados por IA. |
| 🟢 | **[📂 /aureus-docs](./aureus-docs/por-que-o-projeto-e-assim.md)** | **Documentação Humana** | Racional das decisões do projeto, [arquitetura de testes](./aureus-docs/architecture/testing.md) e [mockups no Paper](./aureus-docs/design/README.md). |
| 🟢 | **[📂 /aureus-scripts](./aureus-scripts/run-unit-tests.sh)** | **Automação Local** | Scripts de validação contínua (`run-unit-tests.sh`) e auditoria (`run-security-audit.sh`). |
| 🔴 | [![GitHub](https://img.shields.io/badge/🚧_(Em_breve)-black?style=for-the-badge)](https://github.com/guilhermepagio/projeto-aureus-docs) | **Coleções Postman** | Coleções do Postman. |

## 🧭 Por que o projeto é assim?

Além da especificação técnica e dos artefatos de arquitetura, mantenho um registro voltado para leitura humana explicando os porquês por trás das escolhas do projeto — da convenção de nomes das pastas (`aureus-*`) até decisões de stack, segurança, multi-tenancy, versionamento de API, logs, Flyway e fluxo de trabalho solo.

👉 Leia o guia completo em [**`aureus-docs/por-que-o-projeto-e-assim.md`**](./aureus-docs/por-que-o-projeto-e-assim.md).

## 🧪 Testes e Validação Contínua Local

O projeto adota uma estratégia de testes robusta em três camadas (Unitários de Domínio/Serviços no Backend, Integração e Multi-Tenancy com Testcontainers PostgreSQL, e Componentes/UX no Frontend com Vitest e Testing Library).

Para executar toda a validação de qualidade de rotina de forma rápida e sequencial (sem dependência de Docker):

```bash
./aureus-scripts/run-unit-tests.sh
```

Para executar a validação completa incluindo os testes de integração com banco de dados real via Testcontainers (requer o serviço do Docker ativo):

```bash
./aureus-scripts/run-unit-tests.sh --with-integration
```

Consulte os detalhes técnicos, a matriz qualitativa de cobertura e o registro formal de decisões de teste no documento [**`aureus-docs/architecture/testing.md`**](./aureus-docs/architecture/testing.md).