# 01 — Visão geral

## O que o sistema faz

O **Sistema de Controle de Manutenção** organiza os pedidos de suporte de TI da Prefeitura Municipal de Sant'Ana do Livramento. Cada pedido vira uma **Ordem de Serviço (OS)**. No sistema, *chamado* e *OS* são a mesma coisa.

O ciclo de uma OS:

1. Um servidor municipal (perfil **Solicitante**) abre a OS descrevendo o problema.
2. Um **Atendente** ou **Administrador** faz a **triagem**: define a modalidade (Remoto, Presencial ou Bancada), a prioridade e um ou mais **Técnicos**.
3. Os técnicos registram diagnóstico, ações e orientações numa linha do tempo.
4. Se o equipamento precisa ir ao setor de TI (**Bancada**), o recebimento é registrado com acessórios e o **protocolo de backup** (com backup ou com ciência do risco de perda de dados).
5. A OS é finalizada e, em bancada, o equipamento é entregue e o backup descartado da mídia do TI.

Além das OS, o sistema mantém cadastros de **setores**, **equipamentos**, **usuários**, uma **agenda técnica**, **relatórios** e um **histórico** auditável de tudo o que muda.

## Perfis

| Perfil | Quem é | O que faz |
|---|---|---|
| `ADMIN` | Responsável pelo sistema no TI | Tudo o que o Atendente faz, mais: gestão de usuários, aprovação de cadastros, redefinição de senhas, exclusão de OS |
| `ATENDENTE` | Recepção do TI | Abre OS em nome de solicitantes, triagem, recebimento e entrega em bancada, backups, agenda, relatórios, cadastros de setor e equipamento |
| `TECNICO` | Técnico de TI | Vê só as OS a que está vinculado, registra diagnóstico e ações, muda o status do atendimento, consulta a própria agenda |
| `SOLICITANTE` | Servidor municipal | Faz autocadastro (aprovado pelo Admin), abre e acompanha as próprias OS, adiciona observações |

A matriz completa de permissões está em [05-seguranca-permissoes.md](05-seguranca-permissoes.md).

## Arquitetura

```
 Navegador (computador ou celular)
        │  http://IP_DO_SERVIDOR
        ▼
 ┌──────────────────────── Servidor Linux ────────────────────────┐
 │  Nginx :80                                                     │
 │   ├── /        → arquivos estáticos do dashboard (React)       │
 │   └── /api/... → proxy reverso → 127.0.0.1:8080                │
 │                                   │                            │
 │                     Backend Spring Boot (JAR, systemd)         │
 │                                   │ JDBC                       │
 │                     PostgreSQL :5432 (banco prefeitura_manutencao)
 └────────────────────────────────────────────────────────────────┘
                     (opcional, desligado)
 WhatsApp Cloud API (Meta) ⇄ /api/v1/whatsapp/webhook
```

- O **frontend** (`dashboard-web/`) é uma aplicação React de página única. Depois do build, vira só HTML, JS, CSS e imagens: não roda nada no servidor.
- O **backend** (`manutencao-backend/`) é uma API REST. Todas as regras de negócio e todas as permissões são verificadas aqui. O frontend apenas esconde o que o usuário não pode usar.
- O **banco** é PostgreSQL. A estrutura é criada e evoluída exclusivamente pelas migrações do Flyway (ver [06-banco-de-dados.md](06-banco-de-dados.md)).

Detalhes da instalação real estão em [12-implantacao-operacao.md](12-implantacao-operacao.md).

## Stack e versões

| Camada | Tecnologia | Versão (no código) |
|---|---|---|
| Backend | Java | 21 |
| | Spring Boot (Web MVC, Data JPA, Validation, Security, Actuator, Flyway) | 4.1.1 |
| | JJWT (tokens JWT) | 0.12.6 |
| | Maven | — |
| Banco | PostgreSQL (com suporte a ICU, ver [19](19-solucao-de-problemas.md)) | 14 ou superior; desenvolvido em 16 |
| Frontend | React | 18.3 |
| | React Router | 6.24 |
| | Vite | 5.3 |
| | axios | 1.7 |
| | Tabler Icons (webfont) | 3.x |
| Servidor | Nginx + systemd (Linux) | — |

## Mapa de pastas

```
Projeto-Prefeitura-Final/
├── docs/                     ← esta documentação
├── manutencao-backend/       ← API Java/Spring Boot
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/manutencao/sistema/
│       │   ├── agenda/       agenda técnica
│       │   ├── auth/         login, JWT, cadastro público
│       │   ├── common/       segurança, CORS, erros, admin inicial
│       │   ├── equipamento/  equipamentos e tipos
│       │   ├── os/           ordens de serviço (núcleo)
│       │   ├── setor/        setores
│       │   ├── usuario/      usuários, senhas, foto de perfil
│       │   └── whatsapp/     bot de abertura por WhatsApp (desligado)
│       ├── main/resources/
│       │   ├── application.yml, application-local.yml
│       │   └── db/migration/ V1 … V17 (Flyway)
│       └── test/java/        testes unitários
├── dashboard-web/            ← frontend React/Vite
│   ├── src/ (api, components, context, pages, routes, styles, utils)
│   ├── public/ (ícones, manifesto, service worker, página offline)
│   └── tests/ (teste do PWA)
├── documentos/               ← requisitos, acordo, termos, artigo (não técnicos)
└── imagens/                  ← capturas de tela
```

## Contexto institucional

Estas regras vêm do **Acordo de Cooperação de Projeto Acadêmico** (`documentos/acordo_academico.pdf`), assinado em 19/08/2026. Quem for mexer no sistema precisa conhecê-las.

- **Partes:** Prefeitura Municipal de Sant'Ana do Livramento e IFSul, campus Santana do Livramento, na disciplina de Práticas em Análise e Desenvolvimento de Sistemas em Sociedade (curso de Tecnologia em ADS).
- **Equipe original:** Angelo Pinto Dutra Filho (backend) e Bruno Valério Costa (frontend e PWA). Orientadores: Karine Nora Dias e Vinicius Bittencourt da Silva.
- **Propriedade intelectual:** o software é registrado em nome do **IFSul**.
- **Uso:** a Prefeitura tem **licença gratuita e permanente** para usar o software.
- **Proibição de venda:** nem a Prefeitura nem os estudantes podem vender, licenciar ou explorar o software comercialmente.
- **Custos:** hospedagem, equipamentos e qualquer manutenção ou atualização depois da entrega ficam a cargo da Prefeitura.
- **Garantia:** o software foi entregue "no estado em que se encontra", sem garantia de funcionamento livre de falhas.
- **Fim do compromisso dos estudantes:** com a entrega final no semestre 2026/2. Suporte, correções e manutenções posteriores **não** estão incluídos. É para isso que esta documentação existe.
- **Confidencialidade:** a equipe não divulga publicamente informações internas da Prefeitura obtidas no projeto. Isso vale também para equipes futuras (dados de servidores, setores, ramais, endereços internos).

Os requisitos formais estão em `documentos/Documento_Consolidado_Requisitos_v1.3.pdf`. Quando o código e esse documento divergirem, o código representa o comportamento atual e a divergência deve ser registrada em [15-pendencias-divida-tecnica.md](15-pendencias-divida-tecnica.md).
