# 09 — Referência da API

Base: `/api/v1`. Em produção, `http://IP_DO_SERVIDOR/api/v1` (via Nginx). Em desenvolvimento, `http://localhost:8080/api/v1` ou pelo proxy do Vite.

## Padrões

- **Autenticação:** cabeçalho `Authorization: Bearer <token>` em todas as rotas, exceto as marcadas como públicas.
- **JSON** em português, com nomes em camelCase (`descricaoProblema`, `prazoPrevisto`).
- **Enums** são enviados e recebidos como texto exato (`"EM_ANALISE"`, `"BANCADA"`). Valor inexistente → 400.
- **Datas** sem hora: `"2026-12-15"`. **Instantes:** ISO-8601 UTC, `"2026-12-01T21:00:00Z"`.
- **`versao`:** toda alteração de OS, backup e agendamento exige a `versao` lida por último. Versão antiga → 409.
- **Erros:** formato `ApiError` (ver [04](04-arquitetura-backend.md#erros-e-o-formato-apierror)). Status usados: 400 validação, 401 sem login, 403 sem permissão, 404 não encontrado ou sem acesso, 409 conflito ou versão, 413 arquivo grande, 422 regra de negócio, 429 excesso de tentativas.

Perfis: **A** Admin, **At** Atendente, **T** Técnico, **S** Solicitante, **Pub** público.

## Autenticação (`AuthController`)

| Método | Rota | Perfis | Corpo / parâmetros | Resposta |
|---|---|---|---|---|
| POST | `/auth/login` | Pub | `{ email, senha }` | `{ token, nome, perfil, trocaSenhaObrigatoria }` |
| POST | `/auth/registro` | Pub | `{ nome, email, telefone, setorId, senha, confirmarSenha }` | 201, `UsuarioResponse` (conta pendente) |
| GET | `/auth/setores-publicos` | Pub | — | `[{ id, nome }]` |

## Usuários (`UsuarioController`, `EquipeController`, `SolicitanteController`, `FotoPerfilController`)

| Método | Rota | Perfis | Corpo / parâmetros | Resposta |
|---|---|---|---|---|
| GET | `/usuarios` | A | — | `[UsuarioResponse]` |
| POST | `/usuarios` | A | `{ nome, email, telefone?, senha, perfil }` | 201, `UsuarioResponse` |
| PUT | `/usuarios/{id}` | A | `{ nome, email, telefone? }` | `UsuarioResponse` |
| PATCH | `/usuarios/{id}/ativo` | A | `{ ativo }` | `UsuarioResponse` |
| DELETE | `/usuarios/{id}` | A | — | 204 (inativa) |
| PATCH | `/usuarios/{id}/setor` | A | `{ setorId }` | `UsuarioResponse` |
| GET | `/usuarios/cadastros-pendentes` | A | — | `[UsuarioResponse]` |
| PATCH | `/usuarios/{id}/cadastro` | A | `{ decisao: APROVADO \| REJEITADO }` | `UsuarioResponse` |
| PATCH | `/usuarios/{id}/senha` | A | — | `{ senhaTemporaria, expiraEm }` (não guarde em cache) |
| PUT | `/usuarios/{id}/senha` | A | `{ novaSenha, confirmarSenha }` | 204 |
| PATCH | `/usuarios/me/senha` | A, ou com senha temporária | `{ senhaAtual, novaSenha, confirmarSenha }` | 204 |
| GET | `/usuarios/solicitantes` | A, At | `?setorId=&busca=` | `[{ id, nome, setorId, setorNome, setorAtivo }]` |
| GET | `/solicitantes` | A, At | — | `[{ id, nome, setorId, setorNome }]` |
| GET | `/equipe` | A, At | — | `[UsuarioResponse]` (equipe ativa) |
| GET | `/usuarios/me/foto` | Todos | — | imagem (`image/jpeg` ou `image/png`) ou 404 |
| PUT | `/usuarios/me/foto` | Todos | `multipart/form-data`, arquivo no campo `foto` | 204 |
| DELETE | `/usuarios/me/foto` | Todos | — | 204 |

`UsuarioResponse`: `{ id, nome, email, telefone, perfil, setor: { id, nome } | null, ativo, chamadosAbertos, situacaoCadastro }`.

## Setores, equipamentos e tipos

| Método | Rota | Perfis | Corpo / parâmetros |
|---|---|---|---|
| GET | `/setores` | A, At, T | `?busca=&incluirInativos=false` |
| GET | `/setores/{id}` | A, At, T | — |
| POST | `/setores` | A, At | `{ nome, telefone?, email?, endereco? }` → 201 |
| PUT | `/setores/{id}` | A, At | idem |
| DELETE | `/setores/{id}` | A, At | inativa → 204 |
| PATCH | `/setores/{id}/reativar` | A, At | — |
| GET | `/equipamentos` | A, At, T | `?setorId=&busca=&incluirInativos=false` |
| GET | `/equipamentos/{id}` | A, At, T | — |
| POST | `/equipamentos` | A, At | `{ setorId, tipoId, marca?, modelo?, patrimonio?, numeroSerie?, observacoes? }` (patrimônio ou série) → 201 |
| PUT | `/equipamentos/{id}` | A, At | idem |
| DELETE | `/equipamentos/{id}` | A, At | inativa → 204 |
| PATCH | `/equipamentos/{id}/reativar` | A, At | — |
| GET | `/tipos-equipamento` | A, At, T | — |

## Ordens de serviço

| Método | Rota | Perfis | Corpo / parâmetros | Resposta |
|---|---|---|---|---|
| POST | `/os` | S, A, At | `AberturaOsRequest` (abaixo) | 201, `OrdemServicoResponse` |
| GET | `/os` | Todos | — | `[OrdemServicoResponse]` visíveis ao usuário |
| GET | `/os/busca` | Todos | filtros em [07](07-ordem-de-servico.md#busca-e-listagem) | `{ conteudo, pagina, tamanho, totalElementos, totalPaginas }` |
| GET | `/os/{id}` | quem vê a OS | — | `OrdemServicoResponse` |
| PATCH | `/os/{id}/solicitacao` | S dono, A, At | campos da abertura + `versao` | `OrdemServicoResponse` |
| PATCH | `/os/{id}/patrimonio` | A, T vinc. | `{ patrimonioInformado, versao }` | `OrdemServicoResponse` |
| DELETE | `/os/{id}` | A | — | 204 (exclusão lógica) |
| PATCH | `/os/{id}/triagem` | A, At | `{ modalidade, prioridade, tecnicosIds[], motivoBancada?, justificativa?, motivoRemocao?, versao }` | `OrdemServicoResponse` |
| GET | `/os/{id}/tecnicos` | A, At, T vinc. | — | `[tecnicoId]` ativos |
| PATCH | `/os/{id}/status` | conforme a transição | `{ status, versao, prazoPrevisto?, justificativa?, resumoSolucao?, retiradoPor?, motivoBancada?, registroPecaId? }` | `OrdemServicoResponse` |
| PATCH | `/os/{id}/prazo` | A, T vinc. | `{ prazoPrevisto, justificativa, versao }` | `OrdemServicoResponse` |
| POST | `/os/{id}/registros` | ver [07](07-ordem-de-servico.md#registros-linha-do-tempo) | `{ tipo, texto, versao }` | `RegistroOsResponse` |
| GET | `/os/{id}/registros` | quem vê a OS | — | `[RegistroOsResponse]` (S vê só os seus tipos) |
| GET | `/os/{id}/historico-status` | quem vê a OS | — | `[{ anterior, status, criadoEm, autorNome }]` |
| GET | `/os/{id}/eventos` | A, At, T vinc. | — | `[{ id, osId, tipo, autorId, autorNome, valorAnterior, valorNovo, motivo, criadoEm }]` |
| GET | `/os/{id}/tecnicos/historico` | A, At, T vinc. | — | `[{ id, tecnicoId, tecnicoNome, designadoPorId, entradaEm, saidaEm, motivoSaida }]` |
| POST | `/os/{id}/recebimento` | A, At | `{ equipamentoId, acessorios?, backupSolicitado, escopoBackup?, midiaTi?, cienciaRiscoConfirmada?, versao }` | `RecebimentoOsResponse` |
| GET | `/os/{id}/recebimento` | A, At, T vinc. | — | `RecebimentoOsResponse` |
| GET | `/os/{id}/backup` | A, At, T vinc. | — | `BackupOsResponse` |
| PATCH | `/os/{id}/backup` | A, At | `{ situacao, versao }` | `BackupOsResponse` |
| POST | `/os/{id}/backup/descarte` | A, At | `{ descarteConfirmado: true, versao }` | `BackupOsResponse` |
| GET | `/os/backups/descarte-pendente` | A, At | — | `[BackupOsResponse]` |
| GET | `/os/{id}/foto-solicitante` | quem vê a OS | — | imagem ou 404 |
| GET | `/relatorios/os` | A, At | `?inicio=&fim=&setorId=&status=` | `{ inicio, fim, setorId, total, atrasadas, porStatus{}, porModalidade{}, porSetor[] }` |

### `AberturaOsRequest`

```json
{
  "categoria": "LENTO",
  "descricaoProblema": "O computador demora 10 minutos para ligar.",
  "solicitanteId": 15,
  "patrimonioInformado": "PAT-00231",
  "computadorLiga": "SIM",
  "temRede": "SIM",
  "consegueAnyDesk": "SIM",
  "anydeskId": "123 456 789",
  "contato": "(55) 99999-0000",
  "melhorHorario": "Tarde",
  "backupSolicitado": true,
  "escopoBackup": "Pasta Documentos e área de trabalho"
}
```

`solicitanteId` só é usado por Admin e Atendente. Obrigatórios: `categoria`, `descricaoProblema`, `contato`, `backupSolicitado`.

### `OrdemServicoResponse`

`{ id, setorId, setorNome, solicitanteId, solicitanteNome, abertoPorId, abertoPorNome, categoria, descricaoProblema, status, modalidade, prioridade, motivoBancada, abertaEm, atualizadoEm, versao, equipamentoId, patrimonioInformado, backupSolicitado, escopoBackup, computadorLiga, temRede, consegueAnyDesk, anydeskId, contato, melhorHorario, prazoPrevisto, resumoSolucao, acessorios, motivoCancelamento, recebidoEm, retiradoPor, finalizadoEm, entregueEm, canceladoEm, atrasada }`

Para o Solicitante vêm `null`: `abertoPorId`, `abertoPorNome`, `prioridade`, `motivoBancada`, `equipamentoId`, `acessorios`, `motivoCancelamento`, `retiradoPor`.

### Exemplos de transição

```json
// Iniciar análise (técnico vinculado)
{ "status": "EM_ANALISE", "prazoPrevisto": "2026-12-10", "versao": 3 }

// Aguardar peça
{ "status": "AGUARDANDO_PECA", "justificativa": "Fonte 450W", "registroPecaId": 88, "versao": 5 }

// Escalonar para bancada
{ "status": "RECEBIDO", "motivoBancada": "TENTATIVA_REMOTA_SEM_SUCESSO",
  "justificativa": "AnyDesk não conecta", "versao": 4 }

// Finalizar
{ "status": "FINALIZADO", "resumoSolucao": "Troca do HD e reinstalação.", "versao": 9 }

// Entregar (bancada)
{ "status": "ENTREGUE", "retiradoPor": "Maria Souza", "versao": 10 }

// Cancelar
{ "status": "CANCELADO", "justificativa": "Problema resolvido pelo próprio usuário", "versao": 2 }
```

## Agenda

| Método | Rota | Perfis | Corpo / parâmetros |
|---|---|---|---|
| GET | `/agendamentos` | A, At, T (só a própria) | `?tecnicoId=&status=&inicio=&fim=` |
| GET | `/agendamentos/{id}` | A, At, T (só o próprio) | — |
| POST | `/agendamentos` | A, At | `{ tecnicoId, osId?, setorId?, titulo, descricao?, local?, inicio, fim }` |
| PUT | `/agendamentos/{id}` | A, At | idem + `versao` |
| PATCH | `/agendamentos/{id}/status` | A, At | `{ status: CONCLUIDO \| CANCELADO, versao }` |

## Infraestrutura e integrações

| Método | Rota | Perfis | Uso |
|---|---|---|---|
| GET | `/actuator/health` (fora de `/api/v1`) | Pub | Verificação de saúde: `{"status":"UP"}` |
| GET | `/api/v1/whatsapp/webhook` | Pub (Meta) | Verificação do webhook |
| POST | `/api/v1/whatsapp/webhook` | Pub (assinado pela Meta) | Mensagens recebidas |

> No servidor, o Nginx só encaminha `/api` ao backend. Para consultar o `/actuator/health` de fora, use `curl http://127.0.0.1:8080/actuator/health` no próprio servidor.

## Como testar a API à mão

Com `curl`:

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@local.test","senha":"Admin1234"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')

curl -H "Authorization: Bearer $TOKEN" "http://localhost:8080/api/v1/os/busca?tamanho=5"
```

Também dá para usar Postman ou Insomnia, que foi como o backend foi testado durante o desenvolvimento.
