# 11 — Testes

## Como rodar

```bash
# Backend: testes unitários (não precisam de banco)
cd manutencao-backend
mvn test

# Frontend: teste do service worker e build
cd dashboard-web
npm test
npm run build
```

Rode os três antes de qualquer publicação.

## O que já está coberto

### Backend (`src/test/java/com/manutencao/sistema/os/service/`)

| Classe | Testes |
|---|---|
| `AcessoOsServiceTest` | Só a gestão consulta solicitantes; Atendente pode consultar; técnico sem vínculo não vê a OS (404); versão antiga impede sobrescrita (409) |
| `FluxoOsServiceTest` | Ação sem diagnóstico não permite finalizar; resumo em branco não finaliza; técnico finaliza OS remota com diagnóstico e resumo; bancada com backup pendente bloqueia a finalização; bancada com backup devolvido permite |

Padrão usado: **JUnit 5 + Mockito**, sem subir o Spring. Os repositórios e o `AcessoOsService` são substituídos por `mock(...)`, e o service é instanciado com `new`. Os testes são rápidos e não dependem de banco.

```java
final AcessoOsService acesso = mock(AcessoOsService.class);
final OrdemServicoRepository ordens = mock(OrdemServicoRepository.class);
// ...
final FluxoOsService service = new FluxoOsService(acesso, ordens, auditoria, registros, backups);

@Test void acaoSemDiagnosticoNaoPermiteFinalizar() {
    when(registros.existeDiagnostico(10L)).thenReturn(false);
    assertThrows(RegraNegocioException.class,
        () -> service.alterarStatus(10L, finalizar("Formatado"), "tecnico@teste.com"));
}
```

### Frontend

`tests/pwa.test.mjs`: comportamento do service worker online e offline, exclusão da API e de requisições autenticadas do cache, e ícones do manifesto.

## O que falta (por prioridade)

A cobertura é baixa. Quem for mexer numa área deve, de preferência, escrever o teste dela antes.

1. **Todas as transições de `FluxoOsService`**: iniciar (com e sem prazo, bancada sem recebimento), aguardar peça, escalonar, reabrir, entregar, cancelar por cada perfil.
2. **`TriagemOsService`**: técnicos adicionados e removidos, motivo obrigatório, bancada exige motivo, modalidade travada depois de RECEBIDO.
3. **`RecebimentoOsService` e `BackupOsService`**: preferência da abertura prevalece, ciência de risco, sequência de situações, descarte.
4. **`UsuarioService`**: aprovação, reativação (inclui a mudança recente), senha temporária, inativação de técnico encerrando vínculos.
5. **Testes de integração com PostgreSQL** (Testcontainers ou um banco de teste): é o único jeito de pegar erros de SQL manual e de CHECK do banco, como o do evento `PATRIMONIO`, corrigido na V17. Um teste que suba o contexto e aplique as migrações já valida todas elas.
6. **Testes de controller** (`@WebMvcTest`) para conferir as regras de URL do `SecurityConfig`.
7. **Frontend:** a lógica de `osLabels.js` (`separarDescricaoChamado` e `descricaoChamadoParaSalvar`) pode ser testada com `node --test`, como o PWA.

## Roteiro de teste manual (antes de cada publicação)

Use um banco de teste, nunca o de produção. O roteiro cria e altera OS.

**Contas e acesso**

1. Cadastre um solicitante pela tela de cadastro, num setor ativo. A tela deve informar que o cadastro aguarda aprovação, e o login deve falhar.
2. Como Admin, aprove o cadastro. O solicitante agora entra.
3. Como Admin, gere uma senha temporária para alguém. Ao entrar com ela, o sistema deve exigir a troca.
4. Inative e reative um usuário (a reativação é recente).

**Fluxo remoto**

5. Como solicitante, abra uma OS sem backup. Como atendente, encontre-a na lista e faça a triagem: REMOTO, prioridade, um técnico.
6. Como o técnico, inicie a análise com prazo, registre um DIAGNOSTICO e uma ACAO, e finalize com resumo. Sem diagnóstico, a finalização deve ser recusada.
7. Como solicitante, confira que vê o andamento e as orientações, mas não as notas internas.

**Fluxo de bancada**

8. Abra uma OS com backup. Triagem BANCADA (motivo e justificativa). Receba o equipamento (cadastrado, do mesmo setor) informando a mídia do TI.
9. Inicie a análise; avance o backup para CONCLUIDO e RESTAURADO_DEVOLVIDO; finalize; registre a entrega com o nome de quem retirou.
10. Em **Descarte de backups**, confirme o descarte. A OS sai da lista.
11. Repita sem backup: o recebimento deve exigir a confirmação de ciência de risco.

**Outras regras**

12. Adicione dois técnicos, remova um com motivo e confira o histórico de técnicos.
13. Com um técnico não vinculado e com outro solicitante, tente abrir a OS pelo endereço: deve aparecer "não encontrada".
14. Abra a mesma OS em duas abas e salve uma alteração em cada: a segunda deve ser recusada por versão desatualizada.
15. Crie, edite e conclua um agendamento. Como técnico, confira que só aparece a própria agenda.
16. Combine filtros na lista de chamados e confira a paginação.
17. Corrija o patrimônio de uma OS e confira o evento "Patrimônio corrigido" no histórico (corrigido na V17).
18. Envie uma foto de perfil de 1,5 MB **pelo endereço de produção** (verifica o limite do Nginx).
19. Em produção, erre a senha várias vezes num computador e confira que outro computador continua conseguindo entrar (verifica o IP real atrás do Nginx).

**PWA** (só com build de produção e em `localhost` ou HTTPS)

20. `npm run build && npm run preview -- --host localhost`. Em Ferramentas do desenvolvedor → Application, confira manifesto e service worker.
21. Simule offline e recarregue: deve aparecer a página "Sem conexão". Em Cache Storage, só a página offline, o manifesto e os ícones.
22. Confira as telas em larguras de 360, 390 e 768 pixels, incluindo Agenda, triagem e recebimento.
