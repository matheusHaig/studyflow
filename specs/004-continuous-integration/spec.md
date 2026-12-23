# SF-004 — Automatizar builds e testes

**Estado** — Aprovado.

**Aprovação humana** — Responsável pelo projeto, em 23/12/2026, ao aprovar o plano e solicitar a implementação nesta conversa.

## Objetivo

Dar à pessoa desenvolvedora resultados de build e teste antes de integrar mudanças à branch principal. Ao revisar um pull request, ela consegue identificar qual verificação falhou e reproduzi-la localmente.

O backlog classifica a SF-004 como tarefa técnica. Esta especificação técnica reúne o comportamento esperado e os critérios verificáveis para aprovação humana antes da implementação.

Referência de escopo no backlog local `docs/product-backlog.md`, item SF-004.

[ADR 001](../../docs/adr/001-definicao-da-stack.md) · [Constitution](../../docs/constitution.md) · [Visão do produto](../../docs/product-vision.md) · [Escopo do MVP](../../docs/mvp-scope.md)

## Dependências

| Entrega | O que o CI reutiliza |
|---|---|
| [SF-001 — Backend](../001-backend-foundation/plan.md) | Java 21, Maven Wrapper e teste de inicialização no build padrão. |
| [SF-002 — Frontend](../002-frontend-foundation/plan.md) | Angular, Node.js 24.14.0 e npm 11.9.0 documentados, `package-lock.json` e scripts de teste e build. |
| [SF-003 — Persistência local](../003-local-persistence/plan.md) | PostgreSQL 18.7, teste `LocalPersistenceIT` e procedimento local com banco isolado. |

As três entregas constam no histórico local da `master`. A execução hospedada depende de GitHub Actions habilitado e de acesso do ambiente de CI às dependências de build e à imagem de teste. Os comandos de referência constam no [README](../../README.md).

## Comportamento proposto

- Executar dois jobs independentes em pull requests abertos ou reabertos com destino à `master` e a cada novo commit nesses PRs. Mostrar um check de frontend e um de backend, com a integração PostgreSQL identificada no log do backend.
- No frontend, instalar pelo lockfile com `npm ci`, executar `npm test -- --watch=false` e gerar o build com `npm run build`. No backend, executar `clean verify` pelo Maven Wrapper com Java 21 para rodar a suíte padrão e gerar o JAR.
- Executar `LocalPersistenceIT` explicitamente em cada execução do CI contemplada nesta proposta, em PostgreSQL descartável, pronto e sem histórico Flyway. O build padrão do backend continua executável sem banco. A integração exercita conexão, aplicação e validação da migração de teste nas duas inicializações do contexto. Usar configuração exclusiva do banco de teste, sem depender de credenciais de desenvolvimento ou produção.
- Publicar falhas no resultado da verificação correspondente no PR. Quando uma etapa falhar, a pessoa desenvolvedora consegue localizar seu diagnóstico na execução, com valores sensíveis fora dos logs e do repositório.
- Documentar os pré-requisitos e os comandos equivalentes para reproduzir as verificações localmente em Windows PowerShell e em shell compatível com Bash.
- Reutilizar cache de dependências, cancelar execuções obsoletas do mesmo PR e limitar o token do workflow à leitura do conteúdo do repositório.
- Proteger `master` com PR obrigatório, aprovação dos dois checks para a versão atualizada em relação à base, resolução das discussões de revisão, histórico linear e bloqueio de force push e exclusão. Aplicar as regras a todos os atores, com zero aprovações formais exigidas. Manter o merge manual pelo responsável pelo projeto, com preferência por Squash and Merge.

## Critérios de aceitação

| ID | Resultado esperado | Verificação planejada |
|---|---|---|
| SF-004-CA-01 | PRs abertos ou reabertos com destino à `master` e novos commits nesses PRs disparam as verificações previstas. | Conferir a configuração de eventos e observar as execuções originadas por abertura, atualização e reabertura de um PR de validação. |
| SF-004-CA-02 | O frontend instala pelo lockfile, roda os testes em execução única e gera o build. O backend executa os testes padrão e gera o JAR com Java 21. | Conferir as etapas e resultados em uma execução hospedada bem-sucedida. Repetir os comandos documentados em checkout limpo e conferir os resultados de teste e a saída dos builds. |
| SF-004-CA-03 | `LocalPersistenceIT` roda em PostgreSQL limpo e isolado, verifica as migrações de teste e passa também em nova execução do CI. O build padrão do backend roda sem PostgreSQL. | Conferir o teste e seu resultado em duas execuções hospedadas e a configuração de isolamento do banco. Rodar o build padrão sem serviço de banco e reproduzir a integração local com Compose em um banco novo. |
| SF-004-CA-04 | Uma falha em build ou teste aparece como falha no PR e permite localizar a etapa e o diagnóstico. Os logs e arquivos da entrega preservam os valores sensíveis. | Conferir como falhas são propagadas e observar uma falha controlada em PR de validação, seguida por execução bem-sucedida. Revisar a configuração e os logs da execução hospedada. |
| SF-004-CA-05 | O README permite reproduzir localmente as verificações do CI com as versões e os comandos documentados. | Seguir o README em checkout limpo. Registrar plataforma, versões, comandos e resultados. Comparar os passos documentados para cada shell com o fluxo hospedado. |
| SF-004-CA-06 | Os jobs são independentes, reaproveitam dependências em execuções compatíveis e usam token somente de leitura do conteúdo. Um commit novo cancela uma execução ainda em andamento do mesmo PR. | Conferir a configuração e os logs de duas execuções com os mesmos manifestos, uma falha isolada em um job, e o cancelamento com dois commits sucessivos enquanto a primeira execução ainda estiver em andamento. |
| SF-004-CA-07 | A `master` exige PR, os dois checks do Actions em modo estrito e resolução das discussões de revisão, com zero aprovações formais exigidas. | Conferir a regra ativa e observar em PRs autorizados o bloqueio por check com falha ou pendente, branch desatualizada e discussão aberta. Observar a liberação com ambos os checks verdes, branch atualizada e discussões resolvidas, sem votos de aprovação. |
| SF-004-CA-08 | A `master` tem histórico linear, bloqueia force push e exclusão e aplica as regras sem bypass. O squash está disponível. | Conferir a regra ativa, a lista de bypass vazia e os métodos disponíveis no PR. Após um merge autorizado via squash, conferir o commit resultante. |
| SF-004-CA-09 | O responsável controla a autorização de merge e o merge automático permanece desativado. | Conferir a configuração de auto-merge, os acessos de escrita e integrações com escrita aplicáveis. Registrar a autorização do responsável para qualquer merge usado como evidência. |

As verificações de aceitação estão pendentes. A inspeção local confirma os comandos e o teste existentes. A consulta remota de leitura e o plano de validação estão registrados no [plano técnico](plan.md).

## Decisões adotadas

1. **Integração com PostgreSQL.** `LocalPersistenceIT` roda no job de backend em todo PR para `master`, inclusive em mudanças só de frontend ou documentação.
2. **Gatilhos.** O workflow roda em eventos de PR para `master`. Uma execução adicional a cada `push` na branch principal fica fora desta entrega.

## Fora de escopo

Deploy e publicação de artefatos, novas suítes de teste, metas de cobertura, auditoria de dependências e mudanças nas migrações da aplicação.
