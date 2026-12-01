# Documentação técnica — Sistema de Controle de Manutenção

Sistema de chamados (ordens de serviço) de TI da **Prefeitura Municipal de Sant'Ana do Livramento**, desenvolvido em parceria com o **IFSul, campus Santana do Livramento** (2026/2).

Esta pasta é a referência para **manter, corrigir e evoluir** o sistema. Ela substitui os documentos técnicos antigos, guardados em [`../antigo/`](../antigo/README.md), e descreve o código como estava em **dezembro de 2026**.

- Backend: Java 21 + Spring Boot 4 + PostgreSQL (`manutencao-backend/`)
- Frontend: React 18 + Vite (`dashboard-web/`)
- Produção: Nginx + systemd num servidor Linux da Prefeitura

## Por onde começar

**Vou dar manutenção (corrigir, ajustar):**
[01 Visão geral](01-visao-geral.md) → [02 Ambiente local](02-ambiente-local.md) → [04 Arquitetura do backend](04-arquitetura-backend.md) → [07 Ordem de serviço](07-ordem-de-servico.md) → [13 Receitas](13-receitas.md) → [19 Solução de problemas](19-solucao-de-problemas.md)

**Vou implantar ou atualizar o servidor:**
[12 Implantação e operação](12-implantacao-operacao.md) → [03 Configuração](03-configuracao.md) → [06 Banco de dados](06-banco-de-dados.md) → [CHANGELOG](CHANGELOG.md)

**Vou evoluir o sistema (funções novas):**
[01 Visão geral](01-visao-geral.md) → [14 Decisões de projeto](14-decisoes-de-projeto.md) → [15 Pendências](15-pendencias-divida-tecnica.md) → [16 Melhorias futuras](16-melhorias-futuras.md) → [17 Como contribuir](17-como-contribuir.md)

**Sou de uma equipe nova assumindo o projeto:**
[18 Passagem de equipe](18-passagem-de-equipe.md)

## Índice

| Arquivo | Conteúdo |
|---|---|
| [01-visao-geral.md](01-visao-geral.md) | O que o sistema faz, perfis, arquitetura, stack, pastas, acordo Prefeitura/IFSul |
| [02-ambiente-local.md](02-ambiente-local.md) | Rodar banco, backend e frontend no seu computador |
| [03-configuracao.md](03-configuracao.md) | Variáveis de ambiente, perfis, CORS, valores fixos no código |
| [04-arquitetura-backend.md](04-arquitetura-backend.md) | Camadas, caminho de uma requisição, JPA × SQL, convenções, erros, concorrência |
| [05-seguranca-permissoes.md](05-seguranca-permissoes.md) | Login, JWT, senhas, ciclo das contas, matriz de permissões |
| [06-banco-de-dados.md](06-banco-de-dados.md) | Tabelas, migrações V1–V17, regras do banco, como criar migrações |
| [07-ordem-de-servico.md](07-ordem-de-servico.md) | O núcleo: abertura, triagem, status, registros, bancada, backup, busca |
| [08-outros-modulos.md](08-outros-modulos.md) | Setores, equipamentos, usuários, foto, agenda, WhatsApp |
| [09-api-referencia.md](09-api-referencia.md) | Todas as rotas da API, com perfis e corpos |
| [10-frontend.md](10-frontend.md) | Estrutura React, rotas, sessão, camada de API, PWA, build |
| [11-testes.md](11-testes.md) | Testes existentes, o que falta e roteiro de teste manual |
| [12-implantacao-operacao.md](12-implantacao-operacao.md) | Servidor, systemd, Nginx, atualização, backup, segurança |
| [13-receitas.md](13-receitas.md) | Passo a passo das mudanças mais comuns |
| [14-decisoes-de-projeto.md](14-decisoes-de-projeto.md) | Por que as regras são como são |
| [15-pendencias-divida-tecnica.md](15-pendencias-divida-tecnica.md) | Defeitos conhecidos, código morto, duplicações |
| [16-melhorias-futuras.md](16-melhorias-futuras.md) | O que dá para acrescentar e por onde começar |
| [17-como-contribuir.md](17-como-contribuir.md) | Git, versões, convenções, checklist de toda mudança |
| [18-passagem-de-equipe.md](18-passagem-de-equipe.md) | Acessos, contatos, primeira semana, cuidados com produção |
| [19-solucao-de-problemas.md](19-solucao-de-problemas.md) | Erros comuns e como resolver |
| [20-glossario.md](20-glossario.md) | Termos do domínio e do código |
| [CHANGELOG.md](CHANGELOG.md) | Histórico de versões e migrações |

## Pontos a conferir no servidor

Algumas informações dependem da configuração real do servidor e estão marcadas com **A CONFERIR** (principalmente em [12](12-implantacao-operacao.md)). Para encontrá-las, procure por "A CONFERIR" nesta pasta. Ao confirmar cada uma, substitua a marca pela informação verdadeira.

## Regra de ouro

Mudou o código, atualize a documentação no mesmo commit. Quando código e documentação discordarem, o código vale, e a documentação deve ser corrigida.

## Outros documentos do projeto

Na pasta `documentos/` da cópia de entrega (`Projeto-Prefeitura-Final`), fora do repositório. São documentos não técnicos:

- `Documento_Consolidado_Requisitos_v1.3.pdf`: requisitos aprovados.
- `acordo_academico.pdf`: acordo de cooperação Prefeitura × IFSul.
- `Para_Serem_Preenchidos/`: termos de aprovação de requisitos e de entrega do software.
- `TUTORIAL-USO-DO-SITE.md`: manual de uso para os servidores da Prefeitura.
- `Documento_Projeto_Manutencao_PB.docx`: visão geral para interessados não técnicos.
- `Artigo_SBC_Sistema_Controle_Manutencao.docx`: artigo acadêmico.
