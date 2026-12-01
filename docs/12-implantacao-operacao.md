# 12 — Implantação e operação

Como o sistema está instalado no servidor da Prefeitura, como atualizá-lo e como cuidar dele no dia a dia.

> Trechos marcados com **A CONFERIR** ainda precisam ser confirmados no servidor (arquivos reais do systemd, do Nginx e do `.env`). Procure por "A CONFERIR" para encontrar todos.

## Visão da instalação

```
Navegador ── http://IP_DO_SERVIDOR (porta 80)
               │
           ┌───▼──────────────────────────────────────────────┐
           │ Nginx                                            │
           │  /       → /opt/prefeitura-manutencao/dashboard  │
           │  /api    → proxy reverso → 127.0.0.1:8080        │
           └───┬──────────────────────────────────────────────┘
               │
           ┌───▼──────────────────────────────────────────────┐
           │ Serviço systemd "prefeitura-manutencao"          │
           │ usuário Linux: prefeitura-app                    │
           │ java -jar /opt/prefeitura-manutencao/backend/    │
           │           prefeitura-manutencao-1.0.jar          │
           │ variáveis: /etc/prefeitura-manutencao.env        │
           └───┬──────────────────────────────────────────────┘
               │ JDBC
           ┌───▼──────────────────────────────────────────────┐
           │ PostgreSQL :5432, banco prefeitura_manutencao    │
           │ usuário próprio da aplicação                     │
           └──────────────────────────────────────────────────┘
```

| Peça | Onde | Observação |
|---|---|---|
| Banco | PostgreSQL local, porta 5432, banco `prefeitura_manutencao` | Usuário próprio da aplicação. Flyway na **V15** (versão 1.0). |
| Backend | `/opt/prefeitura-manutencao/backend/prefeitura-manutencao-1.0.jar` | |
| Serviço | `prefeitura-manutencao` (systemd), usuário `prefeitura-app`, inicia com o servidor | |
| Configuração | `/etc/prefeitura-manutencao.env` | Banco e JWT |
| Frontend | `/opt/prefeitura-manutencao/dashboard` | Conteúdo do `dist/` |
| Servidor web | Nginx na porta 80 | Arquivos estáticos e proxy de `/api` |

**A CONFERIR:** sistema operacional e versão, versões do Java, do PostgreSQL e do Nginx, e o IP ou nome do servidor.

## Banco de dados

O banco e o usuário foram criados assim (forma de referência):

```sql
CREATE USER <usuario_app> WITH PASSWORD '<senha>';
CREATE DATABASE prefeitura_manutencao OWNER <usuario_app>;
```

O usuário da aplicação é **dono** do banco, porque o Flyway precisa criar e alterar tabelas a cada atualização. Ele não precisa ser superusuário.

**A CONFERIR:** nome do usuário do banco; se o PostgreSQL aceita conexões só de `localhost` (`listen_addresses` e `pg_hba.conf`). O banco **não deve** ficar exposto na rede.

Ver a versão aplicada:

```bash
sudo -u postgres psql -d prefeitura_manutencao \
  -c "SELECT version, description, installed_on FROM flyway_schema_history ORDER BY installed_rank;"
```

## Backend como serviço

### Arquivo de variáveis

`/etc/prefeitura-manutencao.env` (forma esperada, **sem valores reais aqui**):

```bash
DB_URL=jdbc:postgresql://localhost:5432/prefeitura_manutencao
DB_USER=<usuario_app>
DB_PASSWORD=<senha do banco>
JWT_SECRET=<chave com 32 bytes ou mais, ex.: openssl rand -base64 48>
# Só se for preciso recriar o admin (ver 13-receitas.md):
# APP_ADMIN_INICIAL_EMAIL=
# APP_ADMIN_INICIAL_SENHA=
```

Permissões recomendadas:

```bash
sudo chown root:prefeitura-app /etc/prefeitura-manutencao.env
sudo chmod 640 /etc/prefeitura-manutencao.env
```

**A CONFERIR:** nomes das variáveis realmente presentes e permissões atuais do arquivo.

### Unidade do systemd

Modelo de referência de `/etc/systemd/system/prefeitura-manutencao.service`:

```ini
[Unit]
Description=Sistema de Controle de Manutencao - backend
After=network.target postgresql.service
Requires=postgresql.service

[Service]
User=prefeitura-app
Group=prefeitura-app
WorkingDirectory=/opt/prefeitura-manutencao/backend
EnvironmentFile=/etc/prefeitura-manutencao.env
ExecStart=/usr/bin/java -jar /opt/prefeitura-manutencao/backend/prefeitura-manutencao-1.0.jar
SuccessExitStatus=143
Restart=on-failure
RestartSec=10

[Install]
WantedBy=multi-user.target
```

**A CONFERIR:** substituir este modelo pelo arquivo real e explicar qualquer diferença (opções de memória `-Xmx`, caminho do Java).

### Comandos do dia a dia

```bash
sudo systemctl status prefeitura-manutencao      # está rodando?
sudo systemctl restart prefeitura-manutencao     # reiniciar
sudo systemctl stop prefeitura-manutencao        # parar
sudo journalctl -u prefeitura-manutencao -f      # acompanhar o log
sudo journalctl -u prefeitura-manutencao --since "1 hour ago"
curl http://127.0.0.1:8080/actuator/health       # {"status":"UP"}
```

Depois de editar a unidade: `sudo systemctl daemon-reload`.

### Nome do JAR

O Maven gera `manutencao-backend/target/sistema-0.1.0-SNAPSHOT.jar` (`artifactId` `sistema`, `version` `0.1.0-SNAPSHOT` no `pom.xml`). O arquivo instalado se chama `prefeitura-manutencao-1.0.jar`.

**A CONFERIR:** se o JAR foi renomeado na cópia ou se o `pom.xml` usado no build era outro. Recomendação: alinhar o `pom.xml` (`<version>1.0.0</version>` e `<finalName>prefeitura-manutencao-${project.version}</finalName>`), para o nome do arquivo dizer qual versão está rodando. Ver [17](17-como-contribuir.md#versões).

## Frontend e Nginx

O build (`npm run build`) gera `dashboard-web/dist/`, cujo conteúdo é copiado para `/opt/prefeitura-manutencao/dashboard`.

Modelo de referência do site no Nginx:

```nginx
server {
    listen 80;
    server_name _;                       # ou o IP/nome do servidor

    root /opt/prefeitura-manutencao/dashboard;
    index index.html;

    # Fotos de perfil têm até 2 MB; o padrão do Nginx é 1 MB.
    client_max_body_size 3m;

    location /api/ {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host              $host;
        proxy_set_header X-Real-IP         $remote_addr;
        proxy_set_header X-Forwarded-For   $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }

    # Rotas do React (/ordens-servico/12, /agenda...) devolvem o index.html
    location / {
        try_files $uri $uri/ /index.html;
    }

    # O service worker não deve ficar preso em cache
    location = /sw.js {
        add_header Cache-Control "no-cache";
    }
}
```

Três pontos deste modelo precisam ser comparados com a configuração real (**A CONFERIR**):

1. **`client_max_body_size`.** Sem essa linha o Nginx recusa corpos acima de 1 MB, e o envio de fotos de perfil entre 1 MB e 2 MB falha com **413 do Nginx** antes de chegar ao backend.
2. **`try_files ... /index.html`.** Sem ela, recarregar a página em qualquer endereço diferente de `/` dá 404.
3. **Cabeçalhos `X-Forwarded-*`.** O backend usa `X-Forwarded-For` para saber o IP real de cada usuário no limite de tentativas de login (ver [03](03-configuracao.md#endereço-real-do-usuário-atrás-do-nginx)). Sem esse cabeçalho, o limite volta a valer para todos juntos.

Testar e aplicar uma mudança no Nginx:

```bash
sudo nginx -t && sudo systemctl reload nginx
```

## Procedimento de atualização

Foi assim que a versão 1.0 foi publicada, e é o procedimento para as próximas.

### 1. Preparar (no computador de desenvolvimento)

```bash
cd manutencao-backend && mvn clean test package     # gera target/*.jar
cd ../dashboard-web && npm ci && npm test && npm run build   # gera dist/
```

Anote a versão (ver [CHANGELOG.md](CHANGELOG.md)) e quais migrações novas serão aplicadas.

### 2. Backup (no servidor)

```bash
DATA=$(date +%Y%m%d-%H%M)
sudo mkdir -p /var/backups/prefeitura-manutencao
sudo -u postgres pg_dump -Fc prefeitura_manutencao \
  > /var/backups/prefeitura-manutencao/banco-$DATA.dump
sudo tar czf /var/backups/prefeitura-manutencao/arquivos-$DATA.tar.gz \
  /opt/prefeitura-manutencao /etc/prefeitura-manutencao.env
```

### 3. Testar as migrações numa cópia

```bash
sudo -u postgres createdb -O <usuario_app> prefeitura_manutencao_teste
sudo -u postgres pg_restore -d prefeitura_manutencao_teste \
  /var/backups/prefeitura-manutencao/banco-$DATA.dump
# Suba o JAR novo apontando para a cópia, numa porta livre:
DB_URL=jdbc:postgresql://localhost:5432/prefeitura_manutencao_teste \
DB_USER=<usuario_app> DB_PASSWORD=<senha> JWT_SECRET=<qualquer chave de teste com 32+ bytes> \
PORT=8081 java -jar prefeitura-manutencao-NOVA.jar
# Confira no log que o Flyway aplicou as migrações sem erro e que /actuator/health responde UP.
# Depois: Ctrl+C e sudo -u postgres dropdb prefeitura_manutencao_teste
```

### 4. Publicar

```bash
sudo systemctl stop prefeitura-manutencao
# Backend: guarde o JAR anterior para poder voltar
sudo cp prefeitura-manutencao-NOVA.jar /opt/prefeitura-manutencao/backend/
#   (se o nome mudar, atualize o ExecStart da unidade e rode systemctl daemon-reload)
# Frontend: substitua o conteúdo da pasta
sudo rsync -a --delete dist/ /opt/prefeitura-manutencao/dashboard/
sudo systemctl start prefeitura-manutencao
sudo journalctl -u prefeitura-manutencao -f   # aguarde "Started ManutencaoApplication"
```

### 5. Verificar

- `curl http://127.0.0.1:8080/actuator/health` responde UP.
- O `flyway_schema_history` mostra as migrações novas com `success = t`.
- No navegador: login, lista de chamados, abrir uma OS de teste e cancelá-la.
- Peça aos usuários que recarreguem a página (Ctrl+F5) se algo parecer antigo.

### 6. Se algo der errado (voltar)

1. `sudo systemctl stop prefeitura-manutencao`
2. Volte o JAR e o conteúdo do dashboard anteriores (estão no `tar.gz` do passo 2).
3. **Se migrações novas rodaram**, o JAR antigo não sobe com o banco novo (o Hibernate e o Flyway recusam). Restaure o banco:
   ```bash
   sudo -u postgres dropdb prefeitura_manutencao
   sudo -u postgres createdb -O <usuario_app> prefeitura_manutencao
   sudo -u postgres pg_restore -d prefeitura_manutencao /var/backups/prefeitura-manutencao/banco-$DATA.dump
   ```
   Tudo o que foi registrado depois do backup é perdido. Por isso as atualizações devem ser feitas fora do horário de uso.
4. `sudo systemctl start prefeitura-manutencao`

### Próxima atualização: atenção

A próxima publicação leva as migrações **V16** (`usuario_foto_perfil`) e **V17** (evento de patrimônio), a reativação de perfis e as correções listadas no [CHANGELOG.md](CHANGELOG.md). Antes de publicar, confirme que o Nginx envia `X-Forwarded-For`.

## Backup e restauração

**A CONFERIR:** se já existe rotina automática de backup do banco no servidor.

Recomendação mínima: um `pg_dump` diário guardado **fora do servidor**. Exemplo de agendamento (`sudo crontab -u postgres -e`):

```cron
30 2 * * * pg_dump -Fc prefeitura_manutencao > /var/backups/prefeitura-manutencao/diario-$(date +\%a).dump
```

Isso mantém sete arquivos (um por dia da semana). Copie-os para outra máquina ou mídia. As fotos de perfil estão dentro do banco, então o dump cobre tudo o que o sistema guarda.

Restauração: ver o passo 6 acima.

## Monitoramento e logs

- **Log da aplicação:** `journalctl -u prefeitura-manutencao`. Erros de regra de negócio (422) não aparecem como erro; falhas inesperadas aparecem com stack trace.
- **Log do Nginx:** `/var/log/nginx/access.log` e `error.log`.
- **Saúde:** `curl http://127.0.0.1:8080/actuator/health`.
- **Espaço em disco:** os backups e o próprio banco crescem; confira `df -h` de tempos em tempos.

## Checklist de segurança

| Item | Situação | Ação |
|---|---|---|
| HTTPS | **Não há.** Acesso por `http://IP` | Configurar certificado (interno da Prefeitura ou Let's Encrypt, se houver nome público). Sem HTTPS, login, senha e token trafegam abertos na rede, e o PWA não funciona. |
| `JWT_SECRET` forte e exclusivo | A CONFERIR | 32+ bytes aleatórios; nunca o valor do perfil `local` |
| Perfil `local` desligado | Esperado (o JAR roda sem `-Dspring.profiles.active=local`) | Conferir a unidade do systemd |
| Arquivo `.env` protegido | A CONFERIR | `640 root:prefeitura-app` |
| PostgreSQL só local | A CONFERIR | `listen_addresses = 'localhost'` |
| Porta 8080 fechada para a rede | A CONFERIR | O backend deve ser acessível só pelo Nginx. Firewall liberando apenas 80 (e 443) e SSH. |
| Backup fora do servidor | A CONFERIR | Ver acima |
| Webhook do WhatsApp | Desligado (sem `WHATSAPP_APP_SECRET`) | Manter assim até haver HTTPS e decisão de uso |
| Atualizações do sistema operacional | A CONFERIR | `apt update && apt upgrade` periódico, fora do horário de uso |
