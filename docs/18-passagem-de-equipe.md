# 18 — Passagem para uma nova equipe

Roteiro para quem assume o sistema depois da equipe original, seja uma nova turma do IFSul, a equipe de TI da Prefeitura ou uma empresa contratada.

## Antes de começar: acessos necessários

Peça ao responsável pelo sistema na Prefeitura:

| Acesso | Para quê | Com quem |
|---|---|---|
| Acesso ao repositório `D4rth-ext/Projeto-Prefeitura` no GitHub (ou ao local para onde ele tiver sido transferido) | Trabalhar no código | Equipe original / IFSul |
| Conta **Admin** no sistema (de preferência uma pessoal, não compartilhada) | Testar e administrar | Admin atual |
| Acesso SSH ao servidor com `sudo` | Publicar, ver logs, fazer backup | TI da Prefeitura |
| Conteúdo de `/etc/prefeitura-manutencao.env` | Saber a configuração | TI da Prefeitura (entregar por canal seguro, nunca por e-mail aberto) |
| Senha do usuário `postgres` ou do usuário da aplicação | Backup e consultas | TI da Prefeitura |
| Este conjunto de documentos (`docs/`) | Tudo o mais | — |

Ao final do trabalho, devolva ou revogue esses acessos.

## Contatos

| Papel | Nome | Observação |
|---|---|---|
| Responsável pelo projeto na Prefeitura | João Paulo Ibarro Gonçalves | Conforme o acordo de cooperação (`documentos/acordo_academico.pdf`) |
| Orientadores no IFSul | Karine Nora Dias, Vinicius Bittencourt da Silva | |
| Equipe original | Angelo Pinto Dutra Filho (backend), Bruno Valério Costa (frontend e PWA) | O compromisso da equipe original terminou com a entrega em 2026/2 |
| DTI da Prefeitura | Telefone exibido no sistema: (55) 3968-1133 | |

**A CONFERIR:** contatos atuais e quem é hoje o responsável técnico pelo servidor.

Lembre-se do acordo: o software é do IFSul, a Prefeitura tem licença de uso, **ninguém pode vendê-lo** e informações internas da Prefeitura são **confidenciais** (ver [01](01-visao-geral.md#contexto-institucional)). Se a nova equipe for externa ao IFSul, confirme com o IFSul as condições para alterar o software.

## Primeira semana

### Dia 1 — Entender o sistema

- Leia [01-visao-geral](01-visao-geral.md), [14-decisoes-de-projeto](14-decisoes-de-projeto.md) e [07-ordem-de-servico](07-ordem-de-servico.md).
- Assista aos tutoriais da tela **Tutoriais** (um vídeo por perfil) e leia `documentos/TUTORIAL-USO-DO-SITE.md`. É assim que os usuários enxergam o sistema.
- Leia os requisitos em `documentos/Documento_Consolidado_Requisitos_v1.3.pdf`.

### Dia 2 — Rodar localmente

- Siga [02-ambiente-local](02-ambiente-local.md) até ter o sistema rodando.
- Percorra o roteiro de teste manual de [11](11-testes.md#roteiro-de-teste-manual-antes-de-cada-publicação) com os quatro perfis.

### Dia 3 — Entender o código

- Leia [04-arquitetura-backend](04-arquitetura-backend.md), [05-seguranca-permissoes](05-seguranca-permissoes.md) e [10-frontend](10-frontend.md).
- Siga uma requisição de ponta a ponta: o botão "Finalizar" em `OsDetalhe.jsx` → `alterarStatus` em `api/ordensServico.js` → `FluxoOsController` → `FluxoOsService.finalizar` → banco.
- Rode `mvn test` e leia `FluxoOsServiceTest`.

### Dia 4 — Conhecer o servidor

- Com acesso SSH, confira cada item de [12-implantacao-operacao](12-implantacao-operacao.md): serviço, logs, Nginx, banco, versão do Flyway.
- Resolva os itens **A CONFERIR** que ainda estiverem em aberto e atualize a documentação.
- Faça um backup manual e uma restauração numa cópia, para garantir que sabe fazer quando for preciso.

### Dia 5 — Planejar

- Leia [15-pendencias-divida-tecnica](15-pendencias-divida-tecnica.md) e [16-melhorias-futuras](16-melhorias-futuras.md).
- Com a Prefeitura, decida as prioridades.
- Coloque o código em controle de versão, se ainda não estiver ([17](17-como-contribuir.md)).

## Antes de mexer em produção

- [ ] Existe backup recente do banco **e** foi testada a restauração?
- [ ] A mudança passou pelo checklist de [17](17-como-contribuir.md#checklist-de-toda-mudança)?
- [ ] As migrações novas foram testadas numa cópia do banco de produção?
- [ ] A publicação foi combinada com o TI para um horário sem uso?
- [ ] O JAR e o dashboard anteriores estão guardados para voltar, se necessário?
- [ ] Os usuários-chave (atendentes) sabem o que vai mudar?

## Ao entregar o sistema para a próxima equipe

- Atualize `docs/` e o `CHANGELOG.md`.
- Registre em [15](15-pendencias-divida-tecnica.md) o que ficou pendente.
- Atualize os contatos acima.
- Faça uma reunião de passagem percorrendo esta página.
