# 05 — Segurança e permissões

## Autenticação

### Login

`POST /api/v1/auth/login` com `{ "email", "senha" }`.

1. `LimiteAutenticacao` conta a tentativa (30 por minuto por IP; ver a ressalva sobre o Nginx em [03](03-configuracao.md)).
2. Senhas com mais de 72 bytes são recusadas antes do BCrypt, que ignoraria o excedente.
3. O usuário é buscado pelo e-mail sem diferenciar maiúsculas. **Mesmo quando o e-mail não existe, o BCrypt roda** contra um hash falso (`hashSemConta`). Isso impede descobrir quais e-mails têm conta pelo tempo de resposta.
4. Falha por qualquer motivo (senha errada, conta inativa, cadastro pendente, senha temporária vencida) → **401 com a mesma mensagem** "E-mail ou senha inválidos.".
5. Sucesso → `{ token, nome, perfil, trocaSenhaObrigatoria }`.

### O token JWT

Gerado em `auth/service/JwtService.java`, assinado com HMAC-SHA usando `JWT_SECRET`:

| Claim | Conteúdo |
|---|---|
| `sub` | e-mail do usuário |
| `perfil` | `ADMIN`, `ATENDENTE`, `TECNICO` ou `SOLICITANTE` |
| `revisaoSenha` | UUID da revisão de senha atual do usuário |
| `iat` / `exp` | emissão e expiração (8 h) |

### Validação a cada requisição

`auth/filter/JwtAuthenticationFilter.java` roda antes de tudo e só autentica se:

- a assinatura e a validade do token estão corretas;
- o usuário do `sub` existe e está **ativo**;
- a senha temporária, se houver, **não venceu**;
- o `revisaoSenha` do token é **igual** ao do banco.

O último item permite **derrubar todas as sessões de um usuário**: sempre que a senha muda (troca, redefinição pelo admin, senha temporária), a coluna `usuario.revisao_senha` recebe um UUID novo e todos os tokens antigos deixam de valer. Inativar o usuário também invalida os tokens na próxima requisição, porque o filtro confere `ativo`.

Se o usuário está com **senha temporária**, o filtro lhe dá apenas a autoridade `ROLE_TROCA_SENHA_OBRIGATORIA`, e não o papel normal do perfil. Com ela, a única rota protegida acessível é `PATCH /usuarios/me/senha`.

### No navegador

- O token fica em `sessionStorage` (some ao fechar a aba). Versões antigas usavam `localStorage`; o `AuthContext` apaga resquícios ao iniciar.
- Após **15 min sem interação** (clique, tecla, rolagem, toque), o frontend apaga a sessão e volta ao login.
- Qualquer resposta **401** da API (fora do próprio login) apaga a sessão e redireciona para `/login`.
- Se `trocaSenhaObrigatoria` for verdadeiro, `RotaProtegida` só deixa acessar `/trocar-senha`.

## Senhas

| Situação | Quem | Rota | Observação |
|---|---|---|---|
| Autocadastro | Solicitante | `POST /auth/registro` | Conta nasce **inativa** e `PENDENTE` até o Admin aprovar |
| Criar conta da equipe | Admin | `POST /usuarios` | Admin define a senha inicial |
| Gerar senha temporária | Admin | `PATCH /usuarios/{id}/senha` | Gera senha aleatória válida por 24 h e a devolve **uma única vez** (`Cache-Control: no-store`). O usuário é obrigado a trocar no próximo acesso. |
| Definir senha de outro usuário | Admin | `PUT /usuarios/{id}/senha` | Admin escolhe a nova senha |
| Trocar a própria senha | Admin, ou quem está com senha temporária | `PATCH /usuarios/me/senha` | Exige a senha atual |

**Não existe recuperação de senha por e-mail.** Um usuário comum (não admin) que esqueceu a senha pede ao Admin uma senha temporária. Um usuário comum também **não pode trocar a própria senha** por vontade própria: o backend responde "Solicite a redefinição da senha a um administrador.". Foi uma decisão de projeto (ver [14](14-decisoes-de-projeto.md)).

Senhas são guardadas com **BCrypt**. Toda mudança de senha grava uma linha imutável em `usuario_evento_senha` (quem mudou a senha de quem e quando).

Política: no mínimo 8 caracteres, com pelo menos uma letra e um número, até 72 bytes (`PoliticaSenha`). O mesmo padrão está repetido nos formulários do frontend (`pattern`) e na anotação `@Pattern` dos DTOs de cadastro.

## Ciclo de vida das contas

```
Autocadastro ──► PENDENTE (inativa) ──Admin aprova──► APROVADO (ativa)
                     │
                     └──Admin rejeita──► REJEITADO (inativa, não pode ser reativada)

Conta da equipe criada pelo Admin ──► APROVADO (ativa)

APROVADO ativa ◄──── PATCH /usuarios/{id}/ativo ────► APROVADO inativa
```

Regras (em `UsuarioService`):

- Só contas `APROVADO` podem ser reativadas.
- Um Solicitante só pode ser reativado se o setor dele estiver ativo.
- O Admin não pode desativar a própria conta.
- **Inativar um Técnico** encerra todos os vínculos ativos dele com OS (`os_tecnico.saida_em` com motivo "Usuário inativado."), incrementa a versão dessas OS e grava o evento `TECNICO_SAIU`.
- Cada decisão de cadastro grava uma linha imutável em `usuario_evento_cadastro`.
- `DELETE /usuarios/{id}` **não apaga**: só inativa.

> A **reativação de perfis** foi incluída depois da versão 1.0 instalada. Ver [CHANGELOG.md](CHANGELOG.md).

## Matriz de permissões

Legenda: **A** = Admin, **At** = Atendente, **T** = Técnico, **S** = Solicitante. "T vinc." = técnico com vínculo ativo na OS. "S dono" = solicitante da própria OS.

### Contas e cadastros

| Ação | Quem | Onde a regra está |
|---|---|---|
| Login, autocadastro, lista pública de setores | Público | `SecurityConfig` (`/auth/**`) |
| Listar usuários, criar e editar equipe, aprovar cadastros, ativar/inativar, mudar setor, redefinir senhas | A | `SecurityConfig` (`/usuarios/**`) + `UsuarioService.exigirAdmin` |
| Listar solicitantes (para abrir OS em nome deles) | A, At | `SecurityConfig` + `AcessoOsService.exigirGestao` |
| Listar equipe ativa (para triagem e agenda) | A, At | `SecurityConfig` (`/equipe`) + `exigirGestao` |
| Ver, enviar ou excluir a própria foto | Todos | `SecurityConfig` (`/usuarios/me/foto`) |
| Ver a foto do solicitante de uma OS | Quem pode ver a OS | `FotoPerfilService` + `AcessoOsService.consultar` |
| Trocar a própria senha | A, ou quem tem senha temporária | `SecurityConfig` + `UsuarioService.trocarMinhaSenha` |

### Setores, equipamentos e tipos

| Ação | Quem | Onde |
|---|---|---|
| Consultar | A, At, T | `SecurityConfig` (GET) |
| Criar, editar, inativar, reativar | A, At | `SecurityConfig` (demais métodos) |

### Ordens de serviço

| Ação | Quem | Condições principais | Onde |
|---|---|---|---|
| Abrir OS | S (em nome próprio), A e At (em nome de um S ativo) | Técnico **não** abre OS. Setor do solicitante ativo. | `OrdemServicoService.abrir` |
| Listar e ver OS | A, At: todas. T: só vinculadas. S: só as próprias. | OS excluídas não aparecem | `AcessoOsService.consultar`, `OrdemServicoService.listar` |
| Editar a solicitação | S dono, A, At | Só antes da triagem (RECEBIDO, A_DEFINIR, sem técnicos) | `OrdemServicoService.editarSolicitacao` |
| Triagem (modalidade, prioridade, técnicos) | A, At | OS em atendimento | `TriagemOsService.triar` |
| Corrigir patrimônio informado | A, T vinc. | OS não encerrada | `OrdemServicoService.atualizarPatrimonio` |
| Alterar prazo | A, T vinc. | OS em atendimento, com justificativa | `FluxoOsService.alterarPrazo` |
| Mudar status | depende da transição | ver [07](07-ordem-de-servico.md#transições-de-status) | `FluxoOsService.alterarStatus` |
| Registrar diagnóstico ou ação | A, T vinc. | Só com status EM_ANALISE | `RegistroOsService.criar` |
| Registrar observação interna ou orientação | A, At, T (que vê a OS) | OS não entregue nem cancelada | `RegistroOsService.criar` |
| Registrar observação do solicitante | S dono | OS em atendimento | `RegistroOsService.criar` |
| Ver registros | Quem vê a OS. **S só vê `ORIENTACAO` e `OBSERVACAO_SOLICITANTE`.** | | `RegistroOsRepository.listar` |
| Ver histórico de status | Quem vê a OS | | `RegistroOsService.historicoStatus` |
| Ver eventos completos e histórico de técnicos | A, At, T vinc. | | `RegistroOsService.eventos/tecnicos` |
| Receber equipamento em bancada | A, At | BANCADA e RECEBIDO | `RecebimentoOsService.receber` |
| Ver recebimento e protocolo de backup | A, At, T vinc. | | `RecebimentoOsService`, `BackupOsService` |
| Atualizar situação do backup, confirmar descarte, ver descartes pendentes | A, At | | `BackupOsService` |
| Excluir OS (exclusão lógica) | A | Equipamento devolvido e backup descartado | `OrdemServicoService.excluir` |
| Buscar OS com filtros | Todos (cada um só vê o que pode). Filtros por técnico, equipamento, patrimônio, série e backup só para a equipe. | | `BuscaOsService` |
| Relatórios | A, At | | `SecurityConfig` + `RelatorioOsService` |

### Agenda

| Ação | Quem | Onde |
|---|---|---|
| Consultar | A, At: todas. T: só a própria. | `SecurityConfig` + `AgendamentoService.listar/consultar` |
| Criar, editar, mudar status | A, At | `AgendamentoService` |

### O que o Solicitante não recebe na resposta da OS

`OrdemServicoResponse.de(os, visaoSolicitante = true)` esconde: quem abriu (`abertoPor`), prioridade, motivo de bancada, ID do equipamento, acessórios, motivo do cancelamento e quem retirou. Ao acrescentar um campo interno à resposta, decida se ele deve ser escondido aqui.

## Onde as permissões aparecem (e precisam estar sincronizadas)

Uma mudança de permissão pode exigir alterar **até quatro lugares**:

1. `common/config/SecurityConfig.java`: regra de URL.
2. O **service** correspondente: `AcessoOsService.exigir...` ou checagem de perfil.
3. `dashboard-web/src/App.jsx`: `perfisPermitidos` da rota.
4. `dashboard-web/src/components/Sidebar.jsx`: `perfis` do item de menu. Botões dentro das páginas (por exemplo, `OsDetalhe.jsx`) também testam o perfil.

**Os itens 1 e 2 são a segurança de verdade.** Os itens 3 e 4 só evitam mostrar o que o usuário não pode usar. Nunca confie apenas no frontend.


## Outras proteções

- **CSRF desativado**, o que é correto para API sem cookies (o token vai no cabeçalho).
- **Sessão sem estado** (`STATELESS`): o servidor não guarda sessão.
- **401 x 403:** sem token válido → 401. Token válido, mas perfil sem permissão → 403. Há um `AccessDeniedHandler` explícito para isso.
- **Fotos de perfil** são validadas pelo conteúdo (assinatura de JPEG ou PNG e leitura da imagem), não só pela extensão.
- **AnyDesk:** o sistema guarda só o **ID** do AnyDesk informado pelo solicitante, nunca senha ou código de acesso.
- **Service worker** nunca guarda em cache respostas da API nem requisições com `Authorization`.
- **Histórico imutável:** triggers no banco impedem alterar ou apagar `os_evento`, `os_registro`, `usuario_evento_senha` e `usuario_evento_cadastro`.

## Pontos de atenção em produção

- **Sem HTTPS**, login, senha e token trafegam sem criptografia na rede. Ver [12](12-implantacao-operacao.md#checklist-de-segurança).
- `JWT_SECRET` forte e exclusivo da produção. Nunca reutilize a chave do perfil `local`.
- O arquivo `/etc/prefeitura-manutencao.env` deve ser legível apenas pelo root e pelo usuário do serviço.
