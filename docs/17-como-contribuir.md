# 17 — Como contribuir

Regras de trabalho para quem for alterar o sistema, seja uma pessoa ou uma equipe nova.

## Controle de versão

O código está no GitHub: **`D4rth-ext/Projeto-Prefeitura`** (ramo `main`). Trabalhe sempre num clone desse repositório:

```bash
git clone https://github.com/D4rth-ext/Projeto-Prefeitura.git
```

A pasta `Projeto-Prefeitura-Final` usada na entrega é uma **cópia sem `.git`**. Alterações feitas só nela não ficam registradas nem chegam ao GitHub.

Hoje o repositório é **público**. O acordo com a Prefeitura pede sigilo sobre informações internas (ver [01](01-visao-geral.md#contexto-institucional)), e as migrações trazem nomes de setores, ramais e endereços. Não há senhas nem chaves no repositório, mas vale avaliar com a Prefeitura e o IFSul se ele deve passar a ser **privado**, ou ser transferido para uma conta da Prefeitura ou do IFSul quando a equipe original sair.

**Nunca envie ao repositório:** o arquivo `.env` de produção, senhas, `JWT_SECRET`, dumps do banco.

## Fluxo de trabalho

1. Crie um ramo por mudança: `git checkout -b corrige-evento-patrimonio`.
2. Faça a mudança com testes.
3. Rode `mvn test`, `npm test` e `npm run build`.
4. Atualize a documentação afetada e o `CHANGELOG.md`.
5. Abra um pedido de revisão (pull request) ou peça para outra pessoa conferir.
6. Junte ao ramo principal (`main`). O `main` deve sempre estar pronto para publicar.

### Mensagens de commit

Em português, no imperativo, dizendo o que muda:

```
Corrige gravação do evento PATRIMONIO (V17)
Permite ao usuário editar o próprio telefone
Remove arquivos não usados do frontend
```

## Versões

Use **versionamento semântico** (`MAIOR.MENOR.CORREÇÃO`):

- **CORREÇÃO** (1.0.1): conserto sem mudar comportamento esperado.
- **MENOR** (1.1.0): funcionalidade nova compatível (inclui migrações que só acrescentam).
- **MAIOR** (2.0.0): mudança que quebra algo para quem usa (fluxo diferente, rota removida).

Mantenha a versão em **um lugar só**, o `pom.xml`, e faça o nome do JAR segui-la:

```xml
<version>1.1.0</version>
...
<build>
  <finalName>prefeitura-manutencao-${project.version}</finalName>
  ...
</build>
```

Marque cada publicação com uma tag (`git tag v1.1.0`) e registre-a no [CHANGELOG.md](CHANGELOG.md), com as migrações incluídas.

## Convenções de código

### Backend

- Nomes em português, como no resto do código.
- Uma funcionalidade nova ganha a própria pasta com `controller/domain/dto/repository/service`.
- DTOs como `record`, com Bean Validation e mensagens em português.
- Regras e permissões **no service**, nunca só no controller ou no frontend.
- Use as exceções do projeto: `RegraNegocioException` (422), `ConflitoException` (409), `RecursoNaoEncontradoException` (404). Mensagens que o usuário final consiga entender.
- Alterações de OS sempre conferem `versao` e gravam um evento em `os_evento`.
- SQL manual: parâmetros com `?` ou `:nome`, **nunca** concatenando valores vindos do usuário.
- Toda mudança de esquema é uma migração nova (ver [06](06-banco-de-dados.md#como-criar-uma-migração)).

### Frontend

- Chamadas à API só em `src/api/`.
- Erros exibidos com `mensagemDeErro`.
- Textos de interface em português.
- Rótulos de enums em `utils/osLabels.js`.
- Estilos em `styles/theme.css`, reaproveitando as classes existentes.

## Checklist de toda mudança

Antes de considerar uma mudança pronta:

- [ ] **Banco:** mudou o esquema? Há uma migração **nova** (nenhuma antiga editada)? Testada numa cópia do banco?
- [ ] **Enums:** mudou um enum? O CHECK do banco, `osLabels.js` e os mapas de rótulo do frontend acompanham?
- [ ] **Permissões:** mudou quem pode fazer algo? `SecurityConfig`, service, `App.jsx` e `Sidebar.jsx` estão coerentes?
- [ ] **Visão do solicitante:** o dado novo deve ser escondido dele (`OrdemServicoResponse.de`, `RegistroOsRepository.listar`)?
- [ ] **Concorrência:** a alteração de OS confere `versao`?
- [ ] **Auditoria:** a alteração de OS grava evento? O tipo de evento está no CHECK?
- [ ] **Testes:** há teste novo para a regra? `mvn test` e `npm test` passam? `npm run build` compila?
- [ ] **Teste manual:** o trecho afetado do roteiro de [11](11-testes.md#roteiro-de-teste-manual-antes-de-cada-publicação) foi percorrido?
- [ ] **Documentação:** os arquivos de `docs/` afetados e o `CHANGELOG.md` foram atualizados?
- [ ] **Segredos:** nenhum segredo entrou no código ou no commit?

## Manter esta documentação

- A documentação mora em `docs/`, junto do código, e é atualizada **no mesmo commit** da mudança.
- Quando o código e a documentação discordarem, o código vale; corrija a documentação.
- Itens resolvidos saem de [15](15-pendencias-divida-tecnica.md) e entram no [CHANGELOG.md](CHANGELOG.md).
- Pontos que dependem de verificação no servidor são marcados com **A CONFERIR**.
