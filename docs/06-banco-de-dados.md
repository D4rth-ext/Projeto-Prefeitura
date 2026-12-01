# 06 — Banco de dados

PostgreSQL. A estrutura é criada **somente** pelo Flyway, com os arquivos em `manutencao-backend/src/main/resources/db/migration/`. O Hibernate roda com `ddl-auto: validate`: ele não cria nem altera nada, só confere na inicialização se as entidades JPA batem com as tabelas.

## Diagrama das tabelas

```
setor ◄──────────── usuario (setor_id só para SOLICITANTE)
  ▲                    ▲  ▲   ▲
  │                    │  │   └── usuario_foto_perfil (1:1)
  │                    │  ├────── usuario_evento_senha   (auditoria, imutável)
  │                    │  └────── usuario_evento_cadastro (auditoria, imutável)
  │                    │
  ├── equipamento ─────┼──► tipo_equipamento
  │        ▲           │
  │        │           │ solicitante_id, aberto_por_id, excluida_por_id
  └── ordem_servico ◄──┘
           ▲
           ├── os_tecnico   (N técnicos por OS, com entrada e saída)
           ├── os_evento    (auditoria automática, imutável)
           ├── os_registro  (linha do tempo escrita por pessoas, imutável)
           ├── os_backup    (1:1, protocolo de backup)
           └── agendamento  (os_id opcional; também tecnico_id e setor_id)

whatsapp_conversa, whatsapp_mensagem_processada  (independentes)
flyway_schema_history                            (controle do Flyway)
```

## Tabelas

| Tabela | Conteúdo | Pontos importantes |
|---|---|---|
| `setor` | Setores da Prefeitura | Nome único ignorando maiúsculas e espaços (índice `uq_setor_nome`, com collation ICU). Inativação lógica (`ativo`). |
| `usuario` | Todas as contas | E-mail único sem diferenciar maiúsculas. `perfil` com CHECK. **Solicitante sempre tem setor; equipe nunca tem** (`ck_usuario_setor`). `revisao_senha` invalida tokens. `situacao_cadastro` e `senha_temporaria_expira_em`. |
| `tipo_equipamento` | Computador, Notebook, Monitor, Impressora, Nobreak, Switch/Roteador, Telefone IP, Outro | Inseridos pela V1. Não há tela para cadastrar tipos. |
| `equipamento` | Bens patrimoniados | Exige patrimônio **ou** número de série. Patrimônio único (incluindo inativos). Série única por marca. |
| `ordem_servico` | As OS | Ver [07](07-ordem-de-servico.md). `versao` para concorrência. Exclusão lógica (`excluida_em`, `excluida_por_id`). |
| `os_tecnico` | Vínculo técnico ↔ OS | Um vínculo **ativo** por par (OS, técnico) (`saida_em is null`). Saída exige motivo. |
| `os_evento` | Mudanças automáticas: STATUS, MODALIDADE, PRIORIDADE, PRAZO, TECNICO_ENTROU, TECNICO_SAIU, RECEBIMENTO, BACKUP | **Imutável** (trigger). CHECK lista os tipos aceitos. |
| `os_registro` | Diagnóstico, ação, observação, orientação, observação do solicitante | **Imutável** (trigger). |
| `os_backup` | Protocolo de backup de OS em bancada | Com backup: escopo, mídia e situação. Sem backup: quem deu ciência, quando e o termo. Descarte só após devolução. |
| `agendamento` | Compromissos dos técnicos | `fim > inicio`. Tem `versao`. |
| `usuario_foto_perfil` | Foto JPEG/PNG em `bytea` | Apagada junto com o usuário (`on delete cascade`, mas usuários nunca são apagados). |
| `usuario_evento_senha` | Quem alterou a senha de quem e quando | Imutável |
| `usuario_evento_cadastro` | Aprovações e rejeições de cadastro | Imutável |
| `whatsapp_conversa` | Estado da conversa do bot por telefone | |
| `whatsapp_mensagem_processada` | IDs de mensagens já tratadas (evita duplicar) | |

## Histórico das migrações

| Versão | O que faz |
|---|---|
| V1 | `setor`, `usuario`, `tipo_equipamento` (com os 8 tipos), `equipamento` |
| V2 | `ordem_servico`, `os_tecnico`, `os_evento`, `os_registro`, `os_backup`, `agendamento` |
| V3 | Termo de ciência de risco no backup; tipos `RECEBIMENTO` e `BACKUP` em `os_evento`; regra de recebimento só em bancada |
| V4 | `versao` em `agendamento`; índices de busca; CHECKs de protocolo de backup completo e de descarte (`NOT VALID`); **triggers de imutabilidade** de `os_evento` e `os_registro` |
| V5 | `usuario.revisao_senha`; tabela `usuario_evento_senha`; remove `anydesk_id` (depois devolvido pela V15) |
| V6 | Nome de setor único ignorando caixa e espaços (**exige ICU**) |
| V7 | Tipo de registro `OBSERVACAO_SOLICITANTE` |
| V8 | Tabelas do bot de WhatsApp |
| V9 | Importa setores da lista telefônica municipal, com ramais em `telefone` |
| V10 | Exclusão lógica de OS |
| V11 | Aprovação de cadastro e senha temporária; tabela `usuario_evento_cadastro` |
| V12 | Preferência de backup informada já na abertura (`backup_solicitado`, `escopo_backup`) |
| V13 | Endereços oficiais dos setores (portal da Prefeitura) |
| V14 | Endereços específicos de algumas unidades |
| V15 | Devolve `ordem_servico.anydesk_id` (só o ID, nunca senha) |
| V16 | Tabela `usuario_foto_perfil` |
| V17 | Tipo `PATRIMONIO` em `os_evento` (corrige a correção de patrimônio da OS) |

> **Produção está na V15.** A V16 e a V17 serão aplicadas automaticamente na próxima publicação do JAR. Ver [CHANGELOG.md](CHANGELOG.md) e o procedimento em [12](12-implantacao-operacao.md#procedimento-de-atualização).

Para ver a versão aplicada num banco:

```sql
SELECT version, description, installed_on, success
FROM flyway_schema_history ORDER BY installed_rank;
```

## Regras que só o banco garante

Algumas regras estão **apenas** no banco, ou estão nele como segunda linha de defesa. Se o código tentar violá-las, a gravação falha com `DataIntegrityViolationException`, que vira **409**.

- **CHECKs de enum:** `perfil`, `categoria`, `modalidade`, `motivo_bancada`, `status`, `prioridade`, respostas rápidas, `os_evento.tipo`, `os_registro.tipo`, `os_backup.situacao`, `agendamento.status`, `situacao_cadastro`, tipo da foto.
- **Coerência da OS:** bancada além de RECEBIDO/CANCELADO exige equipamento (`ck_os_equipamento_bancada`); recebimento só em bancada com equipamento (`ck_os_recebimento_bancada`); escopo de backup obrigatório quando solicitado (`ck_os_backup_escopo`); exclusão sempre com autor (`ck_ordem_servico_exclusao`).
- **Protocolo de backup completo** (`ck_backup_resposta_completa`) e **descarte só de backup devolvido** (`ck_backup_descarte`). Os dois são `NOT VALID`: valem para gravações novas, mas não foram checados contra dados antigos.
- **Unicidade:** e-mail, nome de setor, patrimônio, série por marca, vínculo ativo de técnico, nome de tipo de equipamento.
- **Imutabilidade:** a função `impedir_alteracao_historico_os()` é chamada por triggers que bloqueiam `UPDATE` e `DELETE` (e `TRUNCATE` nas tabelas de usuário) em `os_evento`, `os_registro`, `usuario_evento_senha` e `usuario_evento_cadastro`.

> **Enum Java ⇄ CHECK do banco.** Os enums em `domain/` são gravados como texto (`@Enumerated(EnumType.STRING)`). Acrescentar um valor ao enum **sem** uma migração que atualize o CHECK faz a gravação falhar. O mesmo vale para os tipos de evento passados como texto em `registrarEvento(...)`. Ver a receita em [13](13-receitas.md#adicionar-um-valor-a-um-enum).

## Exclusões lógicas

Nada é apagado fisicamente pela aplicação:

| Tabela | Campo | Efeito |
|---|---|---|
| `setor` | `ativo` | Some das listas e do autocadastro; não recebe OS nem equipamentos novos |
| `usuario` | `ativo` | Não consegue entrar; técnico perde os vínculos |
| `equipamento` | `ativo` | Não pode ser recebido em OS nova |
| `tipo_equipamento` | `ativo` | (sem tela) |
| `ordem_servico` | `excluida_em` | Some de todas as consultas (`findById` já filtra) |

As consultas precisam filtrar por esses campos. Ao escrever SQL novo para `ordem_servico`, inclua `excluida_em is null`, salvo quando o objetivo for justamente ver excluídas (`buscarIncluindoExcluida`).

## Como criar uma migração

1. Crie `V18__descricao_curta.sql` em `db/migration/`, sempre com o **próximo número**.
2. Escreva SQL compatível com PostgreSQL 14+.
3. Rode o backend localmente; o Flyway aplica e o Hibernate valida as entidades.
4. Teste numa **cópia do banco de produção** antes de publicar (ver [12](12-implantacao-operacao.md)).

Regras:

- **Nunca edite uma migração que já rodou** em algum banco. O Flyway guarda um checksum de cada arquivo e recusa iniciar se ele mudar. Para corrigir, crie uma migração nova, como a V15 fez para desfazer a V5.
- **Não renomeie nem apague** migrações antigas.
- Ao trocar um CHECK, descubra o nome atual da constraint (`\d+ tabela` no psql). Algumas foram nomeadas automaticamente pelo PostgreSQL, por exemplo `os_evento_tipo_check` e `os_registro_tipo_check`.
- Mudanças em tabelas com JPA exigem atualizar a entidade no mesmo commit, senão o `validate` impede a inicialização.
- Prefira `NOT VALID` ao acrescentar CHECKs a tabelas com dados antigos de origem incerta, e valide depois com `ALTER TABLE ... VALIDATE CONSTRAINT`.

## Dados de catálogo de setores

Os setores iniciais vêm de três migrações:

- **V9** monta "Grupo - Nome" a partir da lista telefônica municipal e grava os ramais em `telefone`.
- **V13** e **V14** preenchem endereços a partir do portal da Prefeitura.

O frontend tem uma **cópia** dessa lista em `dashboard-web/src/utils/catalogoSetores.js`. Ela é usada para sugerir nomes ao cadastrar um setor e para exibir ramais. As duas listas não estão ligadas: mudar uma não muda a outra. Ver [15](15-pendencias-divida-tecnica.md).

## Requisito de ICU

A V6 usa `COLLATE "und-x-icu"`. O PostgreSQL precisa ter sido compilado com ICU, que é o caso dos pacotes oficiais de Debian/Ubuntu, do instalador Windows da EDB e da imagem Docker oficial. Sem ICU, a migração falha.

## Backup e restauração

Procedimentos em [12-implantacao-operacao.md](12-implantacao-operacao.md#backup-e-restauração).
