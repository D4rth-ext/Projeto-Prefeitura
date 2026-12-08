# 14 — Decisões de projeto

O **porquê** das regras. Antes de desfazer uma delas, entenda o motivo e confirme com o setor de TI da Prefeitura.

| # | Decisão | Motivo | Onde aparece no código |
|---|---|---|---|
| 1 | **Chamado e OS são a mesma coisa.** | Um único registro do pedido até a entrega evita dois cadastros e duas numerações. O `id` da OS é o número do chamado. | `ordem_servico` |
| 2 | **A OS nasce sem modalidade nem equipamento.** | O solicitante muitas vezes não sabe qual é o problema nem se o computador precisa ir ao TI. A triagem decide. | `ModalidadeOs.A_DEFINIR` |
| 3 | **Questionário rápido na abertura** (liga? tem rede? consegue AnyDesk?). | Muitos problemas se resolvem por acesso remoto. O objetivo é evitar que máquinas venham ao TI por problemas simples. | `RespostaRapida`, `anydeskId` |
| 4 | **Guarda-se só o ID do AnyDesk, nunca senha ou código.** | Dado de acesso remoto é sensível. A V5 chegou a remover a coluna; a V15 a devolveu só para o ID. | V5, V15, `AberturaOsRequest` |
| 5 | **Atendente ou Admin faz a triagem e designa os técnicos.** | O técnico não escolhe a própria fila; a recepção distribui. | `TriagemOsService` |
| 6 | **Vários técnicos por OS, todos com o mesmo papel.** | Se um técnico sai ou muda de tarefa, outro entra sem perder o histórico. Não há "responsável principal" para não criar hierarquia que a equipe não usa. | `os_tecnico` |
| 7 | **Respostas da equipe são notas internas e mudanças de status; o solicitante só acompanha.** | O sistema não é um chat. O solicitante vê o andamento e as **orientações**; diagnósticos e observações internas ficam com a equipe. Depois foi acrescentada a observação do solicitante, para ele complementar a informação. | `TipoRegistroOs`, `RegistroOsRepository.listar` |
| 8 | **Sempre perguntar sobre backup quando o computador vai ao TI.** | Muitos computadores vão para manutenção, e perder dados do usuário é o pior resultado possível. | Protocolo de backup |
| 9 | **Sem backup, é obrigatório registrar a ciência do risco.** | Protege a equipe e deixa claro que o usuário escolheu não fazer backup. | `termo_ciencia_risco`, `cienciaRiscoConfirmada` |
| 10 | **O backup fica num HD ou pendrive do TI até ser devolvido, e é descartado em até 30 dias após a entrega.** | Dados de terceiros não devem ficar guardados indefinidamente. O sistema controla prazo e confirmação; a eliminação física é feita por uma pessoa. | `os_backup`, `BackupOsService` |
| 11 | **A preferência de backup é perguntada já na abertura.** | Quem melhor sabe quais pastas importam é o próprio usuário, no momento em que descreve o problema. | V12 |
| 12 | **Estoque de peças fora do MVP; "Aguardando peça" é só um status.** | Controle de estoque é um sistema à parte. O status exige apontar o registro que descreve a peça. | `AGUARDANDO_PECA`, `registroPecaId` |
| 13 | **Solicitante tem login próprio, com autocadastro aprovado pelo Admin.** | Os servidores acompanham as próprias OS sem depender do telefone; a aprovação evita contas de quem não é da Prefeitura. A tela de cadastro do solicitante é separada da criação de contas da equipe. | `/auth/registro`, `SituacaoCadastro` |
| 14 | **Sem recuperação de senha por e-mail; o Admin gera uma senha temporária de 24 h.** | O sistema não tem envio de e-mail configurado, e a base de usuários é pequena e interna. As telas de recuperação por e-mail chegaram a ser desenhadas, mas o backend nunca as implementou. | `UsuarioService.redefinirSenha` |
| 15 | **Usuários comuns não trocam a própria senha livremente.** | Consequência da decisão 14: a troca passa pelo Admin, que registra quem alterou. | `trocarMinhaSenha` |
| 16 | **Nada é apagado: inativação e exclusão lógica.** | Preservar o histórico de OS, equipamentos e pessoas. | Campos `ativo`, `excluida_em` |
| 17 | **Histórico imutável no banco.** | Auditoria confiável: nem a aplicação nem alguém com acesso ao banco pela aplicação consegue reescrever o que aconteceu. | Triggers da V4, V5 e V11 |
| 18 | **Controle de concorrência pela `versao`.** | Várias pessoas mexem na mesma OS (atendente, técnicos). Sem isso, a última gravação apagaria a anterior sem aviso. | `@Version`, `conferirVersao` |
| 19 | **O setor da OS é o do solicitante no momento da abertura.** | Se a pessoa muda de setor depois, as OS antigas continuam contando para o setor certo nos relatórios. | `ordem_servico.setor_id` (não atualizável) |
| 20 | **Equipamento só é obrigatório em bancada, e precisa estar cadastrado.** | Atendimentos remotos e presenciais nem sempre envolvem um bem patrimoniado. Em bancada, o bem entra fisicamente no TI e precisa estar identificado. | `RecebimentoOsService` |
| 21 | **Chatbot de WhatsApp fora do MVP.** | Depende de conta Meta Business, número próprio, HTTPS público e custos. O código ficou pronto, mas desligado. | pacote `whatsapp` |
| 22 | **PWA sem dados offline.** | Guardar OS e tokens no aparelho cria risco de vazamento e de conflito de dados. O PWA só torna o sistema instalável e mostra uma página amigável sem conexão. | `public/sw.js` |
| 23 | **Escala pequena e rede interna.** | Poucos acessos simultâneos, cadastros aprovados pelo Admin: quase um sistema local que pode ser ampliado para a rede. Por isso não há cache, filas nem mais de uma instância. | Arquitetura em geral |
| 24 | **Uma OS finalizada, mas ainda não entregue, pode ser cancelada.** | Comportamento revisado e mantido pela equipe em dezembro de 2026. Depois da entrega (ou de um cancelamento), a OS não muda mais. | `FluxoOsService.alterarStatus` |
| 25 | **Stack Java + Spring Boot + PostgreSQL + React.** | Escolhida pela equipe no início do projeto por serem tecnologias de mercado, bem documentadas, o que facilita a passagem para outras equipes. | — |
