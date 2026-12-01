# Arquivos antigos

Material que foi substituído e **não é mais usado** pelo sistema nem pela documentação atual. Fica guardado aqui só para consulta histórica. A documentação válida está em [`docs/`](../docs/README.md).

Nada desta pasta é lido pelo build nem pela aplicação. Ela pode ser apagada quando a equipe decidir que não precisa mais do histórico (o git guarda tudo de qualquer forma).

## `documentacao/`

| Arquivo | O que era | Substituído por |
|---|---|---|
| `DOCUMENTACAO-DO-PROJETO.md` / `.docx` | Guia de estudo do código (estado de 13/11/2026) | `docs/04` a `docs/10` |
| `GUIA-DE-ESTUDO-COMPLEMENTAR.md` / `.docx` | Seções 10 a 13 do guia acima | `docs/17`, `docs/18` |
| `VALIDACAO-SPRINT3.md` | Roteiro de validação da Sprint 3 | `docs/11-testes.md` |
| `API-MVP.md` | Guia de integração da API para o dashboard | `docs/09-api-referencia.md` |
| `README-backend.md` | README antigo de `manutencao-backend/` | `docs/02`, `docs/12` |
| `README-dashboard.md` | README antigo de `dashboard-web/` (porta e arquivos de configuração desatualizados) | `docs/02`, `docs/10` |

## `builds/`

| Arquivo | O que era |
|---|---|
| `dashboard-web-dist/` | Build antigo do frontend que estava versionado dentro de `dashboard-web/dist/`. O build é gerado com `npm run build` na hora de publicar e não deve ir para o repositório. |
| `dashboard-web.zip` | Cópia compactada antiga do frontend |

Os builds aqui **não** correspondem necessariamente à versão instalada no servidor. Não publique a partir deles.
