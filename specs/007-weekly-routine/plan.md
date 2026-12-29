# Plano da SF-007 — Rotina semanal recorrente

**Estado** — Aprovado.

**Aprovação humana** — Responsável pelo projeto em 28/12/2026, com autorização para T01 a T04 e D01 revisada.

## Condições para executar

A especificação e D01 foram aprovadas. Usar o catálogo e a sessão da SF-006 e da SF-005. A verificação de preservação do histórico será executada com a SF-008. [Spec](spec.md) · [Catálogo](../006-subject-catalog/spec.md)

## Contrato técnico de T01

- GET e PUT em `/api/routine` retornam a versão e a lista de blocos da conta da sessão. Cada bloco tem subjectId, day (segunda 1 a domingo 7), start e end em minutos desde meia-noite. Intervalos adjacentes são permitidos. A navegação muda as datas da grade localmente.
- PUT recebe a distribuição inteira e a versão lida. Uma transação verifica a versão e substitui os blocos. A API recusa versão desatualizada com 409, dados inválidos ou matéria indisponível com 400 e falha de armazenamento com 503. A tela distingue carregamento, semana vazia, falha de consulta, conflito com recarga e falha ao salvar.
- Reusar navegação privada, serviços de catálogo e formulários reativos do Angular 21. Conferir o Design System e o wireframe semanal antes de fechar a interface. A leitura de matérias ocultas fica condicionada às regras da SF-012.

## Tarefas

| ID | Entrega | Depende de | Critérios |
| --- | --- | --- | --- |
| SF-007-T01 | Fechar contrato de leitura e gravação, valores dos dias, estados da interface e regra de conflito. | Aprovação e D01 | CA-01 a CA-04 |
| SF-007-T02 | Criar migração, mapeamento e API com escopo da conta, seleção de matérias acessíveis e gravação transacional. | T01, SF-006 | CA-01 a CA-04 |
| SF-007-T03 | Integrar visão semanal e edição à API, incluindo ausência de rotina, carregamento e falhas. | T01, T02 para integração | CA-01 a CA-04 |
| SF-007-T04 | Executar verificações de banco, API e interface e registrar evidências. Vincular a verificação do histórico à SF-008. | T02, T03, SF-008 para CA-05 | CA-01 a CA-05 |

## Verificações por critério

| Critério | Verificação prevista |
| --- | --- |
| SF-007-CA-01 | No Playwright, abrir a semana em conta nova, associar matérias global e própria ao mesmo dia e verificar após recarregar e iniciar nova sessão. |
| SF-007-CA-02 | Alterar e remover associações. Consultar novamente a semana com data de teste na semana seguinte e comparar com a última distribuição salva. |
| SF-007-CA-03 | Exercitar na API e na interface dias vazios, repetições no mesmo dia e entre dias e ordenação segundo D01. |
| SF-007-CA-04 | Em integração com duas contas, conferir isolamento, sessão inválida e matéria inacessível. Induzir falha após iniciar a gravação e comparar com a semana anterior. Em Vitest, conferir mensagem e estado mantido após a recusa. |
| SF-007-CA-05 | Executar SF-008-CA-02 com histórico já salvo e repetir no fluxo integrado da SF-013. |

## Evidências locais de T01 a T04 — 28/12/2026

Branch `sf-007-weekly-routine`. A [migração V4](../../backend/src/main/resources/db/migration/V4__weekly_routine.sql) separa a versão da rotina e seus blocos. O repositório usa o JdbcTemplate já disponível para atualizar a versão condicionalmente e gravar apenas matérias acessíveis na mesma transação. A [interface](../../frontend/src/app/routine/planner.html) oferece grade no desktop e lista por dia em largura reduzida. Um término às 00h representa o limite final do dia e aparece como 24h na grade.

| Critério | Resultado local |
| --- | --- |
| CA-01 | Playwright salvou matérias global e própria no mesmo dia e conferiu a recarga. RoutineIT confirmou a consulta em nova sessão da conta. |
| CA-02 | Playwright navegou para outra semana, editou o dia, voltou a hoje, removeu o bloco e conferiu a recarga. |
| CA-03 | RoutineIT cobriu repetição, ordenação, adjacência, sobreposição, limites, intervalos invertidos e semana vazia. Playwright verificou sobreposição e adjacência no formulário. |
| CA-04 | RoutineIT verificou sessão, CSRF, versão desatualizada e reversão de gravação parcial ao rejeitar matéria de outra conta. Vitest simulou 409 e 503 e confirmou a preservação da grade. |
| CA-05 | Pendente até SF-008-CA-02 e nova verificação na SF-013. |

No Windows, o build Angular passou e `npm.cmd test -- --watch=false` executou 12 testes com sucesso. O Maven Wrapper com `clean verify` executou 8 testes. A seleção `-Dtest=RoutineIT,CatalogMigrationIT,CatalogIT,AccountBrowserIT,AccountAccessIT,AccountTransportIT` passou nos 20 testes com PostgreSQL 18.7 descartável e Chrome instalado via STUDYFLOW_CHROMIUM_PATH. O axe encontrou zero violações na consulta do planejador a 1440 e 375 px após correção dos nomes acessíveis. A execução hospedada do CI está pendente. [Testes HTTP](../../backend/src/test/java/br/com/studyflow/account/RoutineIT.java) · [Vitest](../../frontend/src/app/routine/planner.spec.ts) · [Playwright](../../frontend/e2e/planner.ts)

## Revisão do planejador — 29/12/2026

| Tarefa | Critério | Verificação |
| --- | --- | --- |
| SF-007-T05 — Dimensionar a semana pela área disponível e paginar a agenda compacta | SF-007-CA-06 | Playwright mede largura e altura da página e da grade em 1440 × 812, 1366 × 768, 1280 × 600, 375 × 812 e 320 × 568. |
| SF-007-T06 — Escolher e gravar cor por matéria e conta | SF-007-CA-07 | Playwright troca a cor e compara dois blocos da matéria e um de outra matéria após recarregar. RoutineIT cobre isolamento, valores inválidos e gravação de clientes que omitem cores. |

A [migração V5](../../backend/src/main/resources/db/migration/V5__routine_subject_color.sql) guarda preferências por conta e matéria. O PUT aceita alterações parciais no campo opcional `colors` dentro da mesma transação da rotina. A interface oferece seis cores e usa roxo quando ainda não há preferência.

Verificação local de T05 e T06 concluída. Passaram o build Angular, 12 testes Vitest e 11 testes de integração com PostgreSQL 18.7 e Chrome (RoutineIT, CatalogMigrationIT, CatalogIT e AccountBrowserIT). A jornada confirmou também a paginação em 375 × 440 e zero violações do axe na consulta em 1440 e 375 px.
