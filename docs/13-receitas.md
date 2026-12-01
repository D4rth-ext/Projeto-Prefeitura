# 13 — Receitas (passo a passo)

Roteiros para as mudanças mais comuns. Todos partem do ambiente local ([02](02-ambiente-local.md)) e terminam com o checklist de [17](17-como-contribuir.md#checklist-de-toda-mudança).

---

## Adicionar um campo à OS

Exemplo: "ramal de contato" informado na abertura.

1. **Migração** `V18__ramal_contato_os.sql`:
   ```sql
   ALTER TABLE ordem_servico ADD COLUMN ramal_contato VARCHAR(10);
   ```
2. **Entidade** `os/domain/OrdemServico.java`: campo com `@Column(name = "ramal_contato", length = 10)`, getter e inclusão no método de negócio que o preenche (`preencherAbertura` e `editarSolicitacao`).
3. **DTO de entrada** `AberturaOsRequest` (e `EdicaoSolicitacaoRequest`, se for editável): componente novo com validação (`@Size(max = 10)`). Atenção ao construtor auxiliar de 3 argumentos, usado pelo WhatsApp: acrescente o valor padrão.
4. **Service** `OrdemServicoService.abrir` e `editarSolicitacao`: repassar o valor.
5. **DTO de saída** `OrdemServicoResponse`: componente novo e preenchimento em `de(...)`. Decida se o solicitante pode vê-lo (`visaoSolicitante ? null : ...`).
6. **Busca e relatório:** se for filtrável, acrescente em `BuscaOsRequest` e `BuscaOsRepository`.
7. **Frontend:** campo em `components/CamposChamado.jsx` (usado na abertura e na edição); exibição em `pages/OsDetalhe.jsx`.
8. **Teste:** rode o backend (o `validate` do Hibernate confere a entidade), abra uma OS e confira o campo.
9. **Documentação:** [07](07-ordem-de-servico.md) (campos), [09](09-api-referencia.md) (corpo) e [CHANGELOG.md](CHANGELOG.md).

---

## Adicionar um valor a um enum

Exemplo: categoria `TELEFONE`.

1. **Enum Java** `CategoriaOs`: acrescente o valor e ajuste `permiteBackup()`.
2. **Migração** substituindo o CHECK. Descubra o nome da constraint antes:
   ```sql
   -- psql: \d+ ordem_servico
   ALTER TABLE ordem_servico DROP CONSTRAINT ordem_servico_categoria_check;
   ALTER TABLE ordem_servico ADD CONSTRAINT ordem_servico_categoria_check
       CHECK (categoria IN ('NAO_LIGA','LENTO','SEM_REDE','IMPRESSORA','SISTEMA','EMAIL','TELEFONE','OUTRO'));
   ```
   Confira também o tamanho da coluna (`VARCHAR(20)` em `categoria`).
3. **Frontend** `utils/osLabels.js`: rótulo em `CATEGORIAS` e, se for o caso, em `CATEGORIAS_COM_BACKUP`.
4. **WhatsApp:** o menu numerado em `WhatsAppBotService` (`categoria()` e `categoriaNome()`).

O mesmo vale para tipos de **evento** (`os_evento.tipo`), que não são enum Java: são textos passados a `registrarEvento(...)`. Todo tipo novo precisa entrar no CHECK `ck_os_evento_tipo` e no mapa de rótulos em `OsDetalhe.jsx`.

---

## Adicionar um status ou transição

1. **Enum** `StatusOs`: valor novo; revise `emAtendimento()` e `terminal()`.
2. **Migração** do CHECK de `ordem_servico.status`. Revise o índice parcial `idx_os_prazo_aberta` e o CHECK `ck_os_equipamento_bancada`, que listam status.
3. **`FluxoOsService.alterarStatus`:** um `else if` para cada transição nova, com quem pode (`acesso.exigir...`) e as pré-condições. Transições não listadas caem em "Transição de status não permitida.".
4. **Consultas que listam status em SQL:** `BuscaOsRepository` (`encerrada`, `atrasadas`), `RelatorioOsService` (`atrasadas`), `OrdemServico.isAtrasada()`, `EquipamentoService.statusDeConsertoConcluido()`.
5. **Frontend:** `osLabels.js` (rótulo), `StatusBadge.jsx` (cor), botões em `OsDetalhe.jsx`.
6. **Teste** em `FluxoOsServiceTest`.
7. Atualize o diagrama em [07](07-ordem-de-servico.md#transições-de-status).

---

## Adicionar um endpoint

1. **DTO** de entrada (record com validação) e de saída (record com `de(...)`).
2. **Service:** método `@Transactional` (se grava) que:
   - carrega o usuário com `acesso.usuario(email)`;
   - confere a permissão (`exigirGestao`, `exigirEquipe`, `consultar`, ...);
   - confere a `versao`, se alterar uma OS;
   - aplica a regra e lança `RegraNegocioException` com mensagem clara em português.
3. **Controller:** recebe `Principal principal` e repassa `principal.getName()`.
4. **`SecurityConfig`:** se a rota precisa de regra de URL diferente de "qualquer perfil autenticado", acrescente-a **antes** de `anyRequest()`. A ordem importa: a primeira regra que casar vale.
5. **Frontend:** função em `src/api/<recurso>.js`.
6. Documente em [09](09-api-referencia.md).

---

## Mudar a permissão de um perfil

Exemplo: permitir que o Atendente inicie a análise.

1. `SecurityConfig`: a rota já permite o Atendente? (`/os/**` permite todos.)
2. Service: em `FluxoOsService.iniciar`, `exigirTecnicoOuAdmin` barra o Atendente. Troque a verificação.
3. `App.jsx` e `Sidebar.jsx`: rota e menu, se for tela nova.
4. Botões em `OsDetalhe.jsx` / `OperacoesOs.jsx` que testam `perfil`.
5. Teste com o perfil afetado **e** com um perfil que continua sem permissão.
6. Atualize a matriz em [05](05-seguranca-permissoes.md#matriz-de-permissões).

---

## Adicionar uma tela

1. `src/pages/NovaTela.jsx`.
2. Rota em `App.jsx`, dentro de `<RotaProtegida perfisPermitidos={[...]}>` e de `<Layout>`.
3. Item em `ITENS` de `components/Sidebar.jsx` com os mesmos perfis.
4. Chamadas à API em `src/api/`.
5. Estilos em `styles/theme.css`, reaproveitando as classes existentes (`card`, `btn-primary`, `btn-secondary`, `field`, `form-stack`, `muted`).

---

## Cadastrar um tipo de equipamento

Não há tela. Crie uma migração:

```sql
INSERT INTO tipo_equipamento (nome) VALUES ('Tablet');
```

---

## Recuperar o acesso de administrador

Caso: ninguém lembra a senha do único admin, ou o único admin foi inativado.

**Opção A — outro admin ativo existe:** ele gera uma senha temporária pela tela de Usuários.

**Opção B — nenhum admin ativo:**

1. No servidor, edite `/etc/prefeitura-manutencao.env` e acrescente:
   ```bash
   APP_ADMIN_INICIAL_EMAIL=admin.recuperacao@<dominio>
   APP_ADMIN_INICIAL_SENHA=<senha forte com letra e número>
   ```
   O e-mail **não pode** já existir no sistema.
2. `sudo systemctl restart prefeitura-manutencao`. O `AdminSeed` cria o admin.
3. Entre com ele, reative ou redefina a senha do admin original.
4. **Remova as duas linhas do `.env`** e, se quiser, inative a conta de recuperação.

**Opção C — existe admin ativo, mas ninguém sabe a senha:** o `AdminSeed` não age, porque já existe um admin. Gere um hash BCrypt e grave direto no banco:

```bash
# hash BCrypt (exige o pacote apache2-utils)
htpasswd -bnBC 10 "" 'NovaSenha123' | tr -d ':\n' | sed 's/^\$2y/\$2a/'
```

```sql
UPDATE usuario
SET senha_hash = '<hash>', revisao_senha = gen_random_uuid(), senha_temporaria_expira_em = NULL
WHERE email = '<email do admin>';
```

---

## Trocar a chave JWT

1. Gere uma chave nova: `openssl rand -base64 48`.
2. Substitua `JWT_SECRET` no `.env` e reinicie o serviço.
3. Todos os usuários são deslogados e precisam entrar de novo. Faça fora do horário de uso.

---

## Ativar o bot de WhatsApp

Ver [16-melhorias-futuras.md](16-melhorias-futuras.md#ativar-o-whatsapp). Exige HTTPS público.
