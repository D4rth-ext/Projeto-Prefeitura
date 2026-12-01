# 10 — Frontend (dashboard-web)

Aplicação React de página única (SPA), feita com Vite. Atende os quatro perfis na mesma interface e funciona no computador e no celular.

## Estrutura

```
dashboard-web/
├── index.html              página base (o React monta em #root)
├── vite.config.js          porta 3000, proxy /api → :8080
├── package.json            scripts: dev, build, preview, test
├── public/                 copiado sem alteração para o build
│   ├── sw.js               service worker (PWA)
│   ├── manifest.webmanifest
│   ├── offline.html        página exibida sem conexão
│   ├── icons/              ícones 192 e 512 do PWA
│   └── logo.png            brasão usado no login
├── src/
│   ├── main.jsx            ponto de entrada: BrowserRouter, CSS, registro do service worker
│   ├── App.jsx             todas as rotas e o layout com Sidebar
│   ├── api/                uma função por chamada à API, agrupadas por recurso
│   ├── context/AuthContext.jsx   sessão, login, logout, perfis
│   ├── routes/RotaProtegida.jsx  exige login, troca de senha e perfil
│   ├── components/         peças reutilizáveis
│   ├── pages/              uma tela por arquivo
│   ├── styles/theme.css    todo o CSS, com tema claro e escuro
│   └── utils/              rótulos de enums e catálogo de setores
└── tests/pwa.test.mjs      teste do service worker (node --test)
```


## Rotas

| Rota | Tela | Perfis | Menu lateral |
|---|---|---|---|
| `/login` | `Login` | público | — |
| `/cadastro` | `Cadastro` (autocadastro de solicitante) | público | — |
| `/esqueci-senha` | `EsqueciSenha` (orienta a pedir senha temporária ao admin) | público | — |
| `/acesso-equipe`, `/redefinir-senha` | redirecionam para `/login` e `/esqueci-senha` | — | — |
| `/trocar-senha` | `TrocarSenha` (obrigatória com senha temporária) | logado | — |
| `/` | `OrdensServico` (lista e busca de chamados) | todos | Chamados |
| `/ordens-servico/nova` | `NovaOS` | A, At, S | botão na lista |
| `/ordens-servico/:id` | `OsDetalhe` | todos (a API decide o acesso) | — |
| `/historico` | `Historico` (eventos das OS) | A, At, T | Histórico |
| `/agenda` | `Agenda` | A, At, T | Agenda técnica |
| `/equipamentos` | `Equipamentos` | A, At, T | Equipamentos |
| `/setores` | `Setores` | A, At | Setores |
| `/tecnicos` | `Usuarios` | A | Usuários |
| `/cadastros-pendentes` | `Usuarios somentePendentes` | A | Aprovação de cadastros |
| `/backups` | `Backups` (descartes pendentes) | A, At | Descarte de backups |
| `/relatorios` | `Relatorios` | A, At | Relatórios |
| `/perfil` | `Perfil` (foto, dados, senha do admin) | todos | Meu perfil |
| `/tutoriais` | `Tutoriais` (vídeos por perfil) | todos | — |

Como o roteamento é feito no navegador (`BrowserRouter`), o servidor precisa devolver `index.html` para qualquer caminho que não seja arquivo. Ver o Nginx em [12](12-implantacao-operacao.md).

## Sessão e autenticação

`src/context/AuthContext.jsx` expõe `useAuth()` com `{ usuario, login, cadastrar, logout, atualizarUsuario }`.

- `usuario` = `{ nome, perfil, email, trocaSenhaObrigatoria }`, guardado em `sessionStorage` junto com o `token`.
- **Logout por inatividade** após 15 minutos.
- `atualizarUsuario` muda os dados **só no navegador**, porque não existe rota no backend para o usuário editar o próprio cadastro.
- `PERFIS` repete os valores do enum `Perfil` do backend.

`src/routes/RotaProtegida.jsx`: sem usuário → `/login`; com troca de senha obrigatória → `/trocar-senha`; perfil fora de `perfisPermitidos` → `/`.

## Camada de API

`src/api/client.js` cria a instância do **axios**:

- `baseURL` = `import.meta.env.VITE_API_URL` ou `/api/v1`.
- Interceptor de requisição: acrescenta `Authorization: Bearer <token>`.
- Interceptor de resposta: em **401** (fora do login), limpa a sessão e vai para `/login`.

Arquivos por recurso:

| Arquivo | Conteúdo |
|---|---|
| `ordensServico.js` | Todas as chamadas de OS: busca, abertura, triagem, status, prazo, registros, eventos, recebimento, backup, edição, patrimônio, equipe e solicitantes |
| `usuarios.js` | Usuários, cadastros pendentes, senhas, ativação, setor |
| `setores.js` | Setores (inclui `buscarSetoresPublicos` para o cadastro) |
| `equipamentos.js` | Equipamentos e tipos |
| `agenda.js` | Agendamentos |
| `relatorios.js` | Relatório de OS |
| `erro.js` | `mensagemDeErro(err, padrao)`: extrai a mensagem do `ApiError` (junta as mensagens de `campos`, trata 429) |

Padrão para chamadas novas: uma função exportada por rota, que devolve `r.data`, e erros tratados na tela com `mensagemDeErro`.

## Componentes reutilizáveis

| Componente | Uso |
|---|---|
| `Sidebar` | Menu lateral com itens por perfil, perfil do usuário, alternância de tema e sair |
| `StatusBadge` | Etiqueta colorida do status da OS |
| `CamposChamado` | Campos do formulário de chamado, compartilhados por Nova OS e pela edição antes da triagem |
| `CampoComLista` | Campo de texto com sugestões (por exemplo, nome de setor a partir do catálogo) |
| `OperacoesOs` | Operações de bancada no detalhe da OS: recebimento, backup, descarte, prazo |
| `AvatarUsuario` | Foto de perfil ou iniciais |

## Telas maiores

- **`OsDetalhe.jsx`** (~680 linhas) concentra quase tudo de uma OS: dados, triagem, mudanças de status, registros, históricos, edição, patrimônio, exclusão, com abas e decisões por perfil (`ehEquipe`, `ehGestao`). Ao mudar regras de OS no backend, confira os botões e condições desta tela. É candidata a ser dividida em componentes (ver [16](16-melhorias-futuras.md)).
- **`Usuarios.jsx`** (~390 linhas): lista, criação, edição, ativação, senhas, troca de setor e aprovação de cadastros.
- **`OrdensServico.jsx`**: lista principal com os filtros da `/os/busca`.

## Rótulos e enums

`src/utils/osLabels.js` traduz os enums do backend para português (categorias, modalidades, prioridades, status, motivos de bancada, tipos de registro) e guarda `CATEGORIAS_COM_BACKUP`, que precisa bater com `CategoriaOs.permiteBackup()`.

**Acrescentou um valor a um enum no backend? Acrescente o rótulo aqui.** Sem isso, a tela mostra o código cru (`AGUARDANDO_PECA`). Os rótulos de tipos de evento estão escritos direto em `OsDetalhe.jsx`.

`src/utils/catalogoSetores.js` é uma cópia da lista telefônica usada na V9, usada para sugerir nomes de setor e mostrar ramais.

## Estilo e tema

- Todo o CSS está em `src/styles/theme.css`, com variáveis CSS (cores da Prefeitura, verde `#1F6B3F`) e um tema escuro ativado por `data-theme="dark"` no `<html>`.
- A escolha de tema fica em `localStorage` (`modo-escuro`).
- Ícones: Tabler Icons como fonte (`<i className="ti ti-...">`).
- Algumas telas ainda usam `style={{...}}` inline. Prefira classes no `theme.css` para código novo.

## PWA

- `public/manifest.webmanifest` define nome, cores e ícones para instalar como aplicativo.
- `public/sw.js` é **deliberadamente mínimo**: guarda em cache só `offline.html`, o manifesto e os ícones. **Nunca** guarda respostas da API, nem requisições com `Authorization`. Em navegação sem rede, mostra `offline.html`. Não há uso offline das OS nem fila de alterações.
- O service worker é registrado em `main.jsx` **só no build de produção** (`import.meta.env.PROD`).
- Ao mudar arquivos em `PUBLICOS` no `sw.js`, troque o nome do cache (`manutencao-publico-v1` → `v2`) para os navegadores descartarem o antigo.

> **Service worker exige HTTPS** (ou `localhost`). Em `http://IP_DO_SERVIDOR`, o navegador não registra o service worker: a instalação como aplicativo e a página offline **não funcionam em produção** até haver HTTPS. O resto do sistema funciona normalmente.

## Build

```bash
npm install
npm run build      # gera dist/
npm run preview    # serve o dist/ localmente para conferir
```

O conteúdo de `dist/` é o que vai para `/opt/prefeitura-manutencao/dashboard` no servidor. A pasta `dist/` atual dentro do projeto é um build antigo e não deve ser tomada como versão publicada.

## Teste

`npm test` roda `tests/pwa.test.mjs` com o executor de testes nativo do Node. Ele carrega o `sw.js` num ambiente simulado e confere que: a API e escritas não são interceptadas; requisições autenticadas não são interceptadas; navegação online usa a rede; offline mostra a página de recuperação; os ícones do manifesto existem com as dimensões declaradas.
