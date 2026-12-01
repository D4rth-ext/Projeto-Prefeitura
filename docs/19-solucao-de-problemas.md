# 19 — Solução de problemas

Organizado pelo sintoma. Para ver o erro real do backend, no servidor: `sudo journalctl -u prefeitura-manutencao -n 200`. Em desenvolvimento, olhe o console do `mvn spring-boot:run`.

## O backend não sobe

| Mensagem no log | Causa | Solução |
|---|---|---|
| `Configure APP_ADMIN_INICIAL_EMAIL e APP_ADMIN_INICIAL_SENHA.` | Não há nenhum ADMIN ativo no banco | Ver [13 — Recuperar o acesso de administrador](13-receitas.md#recuperar-o-acesso-de-administrador) |
| `O e-mail do administrador inicial já está cadastrado.` | O e-mail do admin inicial já pertence a outra conta | Use outro e-mail |
| `A senha deve ter no mínimo 8 caracteres, com letra e número.` na inicialização | `APP_ADMIN_INICIAL_SENHA` fraca | Troque a senha |
| `Could not resolve placeholder 'JWT_SECRET'` ou erro de chave | `JWT_SECRET` ausente. Em desenvolvimento, quase sempre é o perfil `local` desligado (o log mostra `No active profile set`), por exemplo ao rodar pelo IntelliJ | Em produção, defina no `.env`. Em desenvolvimento, ative o perfil `local` ([02](02-ambiente-local.md#rodando-pelo-intellij-botão-run)) |
| `WeakKeyException` / `The specified key byte array is ... bits` | `JWT_SECRET` com menos de 32 bytes | Use `openssl rand -base64 48` |
| `Connection refused` / `Connection to localhost:5432 refused` | PostgreSQL parado ou em outra porta | `sudo systemctl status postgresql` |
| `password authentication failed for user` | Usuário ou senha do banco errados | Confira `DB_USER` e `DB_PASSWORD` |
| `database "manutencao" does not exist` | `DB_URL` não definida, usando o padrão | Em produção o banco é `prefeitura_manutencao`; defina `DB_URL` |
| `Validate failed: Migrations have failed validation` / `checksum mismatch` | Um arquivo de migração já aplicado foi editado | Desfaça a edição do arquivo antigo e crie uma migração nova. **Nunca** use `flyway repair` em produção sem entender o que mudou. |
| `Detected applied migration not resolved locally` | O banco tem uma migração que o JAR não tem (JAR mais antigo que o banco) | Publique o JAR correto ou restaure o banco compatível |
| `Schema-validation: missing column [...]` / `wrong column type` | Entidade JPA não bate com o banco | Falta migração, ou a entidade foi alterada sem ela |
| `collation "und-x-icu" for encoding "UTF8" does not exist` (na V6) | PostgreSQL sem ICU | Instale um PostgreSQL com ICU (pacotes oficiais têm) |
| `Port 8080 was already in use` | Outra instância rodando | `sudo systemctl stop prefeitura-manutencao` ou encerre o processo |

## Erros na tela

| O usuário vê | Causa provável | O que fazer |
|---|---|---|
| "E-mail ou senha inválidos." com a senha certa | Conta inativa, cadastro pendente ou rejeitado, ou senha temporária vencida (24 h) | Como Admin, confira a conta em Usuários / Aprovação de cadastros; gere nova senha temporária |
| "Muitas tentativas. Aguarde um minuto…" para vários usuários ao mesmo tempo | O Nginx não está enviando `X-Forwarded-For`, então todos contam como o mesmo IP | Conferir o Nginx ([12](12-implantacao-operacao.md#frontend-e-nginx)) |
| Volta sozinho para o login | Token expirou (8 h), 15 min sem uso, senha alterada ou conta inativada | Comportamento esperado |
| "A OS foi alterada. Consulte novamente…" | Outra pessoa salvou a OS antes (versão desatualizada) | Recarregar a OS e refazer a ação |
| "OS não encontrada" para um técnico | Técnico não está vinculado à OS | Atendente ou Admin vincula na triagem |
| "Operação viola uma regra de integridade dos dados." ao editar patrimônio | Servidor ainda sem a V17 | Publicar a versão com a V17 |
| Página de erro "413 Request Entity Too Large" ao enviar foto | Limite do Nginx (1 MB padrão) | `client_max_body_size 3m;` no Nginx |
| "A foto excede o limite de 2 MB." | Foto maior que 2 MB | Reduzir a imagem |
| 404 do Nginx ao recarregar uma página interna | Falta `try_files ... /index.html` | Ver [12](12-implantacao-operacao.md#frontend-e-nginx) |
| Tela em branco depois de publicar | Navegador com arquivos antigos, ou `dist/` copiado incompleto | Ctrl+F5; conferir `/opt/prefeitura-manutencao/dashboard/index.html` e `assets/` |
| "502 Bad Gateway" | Nginx não alcança o backend (parado ou subindo) | `systemctl status prefeitura-manutencao`; ver o log |
| Rótulo aparece como código (`AGUARDANDO_PECA`) | Valor de enum sem rótulo no frontend | Acrescentar em `utils/osLabels.js` |
| Solicitante não consegue abrir OS: "setor inativo" | O setor do solicitante foi inativado | Reativar o setor ou mudar o setor do usuário |

## Desenvolvimento

| Sintoma | Causa | Solução |
|---|---|---|
| Erro de CORS no navegador | Frontend acessando a API direto por outra porta ou domínio | Use o proxy do Vite (chame `/api/...`, não `http://localhost:8080/...`) ou inclua a origem em `CorsConfig` |
| `npm run dev` abre, mas a API responde 404 ou erro de conexão | Backend não está rodando na 8080 | Suba o backend |
| Service worker não registra no `npm run dev` | Ele só é registrado no build de produção | `npm run build && npm run preview -- --host localhost` |
| Versões diferentes de dependências entre máquinas | Instalação com `npm install` ou outro gerenciador | Use `npm ci` |
| 401 em toda chamada pelo Postman | Falta `Authorization: Bearer <token>` ou o token é de antes de uma troca de senha | Faça login de novo |
| 403 com token válido | O perfil não tem acesso à rota | Ver a matriz em [05](05-seguranca-permissoes.md#matriz-de-permissões) |
| 400 "JSON inválido. Verifique os tipos…" | Valor de enum digitado errado ou data em formato errado | Enums exatos (`EM_ANALISE`), datas `AAAA-MM-DD` |

## Consultas úteis no banco

```sql
-- Últimas mudanças de uma OS
SELECT tipo, valor_anterior, valor_novo, motivo, criado_em
FROM os_evento WHERE os_id = 42 ORDER BY criado_em;

-- Técnicos ativos de uma OS
SELECT u.nome FROM os_tecnico t JOIN usuario u ON u.id = t.tecnico_id
WHERE t.os_id = 42 AND t.saida_em IS NULL;

-- Admins ativos
SELECT id, nome, email FROM usuario WHERE perfil = 'ADMIN' AND ativo;

-- Cadastros pendentes
SELECT id, nome, email, criado_em FROM usuario WHERE situacao_cadastro = 'PENDENTE';

-- OS atrasadas
SELECT id, status, prazo_previsto FROM ordem_servico
WHERE excluida_em IS NULL AND status IN ('RECEBIDO','EM_ANALISE','AGUARDANDO_PECA')
  AND prazo_previsto < current_date;
```

Consultas de leitura podem ser feitas com segurança. **Não altere dados direto no banco** salvo em procedimentos documentados (ver [13](13-receitas.md)): o banco tem regras e triggers que a aplicação espera, e as tabelas de histórico recusam alterações.
