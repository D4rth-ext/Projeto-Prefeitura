# 04 — Arquitetura do backend

## Organização por funcionalidade

O código fica em `manutencao-backend/src/main/java/com/manutencao/sistema/`. Cada pasta é uma **funcionalidade** (não uma camada), e dentro dela as camadas se repetem:

```
<funcionalidade>/
  controller/   recebe HTTP, valida o corpo (@Valid), chama o service, devolve DTO
  domain/       entidades JPA e enums
  dto/          records de entrada (…Request) e saída (…Response)
  repository/   acesso a dados (Spring Data JPA ou SQL com JdbcTemplate)
  service/      regras de negócio e verificação de permissão
```

| Pasta | Responsabilidade |
|---|---|
| `auth` | Login, emissão e validação de JWT, filtro de autenticação, cadastro público, limite de tentativas |
| `common` | `SecurityConfig`, `CorsConfig`, exceções e `GlobalExceptionHandler`, `AdminSeed` |
| `usuario` | Usuários, equipe, solicitantes, senhas, aprovação de cadastro, foto de perfil |
| `setor` | Setores (CRUD com inativação) |
| `equipamento` | Equipamentos e tipos de equipamento |
| `os` | Ordens de serviço: abertura, triagem, fluxo de status, registros, recebimento, backup, busca, relatórios |
| `agenda` | Agendamentos de técnicos |
| `whatsapp` | Webhook e bot de abertura de OS por WhatsApp (desligado por padrão) |

O ponto de entrada é `ManutencaoApplication.java`.

## Caminho de uma requisição

Exemplo: `PATCH /api/v1/os/42/status` enviado por um técnico.

```
1. JwtAuthenticationFilter (auth/filter)
   lê "Authorization: Bearer <token>", valida assinatura e validade,
   carrega o usuário do banco e confere: ativo, senha temporária não vencida,
   revisaoSenha do token igual à do banco.
   Se tudo certo → SecurityContext recebe ROLE_<PERFIL>.

2. SecurityConfig (common/config)
   confere a regra de URL: /api/v1/os/** exige qualquer perfil autenticado.
   Sem autenticação → 401. Perfil sem permissão na rota → 403.

3. FluxoOsController.alterarStatus
   valida o StatusOsRequest (@Valid) e repassa id, corpo e e-mail (Principal).

4. FluxoOsService.alterarStatus (@Transactional)
   - AcessoOsService.usuario(email)       → carrega o autor
   - AcessoOsService.consultar(id, autor) → carrega a OS e confere se ele pode vê-la
   - AcessoOsService.conferirVersao(...)  → compara a versao enviada
   - valida a transição e as pré-condições
   - OrdemServico.alterarStatus(...)      → muda a entidade
   - osRepository.saveAndFlush(os)        → JPA grava, @Version incrementa
   - TriagemOsRepository.registrarEvento  → grava em os_evento (SQL)

5. Resposta: OrdemServicoResponse.de(os) → JSON
   Qualquer exceção no caminho vira ApiError (ver abaixo).
```

O e-mail do usuário logado chega aos services como `principal.getName()`. Os services **sempre** recarregam o usuário do banco a partir dele; nunca confiam em perfil ou ID vindos do corpo da requisição.

## Acesso a dados: JPA e SQL convivem

Esse é o ponto que mais confunde quem chega. As tabelas principais são entidades JPA; as tabelas de histórico e as consultas complexas usam SQL direto com `JdbcTemplate` ou `NamedParameterJdbcTemplate`.

| Tabela ou consulta | Acesso | Classe |
|---|---|---|
| `setor` | JPA | `Setor`, `SetorRepository` |
| `usuario` | JPA | `Usuario`, `UsuarioRepository` |
| `tipo_equipamento`, `equipamento` | JPA | `TipoEquipamento`, `Equipamento` e repositórios |
| `ordem_servico` | JPA (leitura e escrita) e SQL (recebimento, inativação de técnico) | `OrdemServico`, `OrdemServicoRepository`, `RecebimentoOsRepository`, `TriagemOsRepository` |
| `agendamento` | JPA | `Agendamento`, `AgendamentoRepository` |
| `whatsapp_conversa`, `whatsapp_mensagem_processada` | JPA | pacote `whatsapp` |
| `os_tecnico`, `os_evento` | SQL | `TriagemOsRepository` |
| `os_registro` e leituras de histórico | SQL | `RegistroOsRepository` |
| `os_backup` | SQL | `BackupOsRepository`, `RecebimentoOsRepository` |
| Busca paginada de OS | SQL montado dinamicamente | `BuscaOsRepository` |
| Relatório de OS | SQL com `GROUPING SETS` | `RelatorioOsService` (consulta no próprio service) |
| `usuario_evento_senha`, `usuario_evento_cadastro` | SQL | `UsuarioService` |
| `usuario_foto_perfil` | SQL | `FotoPerfilRepository` |

Consequências práticas:

- **Não existe entidade** para `os_tecnico`, `os_evento`, `os_registro` nem `os_backup`. Para mudar essas tabelas, altere o SQL nos repositórios e os records de resposta.
- Quando o SQL altera `ordem_servico` diretamente, ele também incrementa `versao` e `atualizado_em` manualmente, para não quebrar o controle de concorrência. Siga esse padrão.
- Gravações em SQL ficam na mesma transação do service (`@Transactional`), então um erro desfaz tudo, inclusive o que o JPA já gravou com `saveAndFlush`.
- Ao mexer no esquema, lembre que o Hibernate roda com `ddl-auto: validate`: ele só confere se as **entidades** batem com o banco. Erros em SQL manual só aparecem quando a consulta roda.

## Convenções do código

- **Nomes em português**, inclusive classes, métodos e colunas. Mantenha o padrão.
- **DTOs são `record`s.** Requests têm anotações de Bean Validation com mensagens em português. Responses têm um método estático `de(...)` que monta a resposta a partir da entidade.
- **Services são `@Transactional(readOnly = true)` na classe**, e cada método que grava recebe `@Transactional`.
- **Normalização de texto:** campos opcionais em branco viram `null` e textos são aparados (`trim`). Cada service tem um método privado `normalizar`.
- **Construtor para injeção de dependência**, sem `@Autowired` em campo.
- **Entidades protegem o próprio estado:** sem setters públicos; mudanças passam por métodos com nome de negócio (`finalizar`, `cancelar`, `aplicarTriagem`, `definirSenhaTemporaria`...).
- **Enums Java espelham CHECKs do banco.** Mudar um exige mudar o outro (ver [06](06-banco-de-dados.md)).

## Permissões em duas camadas

1. **Por URL**, no `SecurityConfig`: quem pode chamar cada grupo de rotas.
2. **Por regra**, nos services, com o `AcessoOsService`:

| Método | O que garante |
|---|---|
| `usuario(email)` | O usuário existe e está ativo (senão 401) |
| `consultar(id, usuario)` | A OS existe, não foi excluída e o usuário pode vê-la: Admin/Atendente veem todas, Solicitante só as próprias, Técnico só as que está vinculado. **Se não pode ver, a resposta é 404**, para não revelar que a OS existe. |
| `exigirGestao(usuario)` | Só Admin ou Atendente (senão 403) |
| `exigirEquipe(usuario)` | Qualquer perfil menos Solicitante (senão 403) |
| `exigirTecnicoOuAdmin(os, usuario)` | Admin, ou Técnico com vínculo ativo nessa OS (senão 403) |
| `conferirVersao(os, versao)` | A versão enviada é a atual (senão 409) |

A matriz completa está em [05-seguranca-permissoes.md](05-seguranca-permissoes.md).

## Concorrência: o campo `versao`

`ordem_servico` e `agendamento` têm a coluna `versao`, mapeada com `@Version`. Toda alteração de OS exige que o cliente envie a `versao` que leu. O fluxo:

1. O frontend lê a OS (`versao: 7`).
2. Outra pessoa altera a OS (`versao` passa a 8).
3. O primeiro usuário tenta salvar com `versao: 7` → `ConflitoException` → **409** "A OS foi alterada. Consulte novamente e use a versão atual."

Há duas proteções: a comparação explícita em `conferirVersao` e o `@Version` do JPA, que lança `OptimisticLockingFailureException` (também 409) se duas gravações correrem ao mesmo tempo. Operações em SQL usam `where versao = ?` e conferem quantas linhas foram alteradas.

## Erros e o formato `ApiError`

Todas as respostas de erro das rotas principais seguem este formato:

```json
{
  "timestamp": "2026-12-01T18:00:00Z",
  "status": 422,
  "erro": "Unprocessable Entity",
  "mensagem": "A finalização exige pelo menos um diagnóstico registrado.",
  "caminho": "/api/v1/os/42/status",
  "campos": []
}
```

Em erros de validação, `campos` lista `{ "campo": "...", "mensagem": "..." }`.

| Exceção | Status | Uso |
|---|---|---|
| `RecursoNaoEncontradoException` | 404 | Registro não existe (ou o usuário não pode vê-lo) |
| `ConflitoException` | 409 | Versão desatualizada, duplicidade, decisão já tomada |
| `RegraNegocioException` | 422 | Regra de negócio violada. **É a exceção mais usada.** |
| `MethodArgumentNotValidException` | 400 | Falha de `@Valid` no corpo |
| `DataIntegrityViolationException` | 409 | Constraint do banco violada. Algumas têm mensagem amigável (mapa `MENSAGENS_DE_RESTRICAO`). |
| `MaxUploadSizeExceededException` | 413 | Foto acima do limite |
| `ResponseStatusException` | o status informado | 401/403 lançados nos services |
| `HttpMessageNotReadableException` | 400 | JSON inválido ou valor de enum inexistente |
| `MethodArgumentTypeMismatchException` | 400 | Parâmetro de URL com tipo errado |
| `OptimisticLockingFailureException` | 409 | Gravação concorrente |

Todas essas conversões ficam num único lugar: `common/exception/GlobalExceptionHandler`, que vale para **todos** os controllers. Controllers novos não precisam de configuração para ter erros no formato `ApiError`.

> Até dezembro de 2026 havia um segundo handler, `OrdemServicoExceptionHandler`, restrito a alguns controllers. Por causa dele, o 401 do login e o 429 de excesso de tentativas saíam no formato padrão do Spring. Ele foi incorporado ao `GlobalExceptionHandler` (ver [CHANGELOG](CHANGELOG.md)).

## Datas e fuso horário

- O banco guarda instantes em `TIMESTAMPTZ` e o Hibernate grava em UTC.
- A API devolve instantes em ISO-8601 UTC (`2026-12-01T21:00:00Z`). O frontend converte para o horário local ao exibir.
- Regras que dependem do "dia de hoje" (prazo vencido, OS atrasada, limites de relatório e agenda) usam o fuso `America/Sao_Paulo`.
- `prazo_previsto` é uma data sem hora (`DATE`).
