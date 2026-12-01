# 08 — Outros módulos

## Setores (`setor/`)

CRUD em `/api/v1/setores`. Consulta: Admin, Atendente e Técnico. Alteração: Admin e Atendente.

- Campos: `nome` (obrigatório, até 120), `telefone` (até 20; nos setores importados guarda os **ramais**, ex.: `"201 / 202"`), `email`, `endereco`.
- Nome único ignorando maiúsculas e espaços. O service confere antes (`existeNome`) e o índice `uq_setor_nome` garante no banco.
- `DELETE /setores/{id}` **inativa**; `PATCH /setores/{id}/reativar` reativa.
- `GET /setores?busca=&incluirInativos=` filtra por nome.
- `GET /auth/setores-publicos` (sem login) devolve só `id` e `nome` dos setores **ativos**, para o formulário de autocadastro.

Efeitos de um setor inativo:

- Não aparece no autocadastro nem aceita novos equipamentos.
- Solicitantes desse setor **continuam podendo entrar**, mas não conseguem abrir OS ("Não é possível abrir OS para um setor inativo.").
- Não pode ser escolhido para mudar o setor de um usuário nem em agendamentos.
- Equipamentos desse setor não podem ser reativados.

Não existe rota de histórico de setor no backend.

## Equipamentos e tipos (`equipamento/`)

CRUD em `/api/v1/equipamentos`; tipos (somente leitura) em `/api/v1/tipos-equipamento`. Mesmas permissões dos setores.

- Campos: `setorId` (ativo), `tipoId`, `marca`, `modelo`, `patrimonio`, `numeroSerie`, `observacoes`.
- **Patrimônio ou número de série é obrigatório.** O patrimônio é gravado em maiúsculas.
- Patrimônio único entre **todos** os equipamentos, inclusive inativos, para preservar o histórico. Número de série único por marca.
- `GET /equipamentos?setorId=&busca=&incluirInativos=`.
- Inativação e reativação como nos setores. Reativar exige setor ativo.
- `totalConsertos` na resposta conta as OS FINALIZADO ou ENTREGUE ligadas ao equipamento: pelo `equipamento_id` (recebidas em bancada) **ou** por `patrimonioInformado` igual ao patrimônio ou ao número de série do equipamento.

Os tipos são fixos (inseridos pela V1). Não há tela nem rota para criar tipos; um tipo novo exige uma migração (`INSERT INTO tipo_equipamento ...`).

## Usuários (`usuario/`)

Regras de contas e senhas estão em [05-seguranca-permissoes.md](05-seguranca-permissoes.md). Resumo das rotas:

| Rota | Uso |
|---|---|
| `GET /usuarios` | Lista todos, com `chamadosAbertos` para solicitantes (quantas OS a pessoa abriu) |
| `POST /usuarios` | Cria conta da equipe (`perfil`: ADMIN, ATENDENTE ou TECNICO). Nunca cria solicitante. |
| `PUT /usuarios/{id}` | Edita nome, e-mail e telefone da equipe |
| `PATCH /usuarios/{id}/ativo` | Ativa ou inativa (`{ "ativo": true }`) |
| `DELETE /usuarios/{id}` | Inativa |
| `PATCH /usuarios/{id}/setor` | Muda o setor de um solicitante ativo |
| `GET /usuarios/cadastros-pendentes` | Autocadastros aguardando decisão |
| `PATCH /usuarios/{id}/cadastro` | `{ "decisao": "APROVADO" }` ou `"REJEITADO"` |
| `PATCH /usuarios/{id}/senha` | Gera senha temporária |
| `PUT /usuarios/{id}/senha` | Admin define a senha de outro usuário |
| `PATCH /usuarios/me/senha` | Troca da própria senha |
| `GET /usuarios/solicitantes?setorId=&busca=` | Solicitantes ativos, para escolher na abertura de OS (Admin e Atendente) |
| `GET /solicitantes` | Lista resumida de solicitantes ativos de setores ativos |
| `GET /equipe` | Equipe ativa (sem solicitantes), para triagem e agenda |

Não há rota para o usuário editar os próprios dados (nome, telefone). A tela "Meu perfil" salva essas alterações **apenas no navegador**. Ver [16](16-melhorias-futuras.md).

### Foto de perfil

- `GET/PUT/DELETE /usuarios/me/foto` (todos os perfis). Envio em `multipart/form-data`.
- Aceita só JPEG ou PNG, até 2 MB. O tipo é detectado pelos bytes do arquivo e a imagem precisa abrir de fato.
- Guardada no banco (`usuario_foto_perfil.dados`, `bytea`), não em disco. Não há pasta de uploads para fazer backup.
- `GET /os/{id}/foto-solicitante` mostra a foto do solicitante para quem pode ver a OS.
- O componente `AvatarUsuario.jsx` carrega a imagem e mostra as iniciais quando não há foto.

## Agenda (`agenda/`)

`/api/v1/agendamentos` (Admin, Atendente e Técnico).

| Ação | Quem | Regras |
|---|---|---|
| `GET /agendamentos?tecnicoId=&status=&inicio=&fim=` | Equipe | Técnico só vê a própria agenda. Sem datas, devolve o mês atual. Período máximo de um ano. |
| `GET /agendamentos/{id}` | Equipe | Técnico só o próprio |
| `POST /agendamentos` | Admin, Atendente | Ver abaixo |
| `PUT /agendamentos/{id}` | Admin, Atendente | Só compromissos AGENDADO; exige `versao` |
| `PATCH /agendamentos/{id}/status` | Admin, Atendente | AGENDADO → CONCLUIDO ou CANCELADO; exige `versao` |

Campos: `tecnicoId` (técnico ativo), `osId` (opcional), `setorId` (opcional), `titulo`, `descricao`, `local`, `inicio`, `fim` (instantes ISO-8601), `versao`.

- `fim` depois de `inicio`.
- Com OS: a OS precisa estar em atendimento e o técnico precisa estar vinculado a ela. Sem `setorId`, usa o setor da OS; se informado, precisa ser o mesmo.
- O setor, quando há, precisa estar ativo.
- Agendamentos **não** mudam o status da OS.

## WhatsApp (`whatsapp/`) — desligado

O código de um bot de abertura de OS pela **WhatsApp Cloud API** (Meta) existe e funciona, mas **está fora do MVP e desligado** em produção.

### Como funciona

1. A Meta chama `GET /api/v1/whatsapp/webhook` para verificar o endpoint (`hub.verify_token` precisa ser igual a `WHATSAPP_VERIFY_TOKEN`).
2. Cada mensagem chega em `POST /api/v1/whatsapp/webhook`. A assinatura `X-Hub-Signature-256` é validada com `WHATSAPP_APP_SECRET`. **Sem esse segredo configurado, toda mensagem é recusada com 401**, e é isso que mantém o bot desligado.
3. `WhatsAppBotService` guarda o estado da conversa por telefone em `whatsapp_conversa`: `INICIO` → `CATEGORIA` (1 a 7) → `DESCRICAO` (5 a 2000 caracteres) → `CONFIRMAR` (SIM/NÃO). "CANCELAR" ou "SAIR" encerra a conversa a qualquer momento.
4. Ao confirmar, `OrdemServicoService.abrirPeloWhatsApp` procura **um único** Solicitante ativo cujo `telefone` corresponda ao número (com ou sem o 55), e abre a OS em nome dele. Nenhum ou mais de um cadastro com o mesmo telefone → mensagem de erro ao usuário.
5. As respostas saem por `WhatsAppPropertiesBridge` (Graph API). Sem `WHATSAPP_ACCESS_TOKEN` e `WHATSAPP_PHONE_NUMBER_ID`, nada é enviado.
6. `whatsapp_mensagem_processada` guarda o ID de cada mensagem para não processá-la duas vezes (a Meta pode reenviar).

### Limitações conhecidas

- A OS aberta pelo WhatsApp não tem contato, questionário nem preferência de backup (`backupSolicitado = false`).
- O webhook precisa de **HTTPS público**, o que a instalação atual não tem.
- Usa conta Meta Business e número próprios. Custos e termos de uso são responsabilidade da Prefeitura.

Para ativar, ver [16-melhorias-futuras.md](16-melhorias-futuras.md).
