# Histórico de versões

Formato: a versão mais recente primeiro. Para cada versão, o que mudou e **quais migrações** ela aplica no banco.

## [Não publicado] — mudanças no código desde a 1.0

Estas mudanças estão no repositório, mas **ainda não estão instaladas** no servidor. Migrações novas: **V16 e V17**.

### Funcionalidades

- **Reativação de perfis:** o Admin pode reativar contas inativas (`PATCH /usuarios/{id}/ativo` com `{ "ativo": true }`). Só contas aprovadas; solicitantes exigem setor ativo.
- **Foto de perfil:** envio, exibição e exclusão da própria foto; foto do solicitante visível no detalhe da OS. Migração `V16__foto_perfil_usuario.sql`.
- **Administrador pode definir a senha de outro usuário** (`PUT /usuarios/{id}/senha`).
- **Tutoriais em vídeo** por perfil (tela Tutoriais).

### Correções (dezembro de 2026)

- **Correção de patrimônio da OS voltou a funcionar.** O evento `PATRIMONIO` não estava na lista permitida do banco e a operação era desfeita com 409. Migração `V17__evento_patrimonio.sql`.
- **Limite de tentativas de login por usuário, e não global.** Atrás do Nginx, todos os usuários contavam como o mesmo IP. O backend agora lê o IP real do cabeçalho `X-Forwarded-For`, confiando nele só quando vem do próprio servidor (`application.yml`: `server.forward-headers-strategy` e `server.tomcat.remoteip.internal-proxies`). **Exige que o Nginx envie `X-Forwarded-For`.**
- **Formato de erro único.** Os erros do login (401, 429) e de todos os controllers passam a sair no formato `ApiError`. O `OrdemServicoExceptionHandler` foi incorporado ao `GlobalExceptionHandler`. A mensagem de conflito de gravação simultânea ficou genérica ("O registro foi alterado por outra pessoa…").
- **Rotas do frontend:** `/setores` e `/equipamentos` passam a exigir os mesmos perfis do menu.
- **Limpeza:** removidos a URL temporária do trycloudflare no CORS, o host `vercel.run` no `vite.config.js` e arquivos não usados do frontend (`ordensServicoFake.js`, `recuperacaoSenha.js`, `RedefinirSenha.jsx`, `buscarHistoricoSetor`, sobras do shadcn/TypeScript e os arquivos do pnpm).
- **Documentação** para manutenção em `docs/`.
- **Arquivos antigos reunidos em `antigo/`:** documentação substituída (`DOCUMENTACAO-DO-PROJETO`, `GUIA-DE-ESTUDO-COMPLEMENTAR`, `VALIDACAO-SPRINT3.md`, `API-MVP.md`, READMEs antigos) e builds antigos (`dashboard-web/dist/`, `dashboard-web.zip`). O `dist/` passa a ficar fora do repositório (`.gitignore`), e os READMEs do backend e do dashboard apontam para `docs/`.

### Antes de publicar

- Rodar `mvn test` no backend (as correções de backend não puderam ser compiladas no ambiente onde foram feitas).
- Seguir o procedimento de [12](12-implantacao-operacao.md#procedimento-de-atualização).
- Conferir no servidor os itens D2 e D3 de [15](15-pendencias-divida-tecnica.md) (limite de upload e `X-Forwarded-For` no Nginx).

## 1.0 — versão instalada na Prefeitura

Primeira versão em produção. Migrações **V1 a V15**.

> **A CONFERIR:** qual commit do repositório corresponde à 1.0 instalada. Como o servidor está na V15, ela é anterior ao commit `e2fcccf` (fotos de perfil, que traz a V16). Marque esse commit com `git tag v1.0.0` para comparar versões no futuro.

- Autenticação JWT, quatro perfis, autocadastro de solicitantes com aprovação do Admin, senha temporária.
- Setores (com catálogo importado da lista telefônica e endereços oficiais), equipamentos e tipos.
- Ordens de serviço: abertura com questionário e preferência de backup, edição antes da triagem, triagem com vários técnicos, fluxo de status completo, prazo, registros, históricos, recebimento em bancada, protocolo de backup, entrega, descarte, exclusão lógica.
- Busca paginada com filtros, relatórios, agenda técnica.
- PWA básico (instalação e página offline; depende de HTTPS).
- Bot de WhatsApp implementado e desligado.

Instalação: PostgreSQL (`prefeitura_manutencao`), JAR `prefeitura-manutencao-1.0.jar` como serviço systemd, dashboard servido pelo Nginx na porta 80. Antes da publicação foram feitos backup dos arquivos e do banco e teste das migrações numa cópia.
