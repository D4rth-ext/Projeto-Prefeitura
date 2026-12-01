# 15 — Pendências e dívida técnica

O que está errado, incompleto ou sobrando no projeto em **dezembro de 2026**, com a correção sugerida. Ao resolver um item, apague-o daqui e registre no [CHANGELOG.md](CHANGELOG.md).

Gravidade: **Alta** = afeta usuários ou segurança; **Média** = confunde quem mantém ou pode virar defeito; **Baixa** = limpeza.

> Já resolvidos e registrados no [CHANGELOG](CHANGELOG.md): evento `PATRIMONIO` fora do CHECK (V17), limite de login global atrás do Nginx, formato de erro inconsistente, rotas do frontend sem perfil, URLs temporárias no código e arquivos não usados do frontend.

## Defeitos e riscos

### D1 — Sem HTTPS (Alta)

Login, senhas e tokens trafegam sem criptografia na rede da Prefeitura. O PWA (instalação e página offline) não funciona sem HTTPS. Ver [16](16-melhorias-futuras.md#https).

### D2 — Upload de foto pode ser barrado pelo Nginx (Média, A CONFERIR)

O backend aceita fotos de até 2 MB, mas o Nginx recusa corpos acima de 1 MB por padrão. Se a configuração não tiver `client_max_body_size 3m;`, fotos entre 1 e 2 MB falham com 413 e uma página de erro do Nginx (não o `ApiError`).

### D3 — Nginx precisa enviar `X-Forwarded-For` (Média, A CONFERIR)

O limite de tentativas de login agora usa o IP real do usuário, lido do cabeçalho `X-Forwarded-For` (ver [03](03-configuracao.md#endereço-real-do-usuário-atrás-do-nginx)). Se o Nginx não enviar esse cabeçalho, o limite volta a valer para todos os usuários juntos (30 logins por minuto para a Prefeitura inteira). Confira a configuração antes de publicar a próxima versão.

## Funcionalidades incompletas

| ID | Item | Situação |
|---|---|---|
| F1 | Edição do próprio perfil (nome, telefone) | A tela "Meu perfil" salva só no navegador (`AuthContext.atualizarUsuario`). Falta `PUT /usuarios/me` no backend. |
| F2 | Troca de senha por usuários comuns | Só Admin troca a própria senha; os demais dependem do Admin. Decisão de projeto (ver [14](14-decisoes-de-projeto.md)), mas pode ser revista. |
| F3 | OS aberta pelo WhatsApp | Sem contato, questionário e preferência de backup. |
| F4 | Tipos de equipamento | Sem tela de cadastro; só por migração. |

## Sobras no repositório

| Item | Ação |
|---|---|
| `dashboard-web/dist/` versionado no git | É um build antigo dentro do código-fonte. Apagar do repositório e acrescentar `dist/` ao `.gitignore`; o build é gerado na hora de publicar. |
| `dashboard-web.zip` na raiz do repositório | Cópia compactada do frontend. Apagar. |
| `dashboard-web/.gitignore` | Tem entradas do gerador v0 (`.vercel`, `.next`…) e não ignora `dist/`. Trocar por um `.gitignore` de projeto Vite. |
| `pom.xml` | `version 0.1.0-SNAPSHOT`, `artifactId sistema`. Alinhar com a versão publicada (ver [17](17-como-contribuir.md#versões)). |

## Documentação e comentários desatualizados

| Onde | Problema |
|---|---|
| `DOCUMENTACAO-DO-PROJETO`, `GUIA-DE-ESTUDO-COMPLEMENTAR`, `VALIDACAO-SPRINT3.md` (raiz do repositório) e `manutencao-backend/API-MVP.md` | Substituídos por esta pasta `docs/`. Apagar quando a equipe confirmar. |
| `dashboard-web/README.md` | Porta 5173 (é 3000), `application.properties` (é `.yml`), notas do início do projeto. Substituir por um parágrafo apontando para `docs/`. |
| `manutencao-backend/README.md` | Mínimo. Substituir por um parágrafo apontando para `docs/`. |
| `V1__init.sql` (comentário) | Diz que `atualizado_em` é preenchido por JPA Auditing; as entidades usam `@PrePersist`/`@PreUpdate`. Não editar a migração (checksum); só saber. |
| Comentários "Aluno A", "dashboard do Bruno", "parecido com o do Node" | Contexto do projeto acadêmico. Podem ser reescritos aos poucos. |

## Duplicações que podem divergir

| O quê | Cópias | Risco |
|---|---|---|
| Catálogo de setores | Migração V9 e `utils/catalogoSetores.js` | Ramais e nomes diferentes entre banco e tela |
| Política de senha | `PoliticaSenha.FORMATO` e `pattern` nos formulários | Regras diferentes no navegador e no servidor |
| Enums e rótulos | Enums Java, CHECKs do banco, `osLabels.js`, mapa de eventos em `OsDetalhe.jsx` | Valor novo sem rótulo ou sem CHECK (foi o que causou o defeito do evento `PATRIMONIO`) |
| Categorias com backup | `CategoriaOs.permiteBackup()` e `CATEGORIAS_COM_BACKUP` | Tela oferece backup que o backend recusa |
| Permissões | `SecurityConfig`, services, `App.jsx`, `Sidebar.jsx` | Ver [05](05-seguranca-permissoes.md) |

## Processo e qualidade

| Item | Situação |
|---|---|
| Controle de versão | O código está no GitHub em `D4rth-ext/Projeto-Prefeitura`. A pasta local `Projeto-Prefeitura-Final` é uma cópia **sem** `.git`; mudanças feitas só nela não chegam ao repositório. Trabalhe num clone do repositório. |
| Testes | Só 2 classes no backend e 1 arquivo no frontend. Ver [11](11-testes.md#o-que-falta-por-prioridade). |
| Integração contínua | Não há. Ver [16](16-melhorias-futuras.md). |
| Tamanho de `OsDetalhe.jsx` | ~680 linhas; difícil de manter. Dividir em componentes por aba. |
| `UsuarioService` | ~17 KB com muitas responsabilidades (senhas, cadastro, ativação). Pode ser dividido. |
