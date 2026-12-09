-- Schema inicial do Organomeno (MariaDB), gerado a partir das entidades JPA.
-- Banco novo: o Flyway executa este arquivo.
-- Banco que já existia (criado pelo antigo hibernate "update"): o Flyway só marca a versão 1
-- (baseline-on-migrate) e NÃO executa este arquivo.
-- Mudanças futuras de schema: criar V2__descricao.sql, V3__..., nunca editar este arquivo.

create table ARQUIVO_OFX_TRANSACOES (ID_ARQUIVO_OFX bigint not null, ID_ARQUIVO_OFX_TRANSACAO bigint not null auto_increment, ID_CONTA_ORIGEM bigint, ID_LANCAMENTO bigint, CHAVE_TRANSACAO varchar(64), FIT_ID varchar(255) not null, TIPO_TRANSACAO varchar(255) not null, primary key (ID_ARQUIVO_OFX_TRANSACAO)) engine=InnoDB;
create table ARQUIVOS_OFX (QUANTIDADE_DESPESAS integer, QUANTIDADE_RECEITAS integer, DATA_IMPORTACAO datetime(6) not null, ID_ARQUIVO_OFX bigint not null auto_increment, ID_CONTA bigint not null, ID_GRUPO_FAMILIAR bigint, ID_USUARIO_IMPORTADOR bigint, NOME_ARQUIVO varchar(255) not null, primary key (ID_ARQUIVO_OFX)) engine=InnoDB;
create table CATEGORIAS (ATIVA bit, ID_CATEGORIA bigint not null auto_increment, ID_CATEGORIA_PAI bigint, ID_GRUPO_FAMILIAR bigint, COR varchar(255), DESCRICAO varchar(255), ICONE varchar(255), NOME varchar(255) not null, TIPO varchar(255), primary key (ID_CATEGORIA)) engine=InnoDB;
create table CONTAS (ATIVA bit, SALDO_ATUAL decimal(19,2), SALDO_INICIAL decimal(19,2), ID_CONTA bigint not null auto_increment, ID_GRUPO_FAMILIAR bigint, ID_MEMBRO_RESPONSAVEL bigint, AGENCIA varchar(255), BANCO varchar(255) not null, NOME varchar(255) not null, NUMERO_CONTA varchar(255), TIPO_CONTA varchar(255), primary key (ID_CONTA)) engine=InnoDB;
create table CONTATOS (ATIVA bit, ID_CONTATO bigint not null auto_increment, ID_PESSOA bigint, TIPO varchar(255) not null, VALOR varchar(255) not null, primary key (ID_CONTATO)) engine=InnoDB;
create table DEPENDENCIA_FINANCEIRA (NIVEL_DEPENDENCIA integer, DEPENDENTE_ID bigint not null, ID_DEPENDENCIA bigint not null auto_increment, ID_GRUPO_FAMILIAR bigint not null, RESPONSAVEL_ID bigint not null, primary key (ID_DEPENDENCIA)) engine=InnoDB;
create table DEPENDENCIAS (NIVEL_DEPENDENCIA integer, DEPENDENTE_ID bigint not null, ID_DEPENDENCIA bigint not null auto_increment, RESPONSAVEL_ID bigint not null, primary key (ID_DEPENDENCIA)) engine=InnoDB;
create table DESPESAS (DESPESA_VALOR_BRUTO float(53), ID_CATEGORIA integer, ID_CONTA integer, ID_DESPESAS integer not null auto_increment, ID_OPERADOR integer, NOTA_FISCAL_VINCULADA integer, DATA_CADASTRO datetime(6), DATA_TRANSACAO datetime(6), ID_GRUPO_FAMILIAR bigint, DESPESA_DESCRICAO varchar(255), DESPESA_NOME varchar(255), TRANSACAO_FITID varchar(255), primary key (ID_DESPESAS)) engine=InnoDB;
create table ENDERECOS (ID_ENDERECO integer not null auto_increment, ID_PESSOA integer, BAIRRO varchar(255), CEP varchar(255), CIDADE varchar(255), COMPLEMENTO_ENDERECO varchar(255), ENDERECO varchar(255), NUMERO_ENDERECO varchar(255), UF varchar(255), nome_endereco varchar(255), primary key (ID_ENDERECO)) engine=InnoDB;
create table ENTIDADE_EXTERNA (ATIVO bit not null, ID_ENTIDADE bigint not null auto_increment, ID_GRUPO_FAMILIAR bigint not null, CNPJ varchar(255), CPF varchar(255), IE varchar(255), IRPF varchar(255), IRPJ varchar(255), NOME varchar(255) not null, RG varchar(255), TIPO_PESSOA varchar(255), primary key (ID_ENTIDADE)) engine=InnoDB;
create table GRUPO_FAMILIAR (ATIVO bit not null, DATA_CRIACAO datetime(6) not null, ID_GRUPO_FAMILIAR bigint not null auto_increment, DESCRICAO varchar(255), NOME varchar(255) not null, PLANO varchar(255), primary key (ID_GRUPO_FAMILIAR)) engine=InnoDB;
create table ITENS_NOTA_FISCAL (ITEM_ID integer not null auto_increment, ITEM_QUANTIDADE float(53), ITEM_VALOR_BRUTO float(53), NOTA_VINCULADA integer not null, ITEM_DESCRICAO varchar(255), ITEM_UND_MEDIDA varchar(255), primary key (ITEM_ID)) engine=InnoDB;
create table LANCAMENTO (DATA_TRANSACAO date not null, ID_NOTA_FISCAL integer, RECORRENTE bit, VALOR_BRUTO decimal(19,2) not null, VALOR_LIQUIDO decimal(19,2), DATA_CADASTRO datetime(6) not null, ID_CATEGORIA bigint, ID_CONTA bigint, ID_ENTIDADE_EXTERNA bigint, ID_GRUPO_FAMILIAR bigint not null, ID_LANCAMENTO bigint not null auto_increment, ID_MEMBRO bigint, ID_USUARIO_CRIADOR bigint not null, DESCRICAO varchar(255) not null, FIT_ID varchar(255), STATUS varchar(255) not null, TIPO varchar(255) not null, primary key (ID_LANCAMENTO)) engine=InnoDB;
create table LIVRO_MOVIMENTACAO (DATA_MOVIMENTACAO date not null, VALOR decimal(19,2) not null, DATA_CADASTRO datetime(6), ID_ARQUIVO_OFX bigint, ID_CONTA bigint, ID_GRUPO_FAMILIAR bigint, ID_LANCAMENTO bigint, ID_MOVIMENTACAO bigint not null auto_increment, ID_USUARIO_CRIADOR bigint, DESCRICAO varchar(255), NOME varchar(255), TIPO_MOVIMENTACAO varchar(255) not null, primary key (ID_MOVIMENTACAO)) engine=InnoDB;
create table MEMBRO_FAMILIA (ATIVO bit not null, DATA_NASCIMENTO date, ORCAMENTO_MENSAL decimal(19,2), RENDA_MENSAL decimal(19,2), ID_GRUPO_FAMILIAR bigint not null, ID_MEMBRO bigint not null auto_increment, ID_USUARIO bigint, CNPJ varchar(255), CPF varchar(255), NOME varchar(255) not null, PAPEL_FINANCEIRO varchar(255), TIPO_PESSOA varchar(255), primary key (ID_MEMBRO)) engine=InnoDB;
create table NOTA_FISCAL (NOTA_ID integer not null auto_increment, NOTA_VALOR_BRUTO float(53), ID_GRUPO_FAMILIAR bigint, ID_USUARIO_IMPORTADOR bigint, NOTA_DATA_CADASTRO datetime(6), NOTA_DESCRICAO varchar(255), primary key (NOTA_ID)) engine=InnoDB;
create table PERFIL_ACESSO (ativo bit not null, ID_GRUPO_FAMILIAR bigint not null, id bigint not null auto_increment, NOME varchar(100) not null, descricao varchar(500), codigoSistema varchar(255), primary key (id)) engine=InnoDB;
create table PERFIL_PERMISSAO (ID_PERFIL bigint not null, PERMISSAO varchar(255) not null, primary key (ID_PERFIL, PERMISSAO)) engine=InnoDB;
create table PESSOAS (DATA_NASCIMENTO date, ID_GRUPO_FAMILIAR bigint, ID_PESSOA bigint not null auto_increment, CNPJ varchar(255), CPF varchar(255), IE varchar(255), IRPF varchar(255), IRPJ varchar(255), NOME varchar(255) not null, RG varchar(255), SEXO varchar(255), TIPO_PESSOA varchar(255), primary key (ID_PESSOA)) engine=InnoDB;
create table RECEITAS (DESPESA_VALOR_BRUTO float(53), ID_CATEGORIA integer, ID_CONTA integer, ID_OPERADOR integer, ID_RECEITA integer not null auto_increment, NOTA_FISCAL_VINCULADA integer, DATA_CADASTRO datetime(6), DATA_TRANSACAO datetime(6), ID_GRUPO_FAMILIAR bigint, DESPESA_DESCRICAO varchar(255), DESPESA_NOME varchar(255), TRANSACAO_FITID varchar(255), primary key (ID_RECEITA)) engine=InnoDB;
create table RECORRENCIAS (ATIVO bit, ID_RECORRENCIA integer not null auto_increment, PARCELA_ATUAL integer, PROXIMA_DATA date, TOTAL_PARCELAS integer, DATA_CADASTRO datetime(6), ID_GRUPO_FAMILIAR bigint, ID_LANCAMENTO_ORIGEM bigint, NOME varchar(255), TIPO_RECORRENCIA varchar(255), primary key (ID_RECORRENCIA)) engine=InnoDB;
create table SESSAO_ACESSO (ID_USUARIO bigint not null, expiraEm datetime(6) not null, tokenHash varchar(64) not null, primary key (tokenHash)) engine=InnoDB;
create table TOKEN_RECUPERACAO_SENHA (USADO bit not null, DATA_EXPIRACAO datetime(6) not null, ID_TOKEN bigint not null auto_increment, ID_USUARIO bigint not null, TOKEN varchar(255) not null, primary key (ID_TOKEN)) engine=InnoDB;
create table TRANSFERENCIAS (ATIVA bit, ID_TRANSFERENCIA integer not null auto_increment, VALOR decimal(18,2) not null, DATA_TRANSFERENCIA datetime(6) not null, ID_CONTA_DESTINO bigint not null, ID_CONTA_ORIGEM bigint not null, ID_GRUPO_FAMILIAR bigint, ID_USUARIO_CRIADOR bigint, DESCRICAO varchar(255), primary key (ID_TRANSFERENCIA)) engine=InnoDB;
create table USUARIO (ATIVO bit not null, DATA_CRIACAO datetime(6) not null, ID_GRUPO_FAMILIAR bigint not null, ID_PERFIL bigint, ID_USUARIO bigint not null auto_increment, ULTIMO_ACESSO datetime(6), EMAIL varchar(255) not null, NOME varchar(255) not null, PAPEL varchar(255) not null, SENHA_HASH varchar(255) not null, STATUS varchar(255) not null, primary key (ID_USUARIO)) engine=InnoDB;
alter table if exists ARQUIVO_OFX_TRANSACOES add constraint UK_OFX_CONTA_CHAVE unique (ID_CONTA_ORIGEM, CHAVE_TRANSACAO);
alter table if exists PERFIL_ACESSO add constraint UKfm6aiio7qe61q886grav43enl unique (ID_GRUPO_FAMILIAR, NOME);
alter table if exists TOKEN_RECUPERACAO_SENHA add constraint UK_i2li855xbg0jkyelhweqwp67x unique (TOKEN);
alter table if exists USUARIO add constraint uk_usuario_email unique (EMAIL);
alter table if exists ARQUIVO_OFX_TRANSACOES add constraint FK1bbbckuxsgv0kx9n85d8l23fa foreign key (ID_ARQUIVO_OFX) references ARQUIVOS_OFX (ID_ARQUIVO_OFX);
alter table if exists ARQUIVO_OFX_TRANSACOES add constraint FKswf1rm8mioiuhkan9q2kr9jpf foreign key (ID_LANCAMENTO) references LANCAMENTO (ID_LANCAMENTO);
alter table if exists ARQUIVOS_OFX add constraint FKmmrrv8aoxlvf0uh1l839iklld foreign key (ID_CONTA) references CONTAS (ID_CONTA);
alter table if exists ARQUIVOS_OFX add constraint FKejlrvlf6ot9rjlv9gvdhth1hp foreign key (ID_GRUPO_FAMILIAR) references GRUPO_FAMILIAR (ID_GRUPO_FAMILIAR);
alter table if exists ARQUIVOS_OFX add constraint FKfmtxsiev12t8u77dhdd6fvfm8 foreign key (ID_USUARIO_IMPORTADOR) references USUARIO (ID_USUARIO);
alter table if exists CATEGORIAS add constraint FKcw7t9ss68v8ytg3wqdhv1u7og foreign key (ID_CATEGORIA_PAI) references CATEGORIAS (ID_CATEGORIA);
alter table if exists CATEGORIAS add constraint FKi8lianqqf1y60mg7akyfawcow foreign key (ID_GRUPO_FAMILIAR) references GRUPO_FAMILIAR (ID_GRUPO_FAMILIAR);
alter table if exists CONTAS add constraint FK866wam2vx5c6gd6jx5thwpq7d foreign key (ID_GRUPO_FAMILIAR) references GRUPO_FAMILIAR (ID_GRUPO_FAMILIAR);
alter table if exists CONTAS add constraint FKkp0fx17kvi7ahlyxf4x9vkbmw foreign key (ID_MEMBRO_RESPONSAVEL) references MEMBRO_FAMILIA (ID_MEMBRO);
alter table if exists DEPENDENCIA_FINANCEIRA add constraint FKpaftlmlc7in44itk2x75d2fv9 foreign key (DEPENDENTE_ID) references MEMBRO_FAMILIA (ID_MEMBRO);
alter table if exists DEPENDENCIA_FINANCEIRA add constraint FKs1ygq7v5rxviqpm9je02w2ncw foreign key (ID_GRUPO_FAMILIAR) references GRUPO_FAMILIAR (ID_GRUPO_FAMILIAR);
alter table if exists DEPENDENCIA_FINANCEIRA add constraint FK701h8kv5e4x5anprxv8pne5og foreign key (RESPONSAVEL_ID) references MEMBRO_FAMILIA (ID_MEMBRO);
alter table if exists DEPENDENCIAS add constraint FK9ut4sectekwewpees7u3jgv4i foreign key (DEPENDENTE_ID) references PESSOAS (ID_PESSOA);
alter table if exists DEPENDENCIAS add constraint FKhn6u65n88swp01bpm9umf64i5 foreign key (RESPONSAVEL_ID) references PESSOAS (ID_PESSOA);
alter table if exists DESPESAS add constraint FK2an959agri5pdem56kfngypwa foreign key (ID_GRUPO_FAMILIAR) references GRUPO_FAMILIAR (ID_GRUPO_FAMILIAR);
alter table if exists DESPESAS add constraint FK4xskyi401fe37a2aslek18owm foreign key (NOTA_FISCAL_VINCULADA) references NOTA_FISCAL (NOTA_ID);
alter table if exists ENTIDADE_EXTERNA add constraint FKd0s46hnywa7rimlu09gql6779 foreign key (ID_GRUPO_FAMILIAR) references GRUPO_FAMILIAR (ID_GRUPO_FAMILIAR);
alter table if exists ITENS_NOTA_FISCAL add constraint FKiipmg3iwhxijfn83klwdwsxc7 foreign key (NOTA_VINCULADA) references NOTA_FISCAL (NOTA_ID);
alter table if exists LANCAMENTO add constraint FKl7ukyyv78lpv2j6jl7kjdigav foreign key (ID_CATEGORIA) references CATEGORIAS (ID_CATEGORIA);
alter table if exists LANCAMENTO add constraint FKeuquvej1ojki1gkkk2i0cichj foreign key (ID_CONTA) references CONTAS (ID_CONTA);
alter table if exists LANCAMENTO add constraint FKalxhpav86f9ucrj6wrvvu1jqu foreign key (ID_ENTIDADE_EXTERNA) references ENTIDADE_EXTERNA (ID_ENTIDADE);
alter table if exists LANCAMENTO add constraint FK23hlcqdcawamykur1wbt344hb foreign key (ID_GRUPO_FAMILIAR) references GRUPO_FAMILIAR (ID_GRUPO_FAMILIAR);
alter table if exists LANCAMENTO add constraint FKsw19gyly44sa3bp2qil1jc3tx foreign key (ID_MEMBRO) references MEMBRO_FAMILIA (ID_MEMBRO);
alter table if exists LANCAMENTO add constraint FKl1ku8rbm858nrifu8iygjhlqn foreign key (ID_NOTA_FISCAL) references NOTA_FISCAL (NOTA_ID);
alter table if exists LANCAMENTO add constraint FKit6vc098lpbmgk6q5qoybnhmt foreign key (ID_USUARIO_CRIADOR) references USUARIO (ID_USUARIO);
alter table if exists LIVRO_MOVIMENTACAO add constraint FK8qxcoj4glr82ak1leuleo4fyo foreign key (ID_ARQUIVO_OFX) references ARQUIVOS_OFX (ID_ARQUIVO_OFX);
alter table if exists LIVRO_MOVIMENTACAO add constraint FKcyxcupvtv9dshnrhlggmb7k5y foreign key (ID_CONTA) references CONTAS (ID_CONTA);
alter table if exists LIVRO_MOVIMENTACAO add constraint FKpw38ch8kj75s2xsfyv4bsafo3 foreign key (ID_GRUPO_FAMILIAR) references GRUPO_FAMILIAR (ID_GRUPO_FAMILIAR);
alter table if exists LIVRO_MOVIMENTACAO add constraint FKr0v8oaatke4ctmr8pg16onrp foreign key (ID_LANCAMENTO) references LANCAMENTO (ID_LANCAMENTO);
alter table if exists LIVRO_MOVIMENTACAO add constraint FKks4qf812815fm9fhxy9w5hi1g foreign key (ID_USUARIO_CRIADOR) references USUARIO (ID_USUARIO);
alter table if exists MEMBRO_FAMILIA add constraint FK5j3t2s5aa3vio1yoslxel7kwr foreign key (ID_GRUPO_FAMILIAR) references GRUPO_FAMILIAR (ID_GRUPO_FAMILIAR);
alter table if exists MEMBRO_FAMILIA add constraint FKcb91f53unet81c7dh45xtc0vg foreign key (ID_USUARIO) references USUARIO (ID_USUARIO);
alter table if exists NOTA_FISCAL add constraint FKbet5t5m52v94l66pyisy3982 foreign key (ID_GRUPO_FAMILIAR) references GRUPO_FAMILIAR (ID_GRUPO_FAMILIAR);
alter table if exists NOTA_FISCAL add constraint FKt30k30n3ld5f5vmcop3245323 foreign key (ID_USUARIO_IMPORTADOR) references USUARIO (ID_USUARIO);
alter table if exists PERFIL_ACESSO add constraint FKq2q106elio924b4j6q8v41ukq foreign key (ID_GRUPO_FAMILIAR) references GRUPO_FAMILIAR (ID_GRUPO_FAMILIAR);
alter table if exists PERFIL_PERMISSAO add constraint FKrtvq06huljlyq1ediisa0ts0a foreign key (ID_PERFIL) references PERFIL_ACESSO (id);
alter table if exists PESSOAS add constraint FK8vnygn3t1piclom50bf4icsan foreign key (ID_GRUPO_FAMILIAR) references GRUPO_FAMILIAR (ID_GRUPO_FAMILIAR);
alter table if exists RECEITAS add constraint FKringh0k7xvdfipmm5r7kuii6t foreign key (ID_GRUPO_FAMILIAR) references GRUPO_FAMILIAR (ID_GRUPO_FAMILIAR);
alter table if exists RECEITAS add constraint FK1x94o3b4a8kfwaie3924aj87m foreign key (NOTA_FISCAL_VINCULADA) references NOTA_FISCAL (NOTA_ID);
alter table if exists RECORRENCIAS add constraint FKpsrlp4q4wx8ig7b2if0co65ou foreign key (ID_GRUPO_FAMILIAR) references GRUPO_FAMILIAR (ID_GRUPO_FAMILIAR);
alter table if exists RECORRENCIAS add constraint FK1sw4mimku8bfrutcnucccjgr6 foreign key (ID_LANCAMENTO_ORIGEM) references LANCAMENTO (ID_LANCAMENTO);
alter table if exists SESSAO_ACESSO add constraint FKai9jk8yajeht3r8ddlxj01fb5 foreign key (ID_USUARIO) references USUARIO (ID_USUARIO);
alter table if exists TOKEN_RECUPERACAO_SENHA add constraint FKli6mlx8xyorekmp5torkgq3q5 foreign key (ID_USUARIO) references USUARIO (ID_USUARIO);
alter table if exists TRANSFERENCIAS add constraint FK77ic2kcaxxxhghqij6yqbk3i2 foreign key (ID_CONTA_DESTINO) references CONTAS (ID_CONTA);
alter table if exists TRANSFERENCIAS add constraint FKhanfpgt13dhfrqt63421w0fvr foreign key (ID_CONTA_ORIGEM) references CONTAS (ID_CONTA);
alter table if exists TRANSFERENCIAS add constraint FKe240jyvahkg6wxawy00ihmuxa foreign key (ID_GRUPO_FAMILIAR) references GRUPO_FAMILIAR (ID_GRUPO_FAMILIAR);
alter table if exists TRANSFERENCIAS add constraint FKhof46108a4phhg31sqofq8meh foreign key (ID_USUARIO_CRIADOR) references USUARIO (ID_USUARIO);
alter table if exists USUARIO add constraint FKg11jdkkm7d84g41d8wrnybvma foreign key (ID_GRUPO_FAMILIAR) references GRUPO_FAMILIAR (ID_GRUPO_FAMILIAR);
alter table if exists USUARIO add constraint FKt92l11wohlbimqy0tx854r75i foreign key (ID_PERFIL) references PERFIL_ACESSO (id);

-- Índices de isolamento por grupo familiar (mesmos de database/isolamento/01_preparar.sql)
create index ix_receitas_grupo_conta_fitid on RECEITAS (ID_GRUPO_FAMILIAR, ID_CONTA, TRANSACAO_FITID);
create index ix_despesas_grupo_conta_fitid on DESPESAS (ID_GRUPO_FAMILIAR, ID_CONTA, TRANSACAO_FITID);
create index ix_livro_arquivo on LIVRO_MOVIMENTACAO (ID_GRUPO_FAMILIAR, ID_ARQUIVO_OFX);
