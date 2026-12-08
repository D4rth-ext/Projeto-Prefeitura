<p align="center">
  <img src="docs/imagens/brasao-santana-do-livramento.png" alt="Brasão de Sant'Ana do Livramento" width="160">
</p>

<h1 align="center">Sistema de Controle de Manutenção</h1>

<p align="center">Prefeitura Municipal de Sant'Ana do Livramento</p>

## Sobre

Sistema de chamados de TI da Prefeitura Municipal de Sant'Ana do Livramento. Cada pedido de suporte vira uma ordem de serviço (OS), que é acompanhada desde a abertura pelo servidor até a conclusão do atendimento ou a devolução do equipamento.

O sistema foi desenvolvido em parceria entre a Prefeitura e o IFSul, campus Santana do Livramento, no curso de Tecnologia em Análise e Desenvolvimento de Sistemas, no semestre 2026/2.

## Funcionalidades

- Abertura de chamados pelos servidores, com um questionário rápido que ajuda a decidir se o problema pode ser resolvido por acesso remoto.
- Triagem pela recepção do TI, que define a modalidade (remoto, presencial ou bancada), a prioridade e os técnicos responsáveis.
- Registro do atendimento em uma linha do tempo, com diagnósticos, ações e orientações ao solicitante.
- Recebimento de equipamentos na bancada, com protocolo de backup ou termo de ciência do risco de perda de dados, e controle da devolução e do descarte do backup.
- Cadastro de setores, equipamentos e usuários, com aprovação dos autocadastros pelo administrador.
- Agenda técnica, relatórios por status, modalidade e setor, e histórico de alterações que não pode ser editado.
- Interface responsiva, que pode ser instalada como aplicativo (PWA) quando acessada por HTTPS.

## Perfis de acesso

| Perfil | Permissões |
|---|---|
| Solicitante | Abre e acompanha os próprios chamados |
| Atendente | Abre chamados em nome de servidores, faz a triagem, recebe e entrega equipamentos |
| Técnico | Atende as OS em que foi designado e registra o trabalho realizado |
| Administrador | Tem as permissões do atendente e também gerencia usuários, senhas e aprovação de cadastros |

## Tecnologias

| Parte | Tecnologias |
|---|---|
| Backend | Java 21, Spring Boot 4 (Web MVC, Security, Data JPA, Validation), JWT, Flyway |
| Banco de dados | PostgreSQL 14 ou superior |
| Frontend | React 18, React Router, Vite 5, axios |
| Produção | Servidor Linux com Nginx e systemd |

Em produção, o Nginx serve os arquivos do frontend e encaminha as requisições de `/api` para o backend, que acessa o PostgreSQL. Os detalhes estão em [docs/12-implantacao-operacao.md](docs/12-implantacao-operacao.md).

## Estrutura do repositório

```
docs/                     documentação técnica
manutencao-backend/       API em Java e Spring Boot
dashboard-web/            interface em React e Vite
TUTORIAL-USO-DO-SITE.md   manual de uso para os servidores
antigo/                   documentos e builds substituídos, mantidos para consulta
```

## Executando localmente

Requisitos: JDK 21, Maven, Node.js 18 ou superior e PostgreSQL 14 ou superior.

Crie o banco de dados:

```sql
CREATE USER manutencao WITH PASSWORD 'dev';
CREATE DATABASE manutencao OWNER manutencao;
```

Inicie o backend. Na primeira execução, informe o administrador inicial:

```bash
cd manutencao-backend
APP_ADMIN_INICIAL_EMAIL=admin@local.test APP_ADMIN_INICIAL_SENHA=Admin1234 mvn spring-boot:run
```

A API fica disponível em `http://localhost:8080`, e o Flyway cria as tabelas na inicialização.

Em outro terminal, inicie o frontend:

```bash
cd dashboard-web
npm ci
npm run dev
```

O sistema fica disponível em `http://localhost:3000`.

Para executar pelo IntelliJ, no Windows ou com outra configuração de banco, consulte [docs/02-ambiente-local.md](docs/02-ambiente-local.md).

Testes:

```bash
cd manutencao-backend && mvn test
cd dashboard-web && npm test && npm run build
```

## Documentação

A pasta [docs](docs/README.md) contém a documentação para manutenção e evolução do sistema. Os pontos de partida mais usados são:

- [Visão geral](docs/01-visao-geral.md)
- [Ambiente local](docs/02-ambiente-local.md)
- [Arquitetura do backend](docs/04-arquitetura-backend.md)
- [Segurança e permissões](docs/05-seguranca-permissoes.md)
- [Ordem de serviço](docs/07-ordem-de-servico.md)
- [Referência da API](docs/09-api-referencia.md)
- [Implantação e operação](docs/12-implantacao-operacao.md)
- [Solução de problemas](docs/19-solucao-de-problemas.md)

Quem for assumir o projeto deve começar pela [passagem de equipe](docs/18-passagem-de-equipe.md).

## Equipe

- Angelo Pinto Dutra Filho: backend
- Bruno Valério Costa: frontend e PWA

Orientação: Prof.ª Karine Nora Dias e Prof. Vinicius Bittencourt da Silva, IFSul campus Santana do Livramento.

## Uso e licença

O software foi desenvolvido com base em um acordo de cooperação acadêmica entre a Prefeitura Municipal de Sant'Ana do Livramento e o IFSul. Pelo acordo, o software é registrado em nome do IFSul e a Prefeitura tem licença de uso gratuita e permanente. Não é permitido vender, licenciar ou explorar o software comercialmente. O software é fornecido no estado em que se encontra, sem garantias.

O brasão é símbolo oficial do município e aparece aqui apenas para identificar o sistema da Prefeitura.
