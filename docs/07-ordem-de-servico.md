# 07 — Ordem de Serviço (núcleo do sistema)

Quase toda regra de negócio está no pacote `os`. Este é o arquivo mais importante para quem vai mexer no sistema.

## Mapa do pacote `os`

| Assunto | Controller | Service | Repositório |
|---|---|---|---|
| Abrir, listar, ver, editar solicitação, corrigir patrimônio, excluir | `OrdemServicoController` | `OrdemServicoService` | `OrdemServicoRepository` (JPA) |
| Triagem e técnicos | `OrdemServicoController` (`/triagem`, `/tecnicos`) | `TriagemOsService` | `TriagemOsRepository` (SQL) |
| Mudança de status e prazo | `FluxoOsController` | `FluxoOsService` | `OrdemServicoRepository`, `TriagemOsRepository`, `RegistroOsRepository`, `BackupOsRepository` |
| Registros e históricos | `RegistroOsController` | `RegistroOsService` | `RegistroOsRepository` (SQL) |
| Recebimento em bancada | `RecebimentoOsController` | `RecebimentoOsService` | `RecebimentoOsRepository` (SQL) |
| Protocolo de backup e descarte | `BackupOsController` | `BackupOsService` | `BackupOsRepository` (SQL) |
| Busca paginada | `BuscaOsController` | `BuscaOsService` | `BuscaOsRepository` (SQL) |
| Relatório | `RelatorioOsController` | `RelatorioOsService` | SQL no próprio service |
| Foto do solicitante na OS | `FotoSolicitanteOsController` | `FotoPerfilService` (pacote `usuario`) | `FotoPerfilRepository` |
| Permissões e versão | — | `AcessoOsService` | — |

A entidade é `os/domain/OrdemServico.java`. Os enums ficam ao lado dela.

## Campos da OS

| Grupo | Campos | Preenchido em |
|---|---|---|
| Identificação | `id` (é o número da OS), `setor`, `solicitante`, `abertoPor`, `abertaEm` | Abertura. O setor é o do solicitante **no momento da abertura** e não muda depois. |
| Problema | `categoria`, `descricaoProblema`, `patrimonioInformado` | Abertura; editável antes da triagem |
| Questionário rápido | `computadorLiga`, `temRede`, `consegueAnyDesk` (SIM/NAO/NAO_SEI), `anydeskId`, `contato`, `melhorHorario` | Abertura |
| Preferência de backup | `backupSolicitado`, `escopoBackup` | Abertura (obrigatório responder) |
| Triagem | `modalidade`, `prioridade`, `motivoBancada` | Triagem ou escalonamento |
| Andamento | `status`, `prazoPrevisto`, `atualizadoEm`, `versao` | Fluxo |
| Bancada | `equipamentoId`, `acessorios`, `recebidoEm`, `retiradoPor`, `entregueEm` | Recebimento e entrega |
| Encerramento | `resumoSolucao`, `finalizadoEm`, `motivoCancelamento`, `canceladoEm` | Finalização ou cancelamento |
| Exclusão lógica | `excluidaEm`, `excluidaPorId` | Exclusão pelo admin |

Derivado: `atrasada` = `prazoPrevisto` anterior a hoje (fuso de São Paulo) **e** status RECEBIDO, EM_ANALISE ou AGUARDANDO_PECA.

### Enums

| Enum | Valores | Observação |
|---|---|---|
| `CategoriaOs` | NAO_LIGA, LENTO, SEM_REDE, IMPRESSORA, SISTEMA, EMAIL, OUTRO | `permiteBackup()` é falso para IMPRESSORA e OUTRO |
| `ModalidadeOs` | A_DEFINIR, REMOTO, PRESENCIAL, BANCADA | Toda OS nasce A_DEFINIR |
| `PrioridadeOs` | BAIXA, MEDIA, ALTA, URGENTE | Definida na triagem |
| `MotivoBancada` | NAO_LIGA_SEM_ACESSO, FALHA_HARDWARE, TENTATIVA_REMOTA_SEM_SUCESSO, SERVICO_EXIGE_BANCADA, OUTRO | Só com BANCADA |
| `StatusOs` | RECEBIDO, EM_ANALISE, AGUARDANDO_PECA, FINALIZADO, ENTREGUE, CANCELADO | `emAtendimento()`: os três primeiros. `terminal()`: ENTREGUE e CANCELADO. **FINALIZADO não é terminal**, porque pode ser reaberto. |
| `TipoRegistroOs` | DIAGNOSTICO, ACAO, OBSERVACAO, ORIENTACAO, OBSERVACAO_SOLICITANTE | Ver "Registros" |
| `SituacaoBackup` | PENDENTE, CONCLUIDO, RESTAURADO_DEVOLVIDO | Só quando há backup |
| `RespostaRapida` | SIM, NAO, NAO_SEI | Questionário |

Os rótulos em português que aparecem na tela ficam em `dashboard-web/src/utils/osLabels.js`.

## Abertura

`POST /api/v1/os` → `OrdemServicoService.abrir`

- **Solicitante** abre em nome próprio (`solicitanteId` omitido ou igual ao próprio ID).
- **Admin e Atendente** abrem em nome de um solicitante: `solicitanteId` é obrigatório e precisa ser um SOLICITANTE ativo.
- **Técnico não abre OS** (403).
- O setor do solicitante precisa estar ativo.
- Obrigatórios: `categoria`, `descricaoProblema`, `contato` (telefone) e `backupSolicitado` (true ou false).
- `backupSolicitado = true` só é aceito nas categorias que permitem backup, e exige `escopoBackup`.
- `consegueAnyDesk = SIM` exige `anydeskId`.
- A OS nasce com status **RECEBIDO** e modalidade **A_DEFINIR**.

> **Categoria OUTRO:** o frontend junta o complemento digitado ao texto da descrição, separado pelo marcador `"Complemento do campo “Outro”: "`. As funções `descricaoChamadoParaSalvar` e `separarDescricaoChamado` em `osLabels.js` montam e desmontam o texto. O backend não conhece esse marcador.

### Edição antes da triagem

`PATCH /os/{id}/solicitacao`: o solicitante dono, um Admin ou um Atendente podem corrigir os dados da abertura **enquanto** a OS está RECEBIDO, A_DEFINIR e sem técnicos. Exige `versao`.

## Triagem

`PATCH /os/{id}/triagem` → `TriagemOsService.triar` (Admin ou Atendente)

Corpo: `modalidade`, `prioridade`, `tecnicosIds` (lista com **pelo menos um**), `motivoBancada`, `justificativa`, `motivoRemocao`, `versao`.

Regras:

- Só para OS em atendimento.
- A modalidade não pode ser A_DEFINIR.
- **BANCADA** exige `motivoBancada` e `justificativa`. Outras modalidades não aceitam `motivoBancada`.
- Depois que a OS sai de RECEBIDO, **a modalidade não muda pela triagem**. Para mandar à bancada durante a análise, use o **escalonamento** (abaixo).
- OS com equipamento já recebido precisa continuar em BANCADA.
- Todos os técnicos precisam ser TECNICO e estar ativos, sem IDs repetidos.
- A lista enviada é a lista **desejada**: o service compara com os vínculos atuais, encerra os que saíram (exige `motivoRemocao`) e cria os novos.
- Pode ser repetida para ajustar prioridade e técnicos durante o atendimento.
- Se nada mudou, não grava nada.

Eventos gravados: `MODALIDADE`, `PRIORIDADE`, `TECNICO_SAIU`, `TECNICO_ENTROU`.

Todos os técnicos vinculados têm **o mesmo papel**: não há técnico responsável principal.

## Transições de status

`PATCH /os/{id}/status` → `FluxoOsService.alterarStatus`

Corpo: `status` (destino), `versao` e, conforme a transição, `prazoPrevisto`, `justificativa`, `resumoSolucao`, `retiradoPor`, `motivoBancada`, `registroPecaId`.

```mermaid
stateDiagram-v2
    [*] --> RECEBIDO: abertura
    RECEBIDO --> EM_ANALISE: iniciar análise
    EM_ANALISE --> AGUARDANDO_PECA: falta peça
    AGUARDANDO_PECA --> EM_ANALISE: peça chegou
    EM_ANALISE --> RECEBIDO: escalonar para bancada
    EM_ANALISE --> FINALIZADO: finalizar
    FINALIZADO --> EM_ANALISE: reabrir
    FINALIZADO --> ENTREGUE: entregar (só bancada)
    RECEBIDO --> CANCELADO
    EM_ANALISE --> CANCELADO
    AGUARDANDO_PECA --> CANCELADO
    FINALIZADO --> CANCELADO
    ENTREGUE --> [*]
    CANCELADO --> [*]
```

| De → Para | Quem | Exige |
|---|---|---|
| RECEBIDO → EM_ANALISE (iniciar) | Admin ou técnico vinculado | Modalidade definida, prioridade e ao menos um técnico ativo. Prazo (`prazoPrevisto` enviado agora ou já definido) que não esteja no passado. Em **BANCADA**: equipamento recebido e protocolo de backup completo. |
| EM_ANALISE → AGUARDANDO_PECA | Admin ou técnico vinculado | `justificativa` descrevendo a peça e `registroPecaId` apontando um DIAGNOSTICO ou ACAO desta OS |
| AGUARDANDO_PECA → EM_ANALISE | Admin ou técnico vinculado | Modalidade, prioridade e técnico ativo |
| EM_ANALISE → RECEBIDO (escalonar) | Atendente, Admin ou técnico vinculado | Modalidade atual REMOTO ou PRESENCIAL, `justificativa` e `motivoBancada`. A modalidade passa a BANCADA e a OS volta a RECEBIDO, à espera do equipamento. |
| EM_ANALISE → FINALIZADO | Admin ou técnico vinculado | `resumoSolucao` e **ao menos um DIAGNOSTICO** registrado. Em BANCADA com backup solicitado: situação RESTAURADO_DEVOLVIDO. |
| FINALIZADO → EM_ANALISE (reabrir) | Admin ou técnico vinculado | `justificativa`, equipamento ainda não entregue, e modalidade, prioridade e técnico ativo |
| FINALIZADO → ENTREGUE | Admin ou Atendente | Modalidade BANCADA com equipamento recebido, e `retiradoPor` (nome de quem retirou) |
| qualquer não terminal → CANCELADO | Admin, Atendente, técnico vinculado; **Solicitante** só na própria OS PRESENCIAL ainda RECEBIDO e sem equipamento recebido | `justificativa`. Se o equipamento foi recebido, `retiradoPor` (a devolução é registrada junto). |

Regras gerais:

- ENTREGUE e CANCELADO são **finais**: nenhuma mudança depois.
- Repetir o status atual é recusado.
- `prazoPrevisto` só pode vir no corpo da transição RECEBIDO → EM_ANALISE. Fora dela, use a rota de prazo.
- O Atendente não inicia, finaliza nem reabre OS: essas ações são do técnico vinculado ou do Admin.
- Toda transição grava um evento `STATUS` (anterior → novo, com a justificativa).
- Uma OS **FINALIZADO** ainda não entregue também pode ser cancelada. Isso é intencional (ver [14](14-decisoes-de-projeto.md)).

### Prazo

`PATCH /os/{id}/prazo` com `prazoPrevisto`, `justificativa` e `versao`. Só Admin ou técnico vinculado, com a OS em atendimento e sem data no passado. Grava o evento `PRAZO`.

## Registros (linha do tempo)

`POST /os/{id}/registros` com `tipo`, `texto` e `versao`. Registros **não podem ser editados nem apagados** (trigger no banco).

| Tipo | Quem cria | Quando | Solicitante vê? |
|---|---|---|---|
| DIAGNOSTICO | Admin ou técnico vinculado | Só em EM_ANALISE | Não |
| ACAO | Admin ou técnico vinculado | Só em EM_ANALISE | Não |
| OBSERVACAO (nota interna) | Equipe que vê a OS | Até ENTREGUE ou CANCELADO | Não |
| ORIENTACAO (recado ao solicitante) | Equipe que vê a OS | Até ENTREGUE ou CANCELADO | **Sim** |
| OBSERVACAO_SOLICITANTE | Só o solicitante dono | Com a OS em atendimento | **Sim** |

Criar um registro também incrementa a `versao` da OS.

Consultas de histórico:

- `GET /os/{id}/historico-status`: linha "aberta" mais todos os eventos STATUS. Qualquer um que veja a OS.
- `GET /os/{id}/eventos`: todos os eventos. Só a equipe.
- `GET /os/{id}/tecnicos/historico`: entradas e saídas de técnicos. Só a equipe.

## Bancada: recebimento, backup, entrega e descarte

```
Triagem BANCADA (ou escalonamento)
   → RECEBIMENTO (Admin/Atendente):
        equipamento ativo do mesmo setor da OS, acessórios,
        protocolo de backup:
          com backup → escopo + mídia do TI → situação PENDENTE
          sem backup → confirmação de ciência do risco → termo gravado
   → iniciar análise (exige protocolo completo)
   → backup: PENDENTE → CONCLUIDO → RESTAURADO_DEVOLVIDO (Admin/Atendente)
   → finalizar (exige RESTAURADO_DEVOLVIDO quando houve backup)
   → ENTREGUE (Admin/Atendente, com nome de quem retirou)
   → DESCARTE do backup na mídia do TI (Admin/Atendente),
     em até 30 dias após a entrega
```

### Recebimento

`POST /os/{id}/recebimento` → `RecebimentoOsService.receber`

- Só com modalidade BANCADA e status RECEBIDO, e só uma vez.
- O equipamento precisa estar **cadastrado**, ativo e no **mesmo setor** da OS. Se não estiver cadastrado, cadastre-o antes em Equipamentos.
- Preferência de backup: se o solicitante já respondeu na abertura, **vale a resposta da abertura** (inclusive o escopo). Só OS antigas, sem essa resposta, usam `backupSolicitado` e `escopoBackup` do corpo.
- Com backup: `midiaTi` (identificação do HD ou pendrive do TI) é obrigatória.
- Sem backup: `cienciaRiscoConfirmada = true` é obrigatório. O sistema grava o termo padrão (`TERMO_CIENCIA_RISCO`), o solicitante como quem deu ciência e o horário.
- Grava a OS via SQL (com controle de versão), cria `os_backup` e registra os eventos `RECEBIMENTO` e `BACKUP`.

### Backup

- `PATCH /os/{id}/backup` com `situacao` e `versao`: segue estritamente PENDENTE → CONCLUIDO → RESTAURADO_DEVOLVIDO.
- `POST /os/{id}/backup/descarte` com `descarteConfirmado = true` e `versao`: só depois de RESTAURADO_DEVOLVIDO **e** da entrega do equipamento.
- `GET /os/backups/descarte-pendente`: lista os backups entregues e ainda não descartados, com `limiteDescarteEm` (entrega + 30 dias) e `descarteAtrasado`.

> **O sistema não apaga arquivos.** A mídia do TI é só um texto de identificação. O descarte real (apagar os dados do HD ou pendrive) é feito por uma pessoa **antes** de confirmar no sistema.

## Exclusão

`DELETE /os/{id}` (só Admin) faz **exclusão lógica**. Bloqueada se o equipamento foi recebido e não devolvido, ou se há backup solicitado ainda não descartado. A OS some de todas as listas, buscas e relatórios.

## Correção de patrimônio

`PATCH /os/{id}/patrimonio` (Admin ou técnico vinculado) corrige o `patrimonioInformado` de uma OS não encerrada e grava um evento `PATRIMONIO`.

> Até a V16 esse tipo de evento não estava na lista do CHECK `ck_os_evento_tipo`, e a correção falhava com 409. A **V17** corrige isso.

## Busca e listagem

- `GET /os`: lista simples, sem paginação, do que o usuário pode ver. Usada na Agenda.
- `GET /os/busca`: busca paginada, usada na tela principal e no Histórico.

Filtros de `/os/busca` (todos opcionais, combináveis):

| Parâmetro | Efeito |
|---|---|
| `id`, `setorId`, `status`, `modalidade` | Igualdade |
| `equipamentoId`, `patrimonio`, `numeroSerie` | Pelo equipamento **recebido** (não pelo patrimônio digitado) — só equipe |
| `tecnicoId` | OS com esse técnico ativo — só equipe |
| `backupEmAberto=true` | Backup solicitado em PENDENTE ou CONCLUIDO — só equipe |
| `atrasadas=true` | Em atendimento com prazo vencido |
| `encerrada=true/false` | Encerrada = ENTREGUE, CANCELADO, ou FINALIZADO fora da bancada (em bancada, FINALIZADO ainda espera a entrega) |
| `inicio`, `fim` | Data de abertura (`AAAA-MM-DD`, fuso de São Paulo, fim inclusivo) |
| `pagina` (padrão 0), `tamanho` (padrão 20, máximo 100) | Paginação |

Ordenação: mais recentes primeiro. Resposta: `{ conteudo, pagina, tamanho, totalElementos, totalPaginas }`.

A busca é feita em duas etapas: o SQL dinâmico encontra os IDs da página e o JPA carrega as OS (`buscarPorIds`) com setor e usuários de uma vez.

## Relatório

`GET /relatorios/os?inicio=&fim=&setorId=&status=` (Admin e Atendente) devolve total, quantas atrasadas, contagem por status, por modalidade e por setor. Usa `GROUPING SETS` numa única consulta.

## Onde mexer para…

| Quero… | Arquivos |
|---|---|
| Mudar uma regra de transição | `FluxoOsService` (+ teste em `FluxoOsServiceTest`) |
| Mudar quem pode ver uma OS | `AcessoOsService.consultar`, `BuscaOsRepository` (filtro por perfil) e `OrdemServicoService.listar` — **os três** |
| Acrescentar um campo à OS | ver [13-receitas.md](13-receitas.md#adicionar-um-campo-à-os) |
| Acrescentar um status | ver [13-receitas.md](13-receitas.md#adicionar-um-status-ou-transição) |
| Mudar o que o solicitante vê | `OrdemServicoResponse.de(..., visaoSolicitante)` e `RegistroOsRepository.listar` |
