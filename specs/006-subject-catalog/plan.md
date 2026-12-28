# Plano da SF-006 — Consultar e personalizar matérias e assuntos

**Estado** — Aprovado.

**Aprovação humana do plano** — Responsável pelo projeto, em 24/12/2026, por mensagem nesta conversa. Execução solicitada até T07.

## Escopo e condições para iniciar

Entregar consulta ao catálogo global e criação e edição de matérias e assuntos próprios no Angular, na API Spring Boot e no PostgreSQL. A SF-005 fornece a sessão e a identidade da conta. A SF-003 fornece o fluxo de migrações e a SF-004 fornece o CI. Exclusão e ocultação pertencem à SF-012. Seleção para rotina e criação durante o registro de questões pertencem à SF-007 e à SF-009. [Especificação da SF-006](spec.md) · [Especificação da SF-005](../005-account-access/spec.md) · [Product Backlog](../../docs/product-backlog.md#funcionalidades-de-negócio) · [ADR da stack](../../docs/adr/001-definicao-da-stack.md)

A especificação, a lista inicial e a regra de caracteres de SF-006-CA-07 foram aprovadas em 24/12/2026. Consultar a [lista de matérias e assuntos](spec.md#catálogo-inicial) e as [regras de nomes](spec.md#validar-nomes).

## Decisões técnicas propostas

### Persistência e concorrência

- Modelar matérias e assuntos em duas tabelas com IDs estáveis. Cada assunto referencia uma matéria, e itens privados referenciam a conta titular. Titular ausente identifica itens globais. O assunto privado tem titular próprio mesmo quando a matéria é global. A aplicação verifica que um assunto criado sob matéria privada tem a mesma conta titular da matéria. A edição preserva os IDs e os vínculos. Usar chaves estrangeiras sem exclusão em cascata de matérias para assuntos.
- Acrescentar migrações Flyway para o esquema e para a lista inicial aprovada. Separar a carga da lista do esquema para facilitar a conferência dos nomes e vínculos. Testar tanto banco limpo quanto atualização de um banco com as migrações da SF-005 aplicadas e contas existentes.
- Manter no Java uma regra de normalização que gere o nome para exibição e uma chave de comparação persistida. A chave ignora caixa e acentos e preserva a pontuação. Usar a mesma regra para conferir as chaves dos itens da carga inicial. A comparação da chave no banco deve ser determinística, independente das regras de ordenação do ambiente.
- Garantir unicidade com índices únicos parciais no PostgreSQL. Matérias globais usam a chave de comparação, e matérias privadas usam conta e chave. Assuntos globais usam matéria e chave, e assuntos privados usam conta, matéria e chave. Na escrita de um item privado, o serviço verifica também colisão com item global no mesmo contexto. As escritas da aplicação só atingem itens privados, e a lista global é carregada antes de atendê-las. Essa condição permite que os índices resolvam a concorrência entre escritas privadas sem bloqueio adicional da conta. Uma expansão futura do catálogo global precisa avaliar colisões com nomes privados já existentes. [Índices parciais](https://www.postgresql.org/docs/18/indexes-partial.html) · [Verificações de unicidade sob concorrência](https://www.postgresql.org/docs/18/index-unique-checks.html)

### API e autorização

- Organizar o catálogo como módulo no monólito, com DTOs HTTP, serviço de negócio transacional e repositórios JPA. Propor `GET` e `POST /api/catalog/subjects` para matérias e `GET` e `POST /api/catalog/subjects/{subjectId}/topics` para assuntos. Usar `PATCH` para alterar somente o nome nos caminhos do item. Os DTOs de resposta incluem o ID, o nome e a informação necessária para a interface distinguir itens globais e próprios.
- Liberar na cadeia existente do Spring Security apenas os métodos e caminhos do catálogo que exigem autenticação. Compartilhar o identificador da conta a partir do principal já autenticado, com a menor alteração necessária no módulo de conta. Filtrar consultas por itens globais ou pelo titular autenticado e restringir escritas aos itens do titular. Recusar campos de transferência de matéria ou titularidade nos DTOs de escrita. O ID da matéria na criação vem do caminho e sua visibilidade é verificada pelo serviço antes de gravar.
- Manter CSRF nas escritas e a comunicação Angular/API na mesma origem. Tratar sessão ausente ou expirada conforme o contrato da SF-005. Retornar a mesma resposta de recurso indisponível para IDs inexistentes ou privados de outra conta. Distinguir nome inválido, nome em uso e indisponibilidade da gravação. Traduzir violações dos índices de nome em conflito após a transação falhar.
- Integrar a atividade explícita do catálogo à regra de sessão da SF-005. O filtro reconhece atividade nas rotas do catálogo e na consulta de sessão com o cabeçalho previsto. A integração deve contar navegação e ações iniciadas pelo estudante, preservando a expiração por inatividade e o limite absoluto, sem renovar a sessão por requisições em segundo plano. [Filtro de sessão](../../backend/src/main/java/br/com/studyflow/account/SessionLifetimeFilter.java) · [Contrato da SF-005](../005-account-access/spec.md#entrada-e-sessão)

### T01 — Contrato HTTP do catálogo

| Método e caminho | Sucesso | Resultado |
| --- | --- | --- |
| `GET /api/catalog/subjects` | 200 | Lista de matérias globais e próprias |
| `GET /api/catalog/subjects/{subjectId}/topics` | 200 | Assuntos visíveis da matéria, inclusive lista vazia |
| `POST /api/catalog/subjects` | 201 | Matéria própria criada |
| `POST /api/catalog/subjects/{subjectId}/topics` | 201 | Assunto próprio criado na matéria global ou própria indicada |
| `PATCH /api/catalog/subjects/{subjectId}` | 200 | Matéria própria renomeada |
| `PATCH /api/catalog/subjects/{subjectId}/topics/{topicId}` | 200 | Assunto próprio renomeado na matéria original |

POST e PATCH aceitam somente o campo textual `name`. Cada resposta de item traz `id`, `name` e `global`. Por exemplo, a entrada `{"name":"  Química   2 (A/B)  "}` pode resultar em `{"id":15,"name":"Química 2 (A/B)","global":false}`. As listas são arrays desses itens. A interface oferece edição quando `global` for falso. A API obtém o titular da sessão e a matéria do caminho.

Usar os cookies da SF-005 na mesma origem. Obter o token em `GET /api/auth/csrf` e enviar `X-XSRF-TOKEN` em POST e PATCH. Marcar consultas e gravações iniciadas pelo estudante com `X-StudyFlow-Activity: user`. Omitir a marca em requisições automáticas. A sessão inválida retorna 401 e a proteção CSRF pode recusar uma escrita antes da autenticação com 403.

| Erro da aplicação | Resposta JSON | Tratamento na interface |
| --- | --- | --- |
| 400 | `{"code":"invalid_input"}` | Conferir formato e campos enviados |
| 400 | `{"code":"invalid_name"}` | Indicar as regras de nome junto ao campo |
| 404 | `{"code":"item_unavailable"}` | Informar que o recurso está indisponível. Inclui item inexistente, alheio, assunto fora da matéria e edição de item global |
| 409 | `{"code":"name_in_use"}` | Indicar duplicidade junto ao campo |
| 503 | `{"code":"temporarily_unavailable"}` | Distinguir falha de consulta de falha ao salvar |

### Interface

- Adicionar uma rota privada do catálogo, acessível a partir da área autenticada. Reusar o guard da SF-005, `HttpClient`, os formulários reativos e os componentes de ação existentes no Angular 21.2. Consultar o Design System e as referências pertinentes antes de criar a interface. [Configuração Angular](../../frontend/src/app/app.config.ts) · [Design System](../../docs/design/design-system.md)
- Exibir as matérias e os assuntos da matéria selecionada e oferecer os formulários autorizados pelo contexto. Indicar carregamento, lista vazia e falhas de consulta ou gravação. Atualizar a lista após confirmação da API e evitar envios repetidos enquanto houver uma gravação em curso. Ao perder a sessão, retornar à entrada sem exibir dados da conta anterior.

## Tarefas após aprovação

Para concluir a SF-006, o estudante precisa conseguir abrir o catálogo pela área autenticada e consultar, criar e renomear os itens permitidos na interface Angular conectada à API e ao PostgreSQL.

| Tarefa | Área | Entrega | Depende de | Critérios |
| --- | --- | --- | --- | --- |
| T01 | Frontend e backend | Consolidar o contrato HTTP, os exemplos de nomes e a relação aprovada de matérias e assuntos. Registrar as respostas de sucesso e erro que a tela consome e os pontos de integração com sessão e CSRF. | Aprovações indicadas acima | CA-01 a CA-10 |
| T02 | Persistência | Criar o esquema, os mapeamentos JPA e a carga inicial com novas migrações Flyway. Validar chaves, vínculos, ausência de duplicatas e atualização a partir da base da SF-005. | T01 | CA-01, CA-03, CA-04, CA-05, CA-09 |
| T03 | Backend | Implementar consultas, criação e edição, com escopo de conta, normalização, verificação de colisão global e tratamento de conflitos concorrentes. Integrar as rotas à sessão e ao CSRF existentes. | T01, T02 | CA-01 a CA-10 |
| T04 | Frontend — Consulta | Adicionar o acesso ao catálogo na área autenticada e criar a rota privada. Ligar a tela à API para listar matérias globais e próprias e exibir os assuntos da matéria selecionada. Prever carregamento, matéria sem assuntos, falha de consulta e retorno à entrada quando a sessão expirar. | Contrato de T01. Integração com T03. | CA-01, CA-03, CA-05, CA-06, CA-08 |
| T05 | Frontend — Edição | Criar formulários para adicionar ou renomear matérias próprias e assuntos próprios, inclusive os vinculados a matérias globais. Exibir ações de edição apenas nos itens próprios. Associar erros aos campos, indicar envio em curso e atualizar a lista após confirmação da API. Usar o Design System para rótulos e foco. | T04. Integração com T03. | CA-02, CA-03, CA-04, CA-05, CA-07 a CA-10 |
| T06 | Frontend — Verificação | Usar Vitest para testar navegação, exibição de ações permitidas e feedback de validação, conflito, indisponibilidade e sessão expirada. Cobrir com Playwright a jornada de consulta, criação e renomeação, incluindo recarga da página, uso por teclado e verificação com axe nos estados principais. | T04, T05. Jornada Playwright com T03. | CA-01 a CA-10 |
| T07 | Integração e CI | Executar as verificações unitárias, HTTP e de migração e rodar a jornada do navegador contra a API real. Usar um banco descartável do catálogo no serviço PostgreSQL do CI, reusar o build Angular e o Chromium, reproduzir localmente e registrar evidências por critério. | T02, T03, T06 | CA-01 a CA-10 |

## Verificações por critério

Os IDs abaixo correspondem a `SF-006-CA-NN` na [especificação](spec.md#critérios-de-aceitação-e-verificações-previstas).

| Critério | Verificação e evidência esperada |
| --- | --- |
| CA-01 | Aplicar migrações em banco limpo e em banco com as migrações da SF-005 e uma conta existente. Comparar pela API os nomes, as quantidades e os vínculos de duas contas sem personalizações com a tabela aprovada da spec. Repetir a inicialização e confirmar que os IDs e os totais permanecem estáveis. Conferir a visualização inicial no navegador. |
| CA-02 | Criar e renomear uma matéria pela interface. Recarregar e verificar o nome salvo e a preservação do mesmo ID na API. |
| CA-03 | Criar pela interface um assunto próprio em matéria global e outro em matéria própria. Conferir as duas listas após recarregar. Pela API, tentar criar sem referência válida, com ID inexistente e sob matéria privada de outra conta. Conferir a recusa e a ausência de gravação. |
| CA-04 | Renomear um assunto pela interface. Recarregar e conferir identidade, titular e matéria na API. Tentar alterar o titular de matéria e assunto e transferir assunto para outra matéria visível. Conferir as recusas e o estado final do banco. |
| CA-05 | Usar duas sessões independentes com assuntos privados sob a mesma matéria global. Conferir na interface de cada conta a listagem e quais itens oferecem edição. Pela API, verificar as tentativas de consultar assuntos por meio de matéria privada alheia, editar itens globais ou alheios e fornecer a titularidade pelo cliente. Conferir que as respostas não revelam itens privados nem alteram o banco. |
| CA-06 | Abrir a rota e chamar a API sem sessão e com sessão expirada. Exercitar consulta e escrita em chamadas diretas e conferir ausência de dados privados e de gravação. Em sessão válida, confirmar a recusa de escrita sem CSRF. Com relógio controlado, verificar atividade iniciada pelo estudante, expiração sem interação mesmo com tráfego de fundo e expiração absoluta. |
| CA-07 | Usar testes unitários de normalização e integração HTTP na criação e na edição. Testar vazio, espaços, 1, 2, 100 e 101 caracteres, acentos, números, símbolos e pontuação conforme a regra aprovada. Conferir a apresentação após salvar e o feedback no formulário. |
| CA-08 | Testar na interface uma matéria sem assuntos, falha de leitura e falhas de criação e edição antes de concluir a gravação. Conferir mensagens distintas. Uma falha controlada no backend verifica o estado persistido. |
| CA-09 | Testar colisões globais e privadas por espaços, caixa e acentos, tanto para matérias quanto para assuntos. Confirmar que contas distintas podem repetir um nome privado e que matérias distintas podem ter um assunto de mesmo nome. Testar edição sem mudar a chave de comparação e enviar, pela API e em transações distintas, duas criações, duas edições e uma criação concorrente com uma edição. Conferir o conflito e os dados finais para matérias e assuntos. |
| CA-10 | Conferir os métodos disponíveis na API e as ações exibidas na interface. Verificar que tentativas de exclusão ou ocultação não alteram itens. A SF-012 verificará a preservação de registros já vinculados. |

Usar JUnit para regras e integração HTTP com Spring Security e PostgreSQL 18.7 real. Usar Vitest para os estados isolados da interface e Playwright com a API real para a jornada. Exercitar teclado, foco, rótulos, feedback, viewport estreita e axe nos estados principais. Manter `./mvnw -B clean verify` sem banco. Executar as suítes de integração por seleção explícita do Maven, `npm test -- --watch=false` e `npm run build`. Reexecutar a integração da SF-005 após alterar a cadeia de segurança ou o reconhecimento de atividade. Registrar comando, ambiente, resultado, relatório e critérios que ainda estiverem sem evidência. [CI existente](../../.github/workflows/ci.yml) · [Reprodução local](../../README.md#verificar-a-conta-e-a-jornada-angular-com-postgresql)

## Evidências de T01 a T03 — 24/12/2026

T01 a T03 concluídas localmente na branch `sf-006-subject-catalog`. O contrato acima descreve as seis rotas. A migração [V3](../../backend/src/main/resources/db/migration/V3__create_catalog.sql) cria o esquema e a [carga repetível](../../backend/src/main/resources/db/migration/R__seed_catalog.sql) insere os itens globais usando chaves de comparação para localizar matérias e evitar reinserções. A comparação do SQL com a tabela aprovada confirmou os nomes, as chaves e os vínculos das 14 matérias e dos 56 assuntos.

Os testes usaram Windows, JDK 21, Spring Boot 4.2.0 e PostgreSQL 18.7 em bancos descartáveis separados para catálogo, conta e persistência. As integrações HTTP reutilizam a infraestrutura da SF-005, com o provedor externo de senhas simulado. Os relatórios locais ficam em `backend/target/surefire-reports/`.

| Comando em `backend/` | Evidência |
| --- | --- |
| `.\mvnw.cmd -B -ntp -o clean verify` e repetição com `verify` | 8 testes passaram em cada execução. Os três testes de `CatalogNameTest` cobrem CA-07 e a comparação de CA-09, incluindo espaços, limites Unicode, controles e símbolos. |
| `.\mvnw.cmd -B -ntp -o test '-Dtest=CatalogIT,CatalogMigrationIT'` | 7 testes passaram. CA-01 inclui carga em banco novo, atualização da base V2 com conta existente, validação das chaves e nova execução do Flyway com IDs preservados. CA-02 a CA-06 cobrem criação, edição, vínculos, isolamento entre contas, sessão e CSRF pela API. CA-07 a CA-10 incluem validação, falha de gravação com reversão, disputas entre criações e edições, recusa de exclusão e ocultação. |
| `.\mvnw.cmd -B -ntp -o test '-Dtest=AccountAccessIT,AccountTransportIT,AccountBrowserIT'` | 11 testes passaram, incluindo regressão de sessão, TLS e jornada de autenticação no Chrome com o build Angular disponível. |
| `.\mvnw.cmd -B -ntp -o test '-Dtest=LocalPersistenceIT'` | 1 teste passou com a migração isolada da SF-003. |

## Evidências de T04 a T06 — 24/12/2026

A área autenticada dá acesso à rota privada `/materias`. A [tela Angular](../../frontend/src/app/catalog/catalog.html) usa a identidade do StudyFlow e adapta a navegação da referência Glassy Sidebar. A lista de matérias dá lugar a um seletor em telas menores. Os formulários compartilham o mesmo diálogo para criação e edição de nomes.

| Verificação local | Resultado e cobertura |
| --- | --- |
| `npm.cmd run build` em `frontend/` | Build de produção aprovado dentro dos orçamentos. A rota carrega o catálogo sob demanda. |
| `npm.cmd test -- --watch=false` em `frontend/` | 8 testes passaram. Os [quatro novos testes](../../frontend/src/app/catalog/catalog.spec.ts) cobrem consulta, troca de matéria com resposta pendente, edição condicionada à titularidade, expiração de sessão, limites inválidos, duplicidade, lista vazia e falhas de leitura e gravação (CA-03 e CA-05 a CA-09). |
| `.\mvnw.cmd -B -ntp -o test '-Dtest=AccountBrowserIT'` em `backend/` | A [jornada Playwright](../../frontend/e2e/catalog.ts) passou no Chrome com o build Angular, API Spring e PostgreSQL 18.7 descartável. Incluiu consulta ao catálogo inicial, criação de assunto em matéria global e própria, renomeação de ambos os tipos de item próprio, conflito de nome, persistência após recarga, teclado e retorno de foco (CA-01 a CA-05, CA-07 a CA-09). |

O axe registrou zero violações na consulta em 375 × 812 e 1366 × 900 e no diálogo de conflito no desktop. A inspeção da tela confirmou que as ações disponíveis se limitam à consulta, criação e edição (CA-10). A jornada do catálogo usou uma conta. A verificação com duas contas ocorreu na API em T03. A execução conjunta das suítes e a integração ao CI pertencem à T07.

## Evidências de T07 — 24/12/2026

O GitHub Actions usa um banco descartável por conjunto de suítes no mesmo serviço PostgreSQL. O banco do catálogo recebe `CatalogIT`, `CatalogMigrationIT` e `AccountBrowserIT`. O último reutiliza o build Angular e o Chromium para executar a jornada de autenticação e catálogo. O teste de navegador agora troca de conta para verificar que a segunda sessão consulta os itens globais, pode adicionar assuntos próprios e não vê a personalização da primeira conta. [Workflow](../../.github/workflows/ci.yml) · [Reprodução local](../../README.md#verificar-o-catálogo-e-a-jornada-no-navegador)

Validação local em Windows com Java 21, Node.js 24.14.0, npm 11.9.0, Chromium 161.0.8219.4 do Playwright e PostgreSQL 18.7 descartável. A execução hospedada será verificável no PR com o workflow atualizado.

| Verificação | Resultado |
| --- | --- |
| `npm ci` em instalação limpa, `npm test -- --watch=false` e `npm run build` | 8 testes passaram e o build de produção foi gerado. |
| `mvnw clean verify` | 8 testes passaram sem banco. |
| `mvnw test -Dtest=LocalPersistenceIT` | 1 teste passou no banco de persistência. |
| `mvnw test -Dtest=AccountAccessIT,AccountTransportIT` | 10 testes passaram no banco de conta. |
| `mvnw test -Dtest=CatalogIT,CatalogMigrationIT,AccountBrowserIT` | 8 testes passaram no banco do catálogo, incluindo a jornada Playwright e as verificações axe nos estados avaliados. |
| `actionlint .github/workflows/ci.yml` | O actionlint 1.7.12 validou o workflow. |

Os relatórios Maven e a saída do Playwright ficam em `backend/target/surefire-reports/`.

| Critério | Evidência local |
| --- | --- |
| CA-01 | Comparação do SQL com a lista aprovada confirmou os 70 nomes, chaves e vínculos. `CatalogIT` confirmou o catálogo compartilhado entre duas contas e `CatalogMigrationIT` conferiu a atualização da base V2 com uma conta existente e a estabilidade após reinicializar o Flyway. |
| CA-02 | Playwright criou e renomeou uma matéria e a reencontrou após recarregar. `CatalogIT` conferiu a preservação do identificador. |
| CA-03 | Playwright criou assuntos em matéria global e própria. `CatalogIT` verificou a associação correta e recusou vínculos com matérias inexistentes ou de outra conta. |
| CA-04 | Playwright renomeou um assunto e o reencontrou após recarregar. `CatalogIT` confirmou seu identificador e as recusas à transferência de matéria e à troca de titular. |
| CA-05 | Playwright consultou a matéria global com duas contas e conferiu a separação do conteúdo privado. `CatalogIT` confirmou as recusas de consulta e edição fora da conta e a proteção de itens globais. |
| CA-06 | Playwright verificou o redirecionamento da rota privada sem sessão. Vitest simulou sessão expirada. `CatalogIT` confirmou a recusa de consulta e escrita com sessão ausente ou expirada e a proteção CSRF. `AccountAccessIT` verificou os limites de sessão com relógio controlado. |
| CA-07 | `CatalogNameTest`, `CatalogIT` e Vitest cobriram normalização, validação e mensagens. Playwright confirmou a criação com espaços excedentes. |
| CA-08 | Playwright confirmou o estado vazio. Vitest distinguiu lista vazia de falhas de consulta e gravação. `CatalogIT` induziu falhas de gravação e confirmou a preservação dos dados. |
| CA-09 | Playwright confirmou a mensagem de duplicidade e a recuperação do formulário. `CatalogIT` verificou conflitos com itens globais e próprios, unicidade sob concorrência e nomes iguais em contas distintas. |
| CA-10 | Playwright confirmou a ausência de ações de exclusão ou ocultação. `CatalogIT` confirmou que tentativas diretas não alteram os itens. |
