# SF-004 — Plano técnico de CI e proteção da branch principal

**Estado** — Aprovado.

**Aprovação humana** — Responsável pelo projeto, em 23/12/2026, nesta conversa.

Este plano detalha a [especificação técnica](spec.md). A publicação do workflow para validação, a ativação do ruleset e cada merge dependem da autorização do responsável para a respectiva ação.

## Viabilidade no repositório atual

A consulta de leitura à API do GitHub confirmou que `matheusHaig/studyflow` é público, a branch padrão é `master` e a conta conectada tem acesso administrativo. A lista de colaboradores retornou apenas o responsável como administrador. A branch está sem proteção clássica e sem rulesets. O Actions está habilitado, sem workflows cadastrados, com permissões padrão de leitura e sem autorização para aprovar PRs. Squash, rebase e merge commit estão habilitados nas opções gerais. Auto-merge está desativado.

Um ruleset de branch no próprio repositório suporta as regras solicitadas em repositórios públicos. O alvo será apenas `refs/heads/master`, nome atual da branch principal. A linearidade se aplica às novas atualizações da branch. O histórico existente contém merge commits e será preservado. [Disponibilidade e administração de rulesets](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-rulesets/about-rulesets) · [Regras disponíveis](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-rulesets/available-rules-for-rulesets)

## Workflow proposto

Criar `.github/workflows/ci.yml` com dois jobs independentes em runners Ubuntu hospedados pelo GitHub. Manter nomes de checks únicos e estáveis, propostos como `CI Backend` e `CI Frontend`. Usar `pull_request` para abertura, reabertura e atualização de PRs destinados a `master`. Executar os dois jobs para qualquer mudança no PR, incluindo documentação, para que os checks obrigatórios sejam publicados em todos os casos. Agrupar a concorrência pelo workflow e número do PR e cancelar a execução anterior quando entrar um commit mais novo no mesmo PR. [Concorrência no Actions](https://docs.github.com/en/actions/how-tos/write-workflows/choose-when-workflows-run/control-workflow-concurrency) · [Checks obrigatórios](https://docs.github.com/en/pull-requests/how-tos/merge-and-close-pull-requests/troubleshooting-required-status-checks)

| Job | Ambiente e etapas | Cache |
|---|---|---|
| `CI Backend` | Java 21. Em `backend/`, executar `./mvnw -B clean verify` e, em etapa separada, `./mvnw -B test -Dtest=LocalPersistenceIT`. Usar `postgres:18.7-trixie` como serviço descartável do job, com checagem de prontidão e configuração de conexão fornecida apenas ao teste de integração. | Cache Maven do `setup-java`, baseado em `backend/pom.xml`. |
| `CI Frontend` | Node.js 24.14.0 e npm 11.9.0 conforme o README. Em `frontend/`, executar `npm ci`, `npm test -- --watch=false` e `npm run build` com os scripts do projeto. | Cache de downloads npm do `setup-node`, baseado em `frontend/package-lock.json`. |

O teste de PostgreSQL entra no check obrigatório do backend, junto com o build e a suíte padrão. Com isso, `LocalPersistenceIT` roda em todo PR e uma falha de persistência impede o merge. O serviço nasce vazio a cada job. Localmente, o teste continua reproduzível com o Compose já documentado, e o build padrão continua executável sem PostgreSQL. Os caches guardam dependências e o mesmo fluxo deve passar quando o cache estiver vazio. [Serviços do Actions](https://docs.github.com/en/actions/tutorials/use-containerized-services/use-docker-service-containers) · [Cache Maven](https://github.com/actions/setup-java#caching-packages-dependencies) · [Cache npm](https://github.com/actions/setup-node#caching-global-packages-data)

Declarar `permissions: contents: read` no workflow e desabilitar a persistência das credenciais do checkout. Usar apenas as ações oficiais de checkout e preparação de Java e Node, fixadas por SHA com referência à versão correspondente. O banco recebe somente valores descartáveis de teste. PRs de forks seguem a política de execução do repositório e usam o mesmo evento `pull_request`. [Uso seguro do GitHub Actions](https://docs.github.com/en/actions/reference/security/secure-use)

## Proteção e autorização de merge

| Regra | Configuração proposta |
|---|---|
| Alvo, PR e discussões | Ativar um ruleset para `master`. Exigir PR e resolução das discussões de revisão. Configurar zero aprovações e desativar a exigência de aprovação do último push. |
| Checks e branch atualizada | Exigir `CI Backend` e `CI Frontend` em modo estrito, com GitHub Actions como origem esperada. Confirmar no primeiro PR os nomes efetivamente publicados antes de configurar o ruleset. |
| Histórico e método | Exigir histórico linear. Usar Squash and Merge como método preferencial e manter rebase disponível. A linearidade impede merge commits em `master`. |
| Integridade da branch | Bloquear force push e exclusão. Manter lista de bypass vazia, inclusive para administradores e aplicações. |
| Controle do responsável | Manter auto-merge desativado. O responsável autoriza expressamente cada merge manual. Registrar a autorização em qualquer merge de validação. |

Com zero votos exigidos, a autorização do responsável é uma etapa operacional. O GitHub só ofereceria esse controle por identidade a partir das permissões de escrita e das regras aplicáveis. A consulta retornou apenas o responsável como colaborador humano. Antes de ativar a proteção, confirmar também integrações e chaves com permissão de escrita. O acesso administrativo conserva a capacidade de editar o ruleset. [Regras de PR, discussão e checks](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-rulesets/available-rules-for-rulesets) · [Permissões de merge](https://docs.github.com/en/pull-requests/reference/pull-request-merges) · [Auto-merge](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/configuring-pull-request-merges/managing-auto-merge-for-pull-requests-in-your-repository)

## Tarefas após aprovação

| ID | Tarefa e resultado | Critérios |
|---|---|---|
| SF-004-T01 | Em branch própria, preservar as mudanças locais existentes e criar o workflow de dois jobs com cache, permissões mínimas e cancelamento. Conferir as versões efetivamente resolvidas no runner. | CA-01, CA-02, CA-03, CA-06 |
| SF-004-T02 | Atualizar o README com os checks, a reprodução local em PowerShell e Bash, o banco isolado e o procedimento de merge. Executar os comandos aplicáveis em checkout limpo e registrar ambiente e resultados. | CA-02, CA-03, CA-05 |
| SF-004-T03 | Após autorização de publicação, validar o próprio PR da SF-004 e registrar a primeira execução hospedada verde dos dois checks antes de torná-los obrigatórios. Exercitar ausência e reaproveitamento de cache, falha controlada, independência dos jobs e cancelamento. Remover a condição de falha do PR antes da entrega. | CA-01 a CA-04, CA-06 |
| SF-004-T04 | Conferir acessos de escrita e registrar a configuração anterior. Após autorização para alteração remota, ativar o ruleset com os nomes e a origem verificados. Ler a regra efetiva em `master` para confirmar alvo e aplicação. | CA-07, CA-08, CA-09 |
| SF-004-T05 | Verificar os bloqueios de merge em PRs autorizados, registrar as evidências e obter autorização específica para eventual merge de validação via squash. Registrar critérios pendentes quando dependerem de uma atualização autorizada da base ou de um merge real. | CA-07, CA-08, CA-09 |

## Verificações e evidências esperadas

Os identificadores `CA-NN` correspondem a `SF-004-CA-NN` na [especificação](spec.md).

| Critérios | Evidência a registrar |
|---|---|
| CA-01, CA-02 | Execuções no PR por abertura, novo commit e reabertura. Logs das versões, testes e builds dos dois jobs. Confirmação da saída do build local. |
| CA-03 | Duas execuções do teste de integração com um serviço novo por execução. Relatório do Maven e reprodução local com Compose isolado. Resultado local de `clean verify` sem banco. |
| CA-04, CA-06 | Uma falha controlada em um job enquanto o outro conclui. Diagnóstico visível no PR, recuperação após correção, dois commits sucessivos com cancelamento da execução obsoleta, restauração dos caches e permissões efetivas do token limitadas a `contents: read`, além do acesso básico a metadados do GitHub. |
| CA-05 | Comandos, pré-requisitos e resultados da reprodução em checkout limpo. Registrar os shells exercitados e quais passos receberam somente revisão documental. |
| CA-07 | Com a regra ativa, observar bloqueio por check pendente ou falho, por discussão de revisão aberta e por base desatualizada. Resolver a discussão e atualizar a branch do PR após uma mudança autorizada em `master`. Confirmar que o merge se torna elegível quando os dois checks passam, com zero aprovações. |
| CA-08, CA-09 | Conferir no ruleset ativo bloqueio de force push e exclusão, linearidade e bypass vazio. Confirmar que Squash and Merge está disponível, que auto-merge está desativado e que os acessos estão de acordo com a política. Em um merge autorizado, registrar a autorização e conferir um único commit de um pai. Validar as proteções destrutivas por inspeção da regra ativa. |

## Evidências da implementação — 23/12/2026

- **CA-02, CA-03 e CA-05.** Em cópia limpa do código no Windows, `clean verify` passou em PowerShell e Git Bash com Java 21.0.13.1, Maven 3.10.3, um teste e geração do JAR. `LocalPersistenceIT` passou no PowerShell com PostgreSQL 18.7 descartável, aplicou a migração de teste e validou o histórico na segunda inicialização. O volume de teste foi removido. `npm ci` com cache local, os dois testes e o build de produção passaram nos dois shells com Node.js 24.14.0 e npm 11.9.0. A reprodução local com Git Bash usou Windows. O runner hospedado verifica a execução nativa em Linux. [CI inicial do PR](https://github.com/matheusHaig/studyflow/actions/runs/51411727657)
- **CA-01.** A abertura, a reabertura e os novos commits do PR dispararam o workflow. O histórico do PR também reúne as execuções usadas na validação de concorrência. [Execução de reabertura](https://github.com/matheusHaig/studyflow/actions/runs/51412720626) · [Checks do PR](https://github.com/matheusHaig/studyflow/pull/19/checks)
- **CA-04 e CA-06.** `actionlint` 1.7.12 aceitou o workflow. O primeiro CI hospedado executou os dois jobs, populou os caches e registrou permissões `Contents: read` e `Metadata: read`. Na execução seguinte, os caches Maven e npm foram recuperados. Uma configuração Angular inexistente provocou falha em `Build frontend` e manteve o PR bloqueado. O job independente de backend concluiu, incluindo a integração com PostgreSQL. A configuração de falha foi removida da versão final. [Execução com falha controlada](https://github.com/matheusHaig/studyflow/actions/runs/51412304386)
- **CA-07 a CA-09.** Após os dois checks verdes, foi ativado o ruleset `30353304` sobre `master`. A leitura da regra efetiva confirmou os checks de origem GitHub Actions em modo estrito, PR obrigatório, zero aprovações, discussões resolvidas, histórico linear, bloqueio de exclusão e force push e bypass vazio. Foi observado `BLOCKED` com check pendente, com a falha controlada e com uma discussão de validação aberta. Após resolver a discussão com os checks verdes, o estado voltou a `CLEAN`, sem votos de aprovação. Auto-merge está desativado, squash está disponível e a consulta não retornou chaves de deploy. A API não permitiu enumerar instalações de GitHub Apps pela credencial disponível. [PR de validação](https://github.com/matheusHaig/studyflow/pull/19) · [Ruleset da master](https://github.com/matheusHaig/studyflow/rules/30353304)

A verificação prática com base desatualizada e o commit de squash dependem de uma atualização da `master` e de merge autorizado. As regras de exclusão e force push foram verificadas por leitura da configuração ativa.
