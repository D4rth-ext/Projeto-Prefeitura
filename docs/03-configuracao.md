# 03 — Configuração

Toda configuração que muda entre ambientes vem de **variáveis de ambiente**. Valores fixos que talvez precisem mudar um dia estão listados no fim deste arquivo, com o arquivo onde ficam.

## Arquivos de configuração do backend

| Arquivo | Quando é usado |
|---|---|
| `src/main/resources/application.yml` | Sempre. Define tudo e lê as variáveis de ambiente. |
| `src/main/resources/application-local.yml` | Só com o perfil `local` ativo. Fornece senha `dev` do banco e uma chave JWT de desenvolvimento. |

O perfil `local` é ativado automaticamente por `mvn spring-boot:run`, porque o `pom.xml` configura o `spring-boot-maven-plugin` com `<profile>local</profile>`. **Ao rodar o JAR com `java -jar`, o perfil `local` não é ativado**, que é o comportamento correto em produção. Nunca defina `SPRING_PROFILES_ACTIVE=local` no servidor.

## Variáveis de ambiente do backend

| Variável | Obrigatória | Padrão | Descrição |
|---|---|---|---|
| `DB_URL` | Em produção, sim | `jdbc:postgresql://localhost:5432/manutencao` | URL JDBC do banco. **No servidor da Prefeitura o banco se chama `prefeitura_manutencao`**, então esta variável precisa estar definida. |
| `DB_USER` | Em produção, sim | `manutencao` | Usuário do banco |
| `DB_PASSWORD` | Sim | vazio (`dev` no perfil local) | Senha do banco |
| `JWT_SECRET` | **Sim** | nenhum (o perfil local tem uma chave de desenvolvimento) | Chave HMAC para assinar os tokens. Precisa ter **pelo menos 32 bytes**. Sem ela a aplicação não sobe. Trocá-la desloga todos os usuários. |
| `APP_ADMIN_INICIAL_EMAIL` | Só com banco sem admin ativo | vazio | E-mail do admin criado na inicialização |
| `APP_ADMIN_INICIAL_SENHA` | Só com banco sem admin ativo | vazio | Senha desse admin (8+ caracteres, letra e número) |
| `PORT` | Não | `8080` | Porta HTTP do backend. O Nginx de produção aponta para 8080. |
| `WHATSAPP_VERIFY_TOKEN` | Não | vazio | Token de verificação do webhook da Meta |
| `WHATSAPP_APP_SECRET` | Não | vazio | Segredo do app Meta, usado para validar a assinatura das mensagens. **Vazio = webhook recusa tudo** (bot desligado). |
| `WHATSAPP_ACCESS_TOKEN` | Não | vazio | Token para enviar respostas pela API da Meta. Vazio = o bot não responde. |
| `WHATSAPP_PHONE_NUMBER_ID` | Não | vazio | ID do número de WhatsApp Business |
| `WHATSAPP_API_VERSION` | Não | `v23.0` | Versão da Graph API |

Gerar uma chave JWT forte (Linux):

```bash
openssl rand -base64 48
```

### Sobre o admin inicial

O `AdminSeed` (`common/seed/AdminSeed.java`) roda a cada inicialização:

- Se já existe pelo menos um `ADMIN` **ativo**, não faz nada.
- Se não existe, exige `APP_ADMIN_INICIAL_EMAIL` e `APP_ADMIN_INICIAL_SENHA`. Sem elas, **a aplicação falha ao subir** com a mensagem `Configure APP_ADMIN_INICIAL_EMAIL e APP_ADMIN_INICIAL_SENHA.`
- Se o e-mail informado já pertence a outra conta, também falha.

Isso evita um sistema sem nenhum administrador. Também significa que **inativar o último admin** e reiniciar o serviço exige definir essas variáveis de novo. A receita de recuperação está em [13-receitas.md](13-receitas.md#recuperar-o-acesso-de-administrador).

## Configuração do frontend

| Item | Onde | Valor atual |
|---|---|---|
| URL da API | variável `VITE_API_URL` **no momento do build** | não definida → usa `/api/v1` (relativo). Com o Nginx de produção servindo tudo na mesma origem, não é preciso definir. |
| Porta do servidor de desenvolvimento | `vite.config.js` → `server.port` | `3000` |
| Proxy de desenvolvimento | `vite.config.js` → `server.proxy['/api']` | `http://localhost:8080` |

Variáveis `VITE_*` são embutidas no JavaScript na hora do `npm run build`. Mudá-las exige gerar e publicar o build de novo.

## CORS

`common/config/CorsConfig.java` libera chamadas de outras origens para `/api/**`. Lista atual:

- `http://localhost:5173`
- `http://localhost:3000`

**Em produção o CORS não é usado**, porque o navegador acessa o dashboard e a API pela mesma origem (`http://IP_DO_SERVIDOR`) através do Nginx. Só será preciso mexer aqui se o frontend for hospedado em outro domínio ou porta.

## Valores fixos no código

| O quê | Valor | Onde mudar |
|---|---|---|
| Validade do token JWT | 480 min (8 h) | `application.yml` → `app.jwt.expiracao-minutos` |
| Logout por inatividade no navegador | 15 min | `dashboard-web/src/context/AuthContext.jsx` |
| Tamanho máximo da foto de perfil | 2 MB (requisição até 3 MB) | `application.yml` → `spring.servlet.multipart`, e `FotoPerfilService.LIMITE_BYTES` |
| Limite de tentativas de login | 30 por minuto por endereço IP | `auth/service/LimiteAutenticacao.java` |
| Limite de autocadastros | 5 por minuto por endereço IP | `auth/service/LimiteAutenticacao.java` |
| Validade da senha temporária | 24 h | `UsuarioService.redefinirSenha` |
| Política de senha | 8+ caracteres, ao menos uma letra e um número, até 72 bytes | `usuario/service/PoliticaSenha.java` e o `pattern` dos formulários do frontend |
| Prazo para descartar o backup | 30 dias após a entrega | `os/repository/BackupOsRepository.java` |
| Fuso horário das regras de data | `America/Sao_Paulo` | constantes `FUSO` em `FluxoOsService`, `RelatorioOsService`, `AgendamentoService`, e em `OrdemServico.isAtrasada()` |
| Fuso de gravação no banco | UTC | `application.yml` → `hibernate.jdbc.time_zone` |
| Telefone do DTI na tela "Esqueci minha senha" | (55) 3968-1133 | `dashboard-web/src/pages/EsqueciSenha.jsx` |

### Endereço real do usuário atrás do Nginx

O `LimiteAutenticacao` conta as tentativas por `request.getRemoteAddr()`. Atrás do Nginx, toda requisição chega de `127.0.0.1`; sem tratamento, o limite seria global (30 logins por minuto para a Prefeitura inteira). Por isso o `application.yml` tem:

```yaml
server:
  forward-headers-strategy: native
  tomcat:
    remoteip:
      internal-proxies: '127\.0\.0\.1|0:0:0:0:0:0:0:1|::1'
```

Com isso, o Tomcat usa o IP real informado pelo Nginx no cabeçalho `X-Forwarded-For`, mas **só confia nesse cabeçalho quando a requisição vem do próprio servidor**. Um usuário da rede que tente forjar o cabeçalho não consegue escolher o próprio IP. O Nginx precisa enviar `X-Forwarded-For` (ver [12](12-implantacao-operacao.md#frontend-e-nginx)). Se um dia o Nginx ficar em outra máquina, acrescente o IP dela em `internal-proxies`.
