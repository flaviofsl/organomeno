# Organomeno — Sistema de Gestão Financeira Familiar

O **Organomeno** é uma aplicação web de gestão financeira voltada para famílias. O propósito central é oferecer visibilidade completa sobre o fluxo de dinheiro de um núcleo familiar: quem provê, quem depende, quais contas existem, como as receitas e despesas se distribuem entre os membros e categorias, e como o saldo evolui ao longo do tempo.

A ideia parte de uma realidade comum: famílias gerenciam finanças de forma compartilhada, com provedores principais, dependentes financeiros e membros que contribuem parcialmente. O sistema mapeia essa estrutura de forma visual (organograma familiar) e a conecta diretamente aos lançamentos financeiros, oferecendo uma visão integrada que vai além de um simples controle de gastos pessoais.

---

## Telas do Sistema

### Autenticação

| Login | Cadastro de Usuário | Recuperação de Senha |
|-------|--------------------|--------------------|
| ![Login](Documentação/telas/01_login.png) | ![Cadastro](Documentação/telas/02_cadastro_usuario.png) | ![Recuperar Senha](Documentação/telas/03_esqueci_senha.png) |

---

### Dashboard

Visão geral das finanças da família: saldo consolidado, resumo de receitas e despesas do período, gráficos de evolução e alertas relevantes.

![Dashboard](Documentação/telas/04_dashboard.png)

---

### Movimentações Financeiras

| Extrato | Registrar Lançamento |
|---------|---------------------|
| ![Extrato](Documentação/telas/05_extrato.png) | ![Registrar](Documentação/telas/06_registrar_lancamento.png) |

| Lista de Receitas | Lista de Despesas |
|------------------|------------------|
| ![Receitas](Documentação/telas/07_lista_receitas.png) | ![Despesas](Documentação/telas/08_lista_despesas.png) |

| Manutenção de Transação | Detalhe da Transação |
|------------------------|---------------------|
| ![Manutenção](Documentação/telas/09_manutencao_transacao.png) | ![Detalhe](Documentação/telas/10_detalhe_transacao.png) |

| Livro Caixa | Prévia de Impressão |
|-------------|---------------------|
| ![Livro Caixa](Documentação/telas/11_livro_caixa.png) | ![Impressão](Documentação/telas/12_previa_impressao.png) |

---

### Transferências

| Lista de Transferências | Formulário de Transferência |
|------------------------|-----------------------------|
| ![Transferências](Documentação/telas/13_lista_transferencias.png) | ![Form Transferência](Documentação/telas/14_form_transferencia.png) |

---

### Contas Bancárias

| Lista de Contas | Formulário de Conta |
|----------------|---------------------|
| ![Contas](Documentação/telas/15_lista_contas.png) | ![Form Conta](Documentação/telas/16_form_conta.png) |

---

### Categorias

| Lista de Categorias | Formulário de Categoria |
|--------------------|------------------------|
| ![Categorias](Documentação/telas/18_lista_categorias.png) | ![Form Categoria](Documentação/telas/19_form_categoria.png) |

---

### Importação de Dados

| Importar OFX | Importar Fatura |
|--------------|----------------|
| ![OFX](Documentação/telas/21_importar_ofx.png) | ![Fatura](Documentação/telas/22_importar_fatura.png) |

---

### Gestão Familiar

| Hub Família | Estrutura Familiar |
|-------------|-------------------|
| ![Família](Documentação/telas/23_hub_familia.png) | ![Estrutura](Documentação/telas/24_estrutura_familiar.png) |

| Dependentes | Provedores | Entidades |
|-------------|------------|-----------|
| ![Dependentes](Documentação/telas/26_dependentes.png) | ![Provedores](Documentação/telas/27_provedores.png) | ![Entidades](Documentação/telas/28_entidades.png) |

---

### Configurações

| Configurações Gerais | Notificações |
|---------------------|--------------|
| ![Config Gerais](Documentação/telas/29_configuracoes_gerais.png) | ![Notificações](Documentação/telas/30_configuracoes_notificacoes.png) |

---

## Funcionalidades Principais

- **Dashboard financeiro** com visão consolidada de saldos, receitas, despesas e evolução mensal
- **Extrato e livro caixa** com histórico completo de movimentações e prévia para impressão
- **Gestão de contas bancárias** — corrente, poupança, salário e investimento
- **Controle de receitas e despesas** com categorização detalhada
- **Transferências entre contas** com rastreabilidade completa
- **Importação de extratos OFX** para conciliação automática com movimentos bancários
- **Importação de faturas** de cartão de crédito
- **Estrutura familiar** — organograma com provedores, dependentes e vínculos financeiros
- **Gestão de membros** — adicionar/editar membros, dependentes e provedores
- **Cadastro de entidades** (pessoas físicas e jurídicas) vinculadas a lançamentos
- **Configurações** de notificações e preferências gerais

---

## Arquitetura

O projeto é dividido em dois módulos independentes que se comunicam via API REST:

```
organomeno/
├── frontend/          # SPA React (porta 3000)
└── backend-java/      # API REST Quarkus (porta 8080)
```

### Frontend

| Tecnologia | Versão | Uso |
|------------|--------|-----|
| React | 19 | Framework UI |
| TypeScript | 5.8 | Tipagem estática |
| Vite | 6 | Build e dev server |
| Tailwind CSS | 4 | Estilização |
| Recharts | 3 | Gráficos financeiros |
| Motion | 12 | Animações de tela |
| Lucide React | — | Ícones |
| date-fns | 4 | Manipulação de datas |
| Google Generative AI | — | Integração com IA (Gemini) |

Roteamento 100% client-side implementado em `frontend/src/lib/routing.ts`, sem dependência de biblioteca de router externa.

### Backend

| Tecnologia | Versão | Uso |
|------------|--------|-----|
| Java | 17 | Linguagem |
| Quarkus | 3.9.3 | Framework REST |
| Hibernate ORM Panache | — | Persistência |
| MariaDB | — | Banco de dados |
| Lombok | 1.18.30 | Redução de boilerplate |
| MapStruct | 1.5.5 | Mapeamento DTO ↔ Entity |
| ofx4j | 1.37 | Parser de arquivos OFX |
| Apache POI | 5.2 | Leitura de planilhas Excel |
| Jsoup | 1.16.1 | Parse de HTML (notas fiscais) |

---

## Como Executar

### Pré-requisitos

- Node.js 18+
- Java 17+
- MariaDB
- Maven 3.9+

### Frontend

```bash
cd frontend
npm install
npm run dev
# Acesse: http://localhost:3000
```

O frontend chama `/api` na mesma origem. O Vite encaminha essas requisições ao backend em `http://127.0.0.1:9090`, preservando o caminho `/api`. Para outro servidor, configure `API_PROXY_TARGET` no arquivo `frontend/.env.local` e reinicie o Vite. `VITE_API_BASE_URL` permite definir uma URL absoluta quando necessário. Em produção, configure o servidor web para encaminhar `/api` ao backend ou defina a URL pública da API em `VITE_API_BASE_URL` antes do build.

### Backend

```bash
cd backend-java

# Copie .env.example para .env e preencha suas credenciais locais
cp .env.example .env

# Modo desenvolvimento (hot reload)
./mvnw compile quarkus:dev
# API disponível em: http://localhost:9090
# Dev UI: http://localhost:9090/q/dev
```

Os perfis `dev`, `devspace` e `prod` usam o MariaDB configurado pelas variáveis `DB_USERNAME`, `DB_PASSWORD` e `DB_JDBC_URL`. No desenvolvimento, elas podem ser definidas em `backend-java/.env` (ignorado pelo Git), usando `.env.example` como modelo. Execute os comandos do backend a partir da pasta `backend-java` para carregar esse arquivo. Em produção, forneça as variáveis pelo ambiente ou gerenciador de segredos. O schema é atualizado sem recriar as tabelas. Apenas os testes usam H2 em memória. Para sobrescrever a conexão, use `QUARKUS_DATASOURCE_JDBC_URL`, `QUARKUS_DATASOURCE_USERNAME` e `QUARKUS_DATASOURCE_PASSWORD`.

### Build para produção

```bash
# Frontend
cd frontend && npm run build

# Backend (JAR)
cd backend-java && ./mvnw package
java -jar target/quarkus-app/quarkus-run.jar

# Backend (executável nativo com GraalVM)
cd backend-java && ./mvnw package -Dnative
./target/organomeno-1.0.0-SNAPSHOT-runner
```

---

## Estrutura de Telas (Rotas)

| Rota | Tela |
|------|------|
| `/login` | Login |
| `/register-user` | Cadastro de usuário |
| `/forgot-password` | Recuperação de senha |
| `/dashboard` | Dashboard financeiro |
| `/ledger` | Extrato |
| `/register` | Registrar lançamento |
| `/income-list` | Lista de receitas |
| `/expense-list` | Lista de despesas |
| `/maintain-transaction` | Manutenção de transação |
| `/transaction-detail` | Detalhe da transação |
| `/ledger-book` | Livro caixa |
| `/ledger-print-preview` | Prévia de impressão |
| `/transfer-list` | Transferências |
| `/transfer-form` | Formulário de transferência |
| `/account-list` | Lista de contas |
| `/account-form` | Formulário de conta |
| `/category-list` | Lista de categorias |
| `/category-form` | Formulário de categoria |
| `/import-ofx` | Importar extrato OFX |
| `/import-invoice` | Importar fatura |
| `/family` | Hub familiar |
| `/family-structure` | Estrutura familiar |
| `/add-family-member` | Adicionar membro |
| `/dependents` | Dependentes |
| `/providers` | Provedores |
| `/entities` | Entidades (pessoas/empresas) |
| `/general-settings` | Configurações gerais |
| `/notification-settings` | Configurações de notificações |

---

## Estrutura Familiar — Conceito

O diferencial do Organomeno em relação a apps de finanças pessoais convencionais é a modelagem da **estrutura financeira familiar**. A aplicação representa os relacionamentos de dependência financeira em forma de organograma:

```
João ─────────┬───────── Maria
   (provedor) │          (provedora)
              │
     ┌────────┴────────┐
     │                 │
  Ana + Pedro        Carlos
  (contribuem)     (dependente)
        │
     Beatriz
    (dependente)
```

Cada membro pode ser classificado como **provedor principal**, **co-provedor** ou **dependente financeiro**, e essa estrutura influencia diretamente os relatórios e a visão consolidada das finanças.

---

## Licença

Consulte o arquivo [LICENSE](LICENSE) para os termos de uso.


### Perfis e controle de acesso (RBAC)

O menu **Cadastro de usuários** contém **Usuários** e **Perfis de acesso**. Cadastre um perfil com permissões de **Consultar** e **Manter** por módulo e vincule-o ao usuário no formulário. Manter exige Consultar. Perfis personalizados podem ser editados, desativados e excluídos quando não estiverem vinculados a usuários.

Os perfis padrão são protegidos: **Administrador** tem todas as permissões; **Membro** mantém os módulos de negócio sem administrar usuários e perfis; **Visualizador** consulta os módulos de negócio. O cadastro público cria um novo grupo com seu administrador. O cadastro interno cria usuários no grupo da sessão, com o perfil selecionado. Perfis e usuários de outros grupos não são expostos nessas APIs. Um operador não pode conceder permissões que não possui nem alterar usuários ou perfis com permissões superiores às suas. O próprio usuário não pode alterar seu perfil, preservando o acesso do administrador.

As APIs exigem `Authorization: Bearer <token>`, exceto cadastro público, login, recuperação/redefinição de senha e health check. O login retorna uma sessão aleatória de 8 horas, cujo hash é armazenado em `SESSAO_ACESSO`. `GET /api/auth/me` informa o usuário e suas permissões atuais; `POST /api/auth/logout` revoga a sessão. Mudanças de perfil são verificadas em cada requisição, e a troca de senha revoga as sessões do usuário. Respostas 401 encerram a sessão do frontend; respostas 403 indicam falta de permissão. O frontend esconde menus e ações e bloqueia navegação direta, enquanto a API faz a autorização definitiva.

As tabelas `PERFIL_ACESSO`, `PERFIL_PERMISSAO` e `SESSAO_ACESSO`, e o vínculo `USUARIO.ID_PERFIL`, são criados pela atualização do schema já configurada. No primeiro login após a atualização, os papéis anteriores (`ADMIN`, `MEMBRO`, `VISUALIZADOR`) são associados aos perfis padrão do grupo. Tokens antigos exigem novo login.

Validação do backend: `cd backend-java && ./mvnw test`. Para incluir o fluxo de navegador com Playwright, instale as dependências Node da raiz e do frontend e execute `./mvnw test -Drbac.browser=true` pela pasta do backend (Chromium do Playwright deve estar instalado). Esse teste inicia um frontend temporário e encaminha as chamadas de API exclusivamente para o H2 isolado do QuarkusTest, sem criar registros no MariaDB da aplicação.


### Menu da conta

O avatar da barra superior usa as iniciais do usuário da sessão e exibe nome, e-mail, perfil e grupo familiar. O dropdown oferece **Minha conta**, **Alterar senha**, configurações permitidas pelo RBAC e **Sair**. Pode ser fechado com Escape, Tab para fora ou clique fora, e permite navegar pelas opções com as setas.

`/account-settings` edita nome e e-mail; `/account-security` altera a senha. As alterações são persistidas por `PUT /api/auth/me`, disponível a qualquer usuário autenticado e restrito à identidade da própria sessão. Perfil, papel, grupo e ID não podem ser modificados por esse endpoint. Alterações de e-mail e senha exigem a senha atual; a troca de senha revoga todas as sessões e exige novo login. O nome salvo é atualizado também no topo da aplicação.


### Categoria pai

Em `/categories`, a adição rápida e o formulário de edição permitem selecionar uma categoria pai real ou escolher **Nenhuma (Categoria Principal)** para remover o vínculo. O relacionamento é persistido em `CATEGORIAS.ID_CATEGORIA_PAI` e devolvido pela API como `idCategoriaPai` e `nomeCategoriaPai`. A interface exclui a própria categoria e suas descendentes das opções, e o backend impede ciclos e vínculos entre grupos familiares diferentes. Uma categoria com filhas só pode ser excluída depois de remover ou alterar os vínculos.


### Livro de Movimentação

O menu **Livro de Movimentação** abre `/livro-movimentacao`, com os registros de `LIVRO_MOVIMENTACAO` consultados em `GET /api/movimentacoes/`. A tela permite pesquisar, filtrar por tipo, conta e período, atualizar a consulta e navegar em páginas de 20 registros. Os totais de entradas, saídas e resultado correspondem aos filtros selecionados. A consulta usa a permissão `lancamentos:ler` e limita os registros ao grupo da sessão; registros legados sem grupo explícito só são incluídos quando a origem permite identificar o grupo pela conta, lançamento ou usuário criador.


### Dados privados e versionamento

Não versione `.env`, chaves privadas, extratos OFX/QFX/QIF, backups, bases locais nem capturas com dados reais. Os arquivos `.env.example` devem conter somente exemplos. Variáveis `VITE_*` são incorporadas ao frontend e ficam públicas; chaves de serviços devem ser usadas no backend. Documentos e capturas privados removidos do índice permanecem no computador.

Remover um arquivo do índice não apaga commits antigos. Caso credenciais tenham sido commitadas, troque-as; se já houve publicação de dados pessoais ou financeiros, também será necessário limpar o histórico e as cópias remotas de forma coordenada.
