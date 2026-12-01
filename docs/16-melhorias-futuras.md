# 16 — Melhorias futuras

Ideias para evoluir o sistema, em ordem sugerida (valor para a Prefeitura × esforço). Cada item indica por onde começar no código. Antes de qualquer item, resolva os defeitos de [15](15-pendencias-divida-tecnica.md).

## Prioridade alta

### HTTPS

**Por quê:** protege senhas e tokens na rede; habilita o PWA; é pré-requisito do WhatsApp.
**Como:**
- Rede interna sem nome público: certificado emitido por uma autoridade interna da Prefeitura, instalado no Nginx e confiado nos computadores.
- Com nome público: Let's Encrypt (`certbot --nginx`).
- No Nginx: `listen 443 ssl`, redirecionar a porta 80 para 443.
- Nenhuma mudança no backend: o Tomcat já lê `X-Forwarded-Proto` enviado pelo Nginx.

### Integração contínua

**Por quê:** o backend não tem como ser testado automaticamente a cada mudança, e erros só aparecem quando alguém roda `mvn test` à mão.
**Como:** no repositório do GitHub, um pipeline simples (GitHub Actions ou similar) rodando `mvn test`, `npm test` e `npm run build` a cada envio.

### Testes de integração

**Por quê:** pegam erros de SQL manual e de CHECK, que os testes com Mockito não pegam (o defeito do evento `PATRIMONIO`, corrigido na V17, é um exemplo).
**Como:** acrescentar `org.testcontainers:postgresql` ao `pom.xml` e um teste `@SpringBootTest` que sobe o PostgreSQL, aplica as migrações e percorre o fluxo de uma OS. Ver [11](11-testes.md).

### Rotina de backup automática

**Por quê:** hoje o backup depende de alguém lembrar. Ver [12](12-implantacao-operacao.md#backup-e-restauração).

## Prioridade média

### Edição do próprio perfil no backend

**Ponto de partida:** criar `PUT /api/v1/usuarios/me` em `UsuarioController` (liberar no `SecurityConfig` para todos os perfis, **antes** da regra `/usuarios/**`), um método em `UsuarioService` e um record de entrada com nome e telefone. No frontend, trocar `AuthContext.atualizarUsuario` para chamar a rota.

### Troca de senha pelo próprio usuário

**Ponto de partida:** `UsuarioService.trocarMinhaSenha` recusa quem não é Admin nem está com senha temporária. Remover essa restrição e liberar `PATCH /usuarios/me/senha` para todos os perfis no `SecurityConfig`; mostrar o formulário em `Perfil.jsx` para todos. Rever a decisão 15 de [14](14-decisoes-de-projeto.md).

### Notificações por e-mail

Avisar o solicitante quando a OS muda de status e o técnico quando é designado.
**Ponto de partida:** `spring-boot-starter-mail`; um serviço `Notificador` chamado depois de `registrarEvento` em `FluxoOsService` e `TriagemOsService`, de preferência assíncrono (`@Async`) para não atrasar a resposta. Exige um servidor SMTP da Prefeitura. Com e-mail disponível, dá para fazer também a recuperação de senha por e-mail (o histórico do git guarda as telas e o `recuperacaoSenha.js` com o contrato que tinha sido pensado).

### Alerta de OS atrasadas e de descartes vencidos

Os dados já existem (`atrasada`, `descarteAtrasado`).
**Ponto de partida:** um painel na tela inicial para Admin e Atendente usando `/os/busca?atrasadas=true` e `/os/backups/descarte-pendente`; ou uma tarefa `@Scheduled` diária que envie um resumo por e-mail.

### Dividir telas grandes

`OsDetalhe.jsx` em componentes por aba (dados, triagem, registros, histórico, bancada); `Usuarios.jsx` em lista, formulário e aprovações.

### Unificar o catálogo de setores

Remover `utils/catalogoSetores.js` e servir os ramais pela API (o campo `telefone` do setor já tem os ramais).

## Prioridade baixa / quando houver demanda

### QR Code nos equipamentos

Etiqueta com QR que abre `/ordens-servico/nova?patrimonio=XXX` ou a ficha do equipamento.
**Ponto de partida:** uma biblioteca de QR no frontend (por exemplo `qrcode`), uma tela de impressão de etiquetas em `Equipamentos.jsx` e leitura do parâmetro em `NovaOS.jsx`.

### Controle de estoque de peças

Hoje "Aguardando peça" é só um status. Um módulo novo `estoque/` com peças, entradas, saídas e vínculo com o registro da OS (`registroPecaId` já aponta o registro que descreve a peça).

### Cadastro de tipos de equipamento pela tela

Rotas `POST/PUT/DELETE /tipos-equipamento` e uma seção em `Equipamentos.jsx`.

### Ativar o WhatsApp

Pré-requisitos: HTTPS com endereço público; conta Meta Business e número aprovado; decisão da Prefeitura sobre custos e privacidade.
1. Configurar `WHATSAPP_VERIFY_TOKEN`, `WHATSAPP_APP_SECRET`, `WHATSAPP_ACCESS_TOKEN` e `WHATSAPP_PHONE_NUMBER_ID` no `.env`.
2. No painel da Meta, cadastrar o webhook `https://<endereco>/api/v1/whatsapp/webhook` com o mesmo verify token.
3. Garantir que os solicitantes tenham o telefone cadastrado com DDD, sem duplicidade.
4. Completar a abertura (contato, preferência de backup) em `WhatsAppBotService`, que hoje abre a OS sem esses dados.

### Docker

`Dockerfile` para o backend (imagem Java 21) e para o frontend (Nginx com o `dist/`), e um `docker-compose.yml` com PostgreSQL. Facilita o ambiente de desenvolvimento e uma futura troca de servidor. Não é necessário para a instalação atual.

### Paginação na lista simples de OS

`GET /os` devolve todas as OS visíveis, sem paginação. Com o volume atual não é problema, mas a Agenda poderia usar `/os/busca` com filtro de técnico.
