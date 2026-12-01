<div align="center">

<img src="docs/imagens/brasao-santana-do-livramento.png" alt="Brasão de Sant'Ana do Livramento" width="180">

# Sistema de Controle de Manutenção

**Chamados e ordens de serviço de TI da Prefeitura Municipal de Sant'Ana do Livramento**

Do pedido do servidor até a entrega do equipamento: triagem, atendimento remoto, presencial ou em bancada, protocolo de backup e histórico completo.

<br>

![Java 21](https://img.shields.io/badge/Java-21-1F6B3F?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot 4](https://img.shields.io/badge/Spring_Boot-4.1-1F6B3F?style=for-the-badge&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-1F6B3F?style=for-the-badge&logo=postgresql&logoColor=white)
![React 18](https://img.shields.io/badge/React-18-1F6B3F?style=for-the-badge&logo=react&logoColor=white)
![Vite](https://img.shields.io/badge/Vite-5-1F6B3F?style=for-the-badge&logo=vite&logoColor=white)
![PWA](https://img.shields.io/badge/PWA-instal%C3%A1vel-1F6B3F?style=for-the-badge&logo=pwa&logoColor=white)

[**Documentação**](docs/README.md) ·
[**Como rodar**](#como-rodar) ·
[**Arquitetura**](#arquitetura) ·
[**Equipe**](#equipe)

</div>

<br>

## 📋 Sobre o projeto

O setor de TI da Prefeitura recebe pedidos de suporte de todas as secretarias. Muitos problemas se resolvem por acesso remoto; outros exigem que o computador vá até a bancada do TI, e nesse caso os dados do usuário precisam ser protegidos.

O sistema organiza esse trabalho em **ordens de serviço (OS)**:

- o **servidor municipal** abre o chamado pelo navegador ou pelo celular e acompanha o andamento;
- a **recepção do TI** faz a triagem e designa os técnicos;
- os **técnicos** registram diagnóstico, ações e orientações numa linha do tempo;
- quando o equipamento vai à bancada, o sistema exige o **protocolo de backup** (com backup ou com ciência do risco de perda de dados) e controla a devolução e o descarte dos dados.

Projeto desenvolvido em parceria entre a **Prefeitura Municipal de Sant'Ana do Livramento** e o **IFSul — campus Santana do Livramento**, no curso de Tecnologia em Análise e Desenvolvimento de Sistemas (2026/2).

## ✨ Funcionalidades

<table>
<tr>
<td width="50%" valign="top">

**🎫 Chamados**
- Abertura com questionário rápido (liga? tem rede? AnyDesk?)
- Preferência de backup informada já na abertura
- Triagem com modalidade, prioridade e vários técnicos
- Fluxo de status com regras validadas no servidor
- Linha do tempo com diagnósticos, ações e orientações
- Busca com filtros combinados e paginação

</td>
<td width="50%" valign="top">

**🛠️ Bancada e backup**
- Recebimento do equipamento com acessórios
- Protocolo de backup ou termo de ciência de risco
- Acompanhamento do backup até a devolução
- Controle de descarte em até 30 dias após a entrega
- Entrega registrada com o nome de quem retirou

</td>
</tr>
<tr>
<td width="50%" valign="top">

**👥 Pessoas e cadastros**
- Autocadastro de servidores com aprovação do administrador
- Quatro perfis com permissões verificadas na API
- Senha temporária gerada pelo administrador
- Setores (com ramais e endereços) e equipamentos patrimoniados
- Foto de perfil

</td>
<td width="50%" valign="top">

**📊 Gestão**
- Agenda técnica por técnico
- Relatórios por status, modalidade e setor
- OS atrasadas e descartes pendentes
- Histórico imutável de todas as mudanças
- Interface responsiva e instalável (PWA)

</td>
</tr>
</table>

## 👤 Perfis

| Perfil | O que faz |
|---|---|
| 🧑‍💼 **Solicitante** | Servidor municipal. Abre e acompanha os próprios chamados. |
| 📞 **Atendente** | Recepção do TI. Abre chamados por telefone, faz triagem, recebe e entrega equipamentos. |
| 🔧 **Técnico** | Atende as OS em que está designado e registra o trabalho. |
| 🛡️ **Administrador** | Tudo o que o atendente faz, mais usuários, senhas e aprovação de cadastros. |

## 🔄 Ciclo de uma OS

```mermaid
stateDiagram-v2
    direction LR
    [*] --> RECEBIDO: abertura
    RECEBIDO --> EM_ANALISE: triagem e início
    EM_ANALISE --> AGUARDANDO_PECA: falta peça
    AGUARDANDO_PECA --> EM_ANALISE
    EM_ANALISE --> RECEBIDO: escalonar p/ bancada
    EM_ANALISE --> FINALIZADO
    FINALIZADO --> EM_ANALISE: reabrir
    FINALIZADO --> ENTREGUE: devolução (bancada)
    RECEBIDO --> CANCELADO
    EM_ANALISE --> CANCELADO
    ENTREGUE --> [*]
    CANCELADO --> [*]
```

Diagrama simplificado. As regras de cada transição (quem pode, o que é exigido) estão em [docs/07-ordem-de-servico.md](docs/07-ordem-de-servico.md).

<a id="arquitetura"></a>

## 🏗️ Arquitetura

```mermaid
flowchart LR
    U["🌐 Navegador<br/>computador ou celular"] -->|HTTP| N["Nginx :80"]
    N -->|"/  arquivos estáticos"| F["Dashboard<br/>React + Vite"]
    N -->|"/api  proxy reverso"| B["API REST<br/>Spring Boot"]
    B -->|JDBC| D[("PostgreSQL")]
    B -.->|Flyway| D
```

| Camada | Tecnologias |
|---|---|
| **Backend** | Java 21 · Spring Boot 4 (Web MVC, Security, Data JPA, Validation, Actuator) · JWT · Flyway |
| **Banco** | PostgreSQL 14+ com migrações versionadas (`V1` … `V17`) |
| **Frontend** | React 18 · React Router · Vite 5 · axios · Tabler Icons · PWA |
| **Produção** | Servidor Linux · Nginx · systemd |

## 📁 Estrutura

```
.
├── docs/                  📚 documentação técnica (comece por aqui)
├── manutencao-backend/    ☕ API em Java + Spring Boot
├── dashboard-web/         ⚛️  interface em React + Vite
├── TUTORIAL-USO-DO-SITE.md  manual de uso para os servidores
└── antigo/                arquivos substituídos, só para consulta
```

<a id="como-rodar"></a>

## 🚀 Como rodar

**Pré-requisitos:** JDK 21, Maven, Node.js 18+ e PostgreSQL 14+ (com ICU).

**1. Banco de dados**

```sql
CREATE USER manutencao WITH PASSWORD 'dev';
CREATE DATABASE manutencao OWNER manutencao;
```

**2. Backend** — na primeira execução, informe o administrador inicial:

```bash
cd manutencao-backend
APP_ADMIN_INICIAL_EMAIL=admin@local.test APP_ADMIN_INICIAL_SENHA=Admin1234 mvn spring-boot:run
```

A API sobe em `http://localhost:8080` e o Flyway cria todas as tabelas.

**3. Frontend**

```bash
cd dashboard-web
npm ci
npm run dev
```

Acesse `http://localhost:3000` e entre com o administrador.

> Rodando pelo IntelliJ, Windows ou com outro banco? Veja o passo a passo completo em [docs/02-ambiente-local.md](docs/02-ambiente-local.md).

**Testes**

```bash
cd manutencao-backend && mvn test
cd dashboard-web && npm test && npm run build
```

## 📚 Documentação

A pasta [`docs/`](docs/README.md) reúne tudo o que é preciso para manter e evoluir o sistema:

| | |
|---|---|
| 🧭 [Visão geral](docs/01-visao-geral.md) | 🔐 [Segurança e permissões](docs/05-seguranca-permissoes.md) |
| 💻 [Ambiente local](docs/02-ambiente-local.md) | 🗄️ [Banco de dados](docs/06-banco-de-dados.md) |
| ⚙️ [Configuração](docs/03-configuracao.md) | 🎫 [Ordem de serviço](docs/07-ordem-de-servico.md) |
| 🧱 [Arquitetura do backend](docs/04-arquitetura-backend.md) | 🔌 [Referência da API](docs/09-api-referencia.md) |
| ⚛️ [Frontend](docs/10-frontend.md) | 🚢 [Implantação e operação](docs/12-implantacao-operacao.md) |
| 🧪 [Testes](docs/11-testes.md) | 🍳 [Receitas passo a passo](docs/13-receitas.md) |
| 🤝 [Como contribuir](docs/17-como-contribuir.md) | 🆘 [Solução de problemas](docs/19-solucao-de-problemas.md) |

Vai assumir o projeto? Comece pela [passagem de equipe](docs/18-passagem-de-equipe.md).

<a id="equipe"></a>

## 👥 Equipe

<table>
<tr>
<td align="center" width="50%">
<b>Angelo Pinto Dutra Filho</b><br>
<sub>Backend · banco de dados · segurança</sub>
</td>
<td align="center" width="50%">
<b>Bruno Valério Costa</b><br>
<sub>Frontend · PWA</sub>
</td>
</tr>
</table>

**Orientação:** Prof.ª Karine Nora Dias e Prof. Vinicius Bittencourt da Silva — IFSul, campus Santana do Livramento

## ⚖️ Uso e licença

Este software foi desenvolvido no âmbito de um acordo de cooperação acadêmica entre a Prefeitura Municipal de Sant'Ana do Livramento e o IFSul.

- O software é registrado em nome do **IFSul**.
- A **Prefeitura Municipal de Sant'Ana do Livramento** tem licença de uso gratuita e permanente.
- **Não é permitido** vender, licenciar ou explorar o software comercialmente.
- O software é fornecido no estado em que se encontra, sem garantias.

O brasão é símbolo oficial do município de Sant'Ana do Livramento e é usado aqui apenas para identificar o sistema da Prefeitura.

<div align="center">
<br>
<sub>Feito em Sant'Ana do Livramento — RS 🇧🇷</sub>
</div>
