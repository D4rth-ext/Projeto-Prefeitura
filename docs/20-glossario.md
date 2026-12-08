# 20 — Glossário

| Termo | Significado |
|---|---|
| **OS / Ordem de Serviço / Chamado** | Pedido de suporte de TI. No sistema são a mesma coisa; o número da OS é o seu `id`. |
| **Solicitante** | Servidor municipal que pede suporte. Perfil `SOLICITANTE`, sempre ligado a um setor. |
| **Atendente** | Recepção do TI: abre OS em nome de solicitantes, faz triagem, recebe e entrega equipamentos. |
| **Técnico** | Quem executa o atendimento. Só vê as OS a que está vinculado. |
| **Admin** | Administrador do sistema: tudo o que o Atendente faz, mais usuários, senhas e exclusões. |
| **Gestão** | No código, Admin + Atendente (`exigirGestao`). |
| **Equipe** | No código, todos os perfis menos Solicitante (`exigirEquipe`). |
| **Técnico vinculado** | Técnico com vínculo ativo na OS (`os_tecnico` sem `saida_em`). |
| **Triagem** | Definição de modalidade, prioridade e técnicos de uma OS, feita por Admin ou Atendente. |
| **Modalidade** | Forma de atendimento: Remoto (acesso remoto, AnyDesk), Presencial (técnico vai ao setor) ou Bancada (equipamento vai ao TI). Nasce "A definir". |
| **Bancada** | Atendimento com o equipamento fisicamente no setor de TI. Exige recebimento, protocolo de backup e entrega. |
| **Escalonamento** | Mudança de uma OS remota ou presencial em análise para bancada. Volta o status para RECEBIDO à espera do equipamento. |
| **Recebimento** | Registro da entrada do equipamento no TI: qual equipamento, acessórios e protocolo de backup. |
| **Protocolo de backup** | Resposta registrada no recebimento: com backup (escopo e mídia do TI) ou sem backup (ciência do risco). |
| **Ciência de risco** | Declaração de que o solicitante não quis backup e aceita o risco de perda de dados. Grava quem, quando e o texto do termo. |
| **Mídia do TI** | HD externo ou pendrive do setor de TI onde o backup fica guardado até a devolução. |
| **Descarte** | Eliminação dos dados do backup na mídia do TI, feita por uma pessoa e confirmada no sistema, em até 30 dias após a entrega. |
| **Entrega** | Devolução do equipamento de bancada ao setor, com o nome de quem retirou. Status ENTREGUE. |
| **Registro** | Anotação na linha do tempo da OS: diagnóstico, ação, observação interna, orientação ao solicitante ou observação do solicitante. Imutável. |
| **Orientação** | Registro da equipe visível ao solicitante. |
| **Evento** | Registro automático de mudança (status, modalidade, prioridade, prazo, técnicos, recebimento, backup). Tabela `os_evento`, imutável. |
| **Prazo previsto** | Data em que a equipe espera concluir. OS em atendimento com prazo vencido fica **atrasada**. |
| **Em atendimento** | Status RECEBIDO, EM_ANALISE ou AGUARDANDO_PECA. |
| **Terminal** | Status ENTREGUE ou CANCELADO: a OS não muda mais. |
| **Encerrada** (filtro de busca) | ENTREGUE, CANCELADO, ou FINALIZADO fora da bancada. |
| **Versão** (`versao`) | Número que aumenta a cada alteração da OS ou do agendamento. Usado para impedir que uma pessoa sobrescreva a alteração de outra. |
| **Exclusão lógica / inativação** | Marcar um registro como excluído ou inativo sem apagá-lo do banco. |
| **Senha temporária** | Senha gerada pelo Admin, válida por 24 h, que obriga a troca no próximo acesso. |
| **Revisão de senha** (`revisaoSenha`) | Identificador que muda a cada troca de senha e invalida tokens antigos. |
| **Autocadastro** | Cadastro feito pelo próprio solicitante na tela de login; fica pendente até o Admin aprovar. |
| **JWT** | Token assinado entregue no login e enviado em cada chamada à API. |
| **Migração (Flyway)** | Arquivo SQL numerado (`V1__...sql`) que evolui o banco. Aplicado uma única vez, em ordem. |
| **Proxy reverso** | O Nginx recebendo as requisições do navegador e repassando `/api` ao backend. |
| **PWA** | Progressive Web App: o site pode ser instalado como aplicativo e mostra uma página própria sem conexão. Exige HTTPS. |
| **Service worker** | Script do navegador (`sw.js`) que viabiliza o PWA. |
| **AnyDesk** | Programa de acesso remoto usado pelo TI. O sistema guarda só o ID informado pelo solicitante. |
| **DTI** | Departamento de Tecnologia da Informação da Prefeitura. |
| **MVP** | Produto mínimo viável: o escopo entregue na versão 1.0. |
| **A CONFERIR** | Marca nesta documentação para pontos que precisam ser verificados no servidor. |
