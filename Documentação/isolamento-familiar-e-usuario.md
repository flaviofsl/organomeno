# Separação dos dados por grupo familiar e usuário

## Modelo adotado

Cada grupo familiar é uma unidade de isolamento. Os dados financeiros são compartilhados entre os usuários da mesma família conforme as permissões do perfil. O usuário da sessão determina a autoria, e credenciais, sessão e recuperação de senha continuam individuais. Autoria não significa privacidade: um lançamento criado por um membro pode ser consultado por outro membro autorizado da mesma família.

Esta implementação mantém a relação atual de um usuário com um único grupo. Não cria registros financeiros privados dentro da família nem participação em várias famílias. Essas duas funcionalidades exigem uma decisão adicional de produto e não devem ser simuladas apenas com um filtro visual no frontend.

## Diagnóstico do código anterior

| Área | Situação encontrada | Implementação |
| --- | --- | --- |
| Autenticação e perfis | Sessão opaca, RBAC e grupo já existentes | Reutilizados como fonte de identidade; sem confiar em grupo/autor do formulário |
| Grupos familiares | Serviço consultava/atualizava qualquer ID | Consultas e edição restritas ao grupo da sessão; listagem exposta apenas para o próprio grupo |
| Contas | Registros com grupo nulo visíveis para qualquer família | Consulta exige grupo explícito, inclusive por ID e edição |
| Categorias | Listagem global, criação sem grupo e manutenção sem escopo | Grupo atribuído na criação; pai, leitura, edição e exclusão dentro da família; bloqueio da hierarquia limitado ao grupo |
| Pessoas e dependências | Pessoas sem grupo; consultas globais | Coluna de grupo nas pessoas; responsável e dependente precisam pertencer à família |
| Entidades externas | Grupo informado pelo cliente e consulta por ID global | IDs e grupo validados pela sessão antes de leitura ou alteração |
| Receitas e despesas legadas | Tabelas sem grupo, listagens globais e operador informado pelo cliente | Coluna de grupo, filtros antes da paginação, busca por ID com grupo, autor definido na criação e preservado na edição |
| Vínculo com nota | `merge` de uma entidade montada a partir do corpo da requisição | Busca do registro e da nota dentro da família; alteração apenas do vínculo |
| Transferências | Listagem/manutenção globais; grupo e autor não preenchidos | Grupo e autor da sessão; contas de origem/destino e consultas por conta validados |
| Lançamentos e livro | Parte do isolamento existente; vínculos sem grupo ainda aceitos | Rejeição de contas/categorias sem grupo e uso do grupo da sessão nas consultas |
| Notas fiscais | Campos de grupo/importador existentes, mas sem preenchimento e filtro | Grupo e usuário na importação; consulta filtrada pela família |
| OFX | Listagem global e busca de receitas/despesas só por FITID | Escopo por grupo e conta; dados importados recebem grupo e autor; movimentações vinculadas explicitamente ao arquivo |

O livro de movimentação consultava também propriedades `receita` e `despesa` inexistentes na entidade. O novo vínculo `ID_ARQUIVO_OFX` permite recuperar as movimentações do arquivo sem esse erro e sem misturar importações.

## Regras da API

1. `AcessoAtual` recebe a identidade somente depois da validação da sessão pelo `RbacFilter`.
2. `EscopoDados` resolve registros pela combinação de ID e grupo. Um ID de outra família retorna 404, assim como um ID inexistente.
3. Permissões continuam sendo necessárias mesmo quando o registro pertence à família. Compartilhamento não concede permissão de escrita.
4. Criação de receitas/despesas ignora o ID de registro e o `idOperador` recebidos: grupo e operador vêm da sessão. Edição preserva autor e grupo.
5. Contas, categorias, membros, entidades e notas associados a dados financeiros precisam pertencer à mesma família.
6. Registros com grupo nulo ficam ocultos e não podem ser apropriados pela primeira pessoa que os consultar ou editar.
7. `GET /api/grupos-familiares` retorna somente o grupo atual. As rotas existentes foram preservadas.

Os dados de login continuam no modelo de usuário existente. `auth/me` usa o usuário autenticado; a administração de usuários permanece limitada ao grupo e às permissões de administração já existentes. As senhas não são retornadas nos DTOs.

## Banco de dados e implantação

Arquivos em `backend-java/database/isolamento/`:

- `01_preparar.sql`: adiciona as colunas de grupo em pessoas, receitas e despesas, o vínculo do livro com o arquivo OFX e índices de consulta. Não atribui registros a famílias.
- `02_auditar.sql`: identifica registros sem grupo, grupos inexistentes e relacionamentos entre famílias.
- `03_restringir.sql`: verifica novamente as pendências, torna o grupo obrigatório, adiciona FKs das novas colunas e FKs compostas para os relacionamentos nativos com tipos compatíveis. Executar uma única vez.

Os arquivos são para MariaDB, sobre o esquema das entidades atuais. Não foram executados no banco existente. O projeto ainda usa atualização automática do Hibernate; esses scripts não são carregados automaticamente. Para implantação controlada, aplicar a preparação antes de iniciar a nova versão e configurar `quarkus.hibernate-orm.database.generation=validate` no ambiente após concluir a migração.

Ordem de implantação:

1. Fazer backup e ensaiar o procedimento numa cópia do banco, conferindo `SHOW CREATE TABLE` e os tipos das chaves.
2. Parar as escritas e executar `01_preparar.sql`.
3. Inventariar os registros sem família. Usar uma planilha/tabela de conciliação com tabela, ID, grupo atribuído, evidência e responsável pela revisão.
4. Atribuir família somente quando houver evidência. Uma conta vinculada a um responsável pode fornecer a família; uma receita/despesa pode usar sua conta se a família da conta, da categoria, do operador e da nota forem compatíveis. Havendo conflito, revisar manualmente.
5. Categorias usadas por mais de uma família devem ser duplicadas por grupo e suas referências remapeadas. Não atribuir uma categoria compartilhada a uma família arbitrária. Aplicar o mesmo cuidado a pessoas e notas.
6. Reconciliar contas, categorias, pessoas, receitas/despesas, notas, transferências, membros, entidades e movimentações. Se a origem de um registro não puder ser comprovada, manter fora do conjunto ativo e preservar cópia para investigação.
7. Executar `02_auditar.sql` até todas as contagens serem zero; conferir também autoria obrigatória para novos registros e referências órfãs preexistentes. Não inventar autores históricos.
8. Executar `03_restringir.sql`, com o cliente configurado para parar no primeiro erro. DDL do MariaDB faz commit implícito; o arquivo não é atomicamente reversível. Em caso de falha, inspecionar quais alterações foram aplicadas antes de retomar.
9. Iniciar a aplicação e executar os testes funcionais com duas famílias e dois usuários na mesma família. Manter backup e a conciliação para rastreabilidade.

As colunas JPA de grupo anteriormente opcionais e as novas colunas legadas continuam aceitando nulo no mapeamento durante a transição. A API já exige grupo para novos dados; a obrigatoriedade física é aplicada no passo final. Isso evita que um simples início da aplicação tente converter dados antigos sem decisão sobre propriedade.

O vínculo de movimentações históricas com arquivo OFX não é deduzido apenas por FITID: esse identificador não é global. Até conciliar esse vínculo, detalhes de arquivos antigos podem não listar suas movimentações, embora os registros com grupo válido continuem no livro.

## Limites e próximos passos de esquema

Receitas e despesas ainda usam os campos escalares legados `idConta`, `idCategoria` e `idOperador` como `Integer`, enquanto as chaves das entidades atuais são `Long`. A API valida os vínculos, e a auditoria verifica conflitos existentes. A etapa final não cria FKs compostas desses campos com tipos incompatíveis. Para proteger também gravações SQL externas, migrar esses campos para `Long`/BIGINT e relacionamentos JPA, e então criar FKs compostas `(id_referencia, id_grupo_familiar)`; executar testes de compatibilidade dos DTOs e importação. Nenhuma consulta SQL externa deve ser considerada isolada apenas por usar o mesmo banco.

Para dados privados por usuário, acrescentar visibilidade explícita (`FAMILIA` ou `PRIVADO`) e proprietário obrigatório, com consulta `grupo = sessão AND (visibilidade = FAMILIA OR proprietário = usuário da sessão)`. Aplicar a mesma regra em contas, saldos, transferências, relatórios, exportações e importações; uma referência privada não pode vazar por um registro compartilhado. Definir se administradores da família podem acessar dados privados antes de implementar essa extensão.

Para múltiplas famílias por usuário, substituir a associação única por participação usuário–grupo, vincular perfil à participação e validar a família ativa na sessão. Um ID em header ou query não basta para autorizar troca de família.

## Verificação

`IsolamentoFamiliarTest` cobre leitura e alteração entre grupos, vínculos cruzados, filtros, autoria forjada e preservação do autor. `OfxIdempotenciaTest` cobre importações com FITID repetido e detalhes isolados. Os testes existentes de autenticação, RBAC, minha conta, autoria, responsáveis e livro continuam na suíte.

A suíte usa HTTP local e H2 em memória; ela não valida a sintaxe e o comportamento das migrações MariaDB. O ensaio dos três scripts numa cópia MariaDB continua sendo uma etapa necessária da implantação.

Resultado da suíte completa após as alterações: 51 testes encontrados, 50 aprovados, zero falhas/erros e um teste de navegador ignorado. Execução com Java 21 e `mvn -q test`, usando exclusivamente o perfil de testes com H2.
