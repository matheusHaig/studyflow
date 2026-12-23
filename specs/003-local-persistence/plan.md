# SF-003 — Preparar PostgreSQL e migrações locais

**Estado** — Aprovado.

**Aprovação do plano de implementação** — Responsável pelo projeto, em 23/12/2026, nesta conversa.

**Decisão sobre a primeira migração** — Aprovada pelo responsável pelo projeto em 23/12/2026 nesta conversa. A SF-003 terá uma migração mínima exclusiva do teste de integração. A primeira migração da aplicação será criada pelo primeiro módulo que precisar de esquema.

## Objetivo e dependências

Permitir que a pessoa desenvolvedora inicie um PostgreSQL local a partir de um checkout limpo e verifique a conexão do backend e a execução do Flyway em um banco reproduzível. Este plano técnico reúne escopo, critérios de aceitação e tarefas e é o artefato a ser aprovado antes da implementação.

A única dependência direta é a SF-001. O backend já dispõe de Java 21, Spring Boot 4.2.0, Maven Wrapper e um teste de inicialização sem serviços externos. A SF-003 é pré-requisito para a SF-004 (CI) e a SF-005 (conta e acesso). Para executar o ambiente local, a pessoa desenvolvedora precisa de Docker com Compose, JDK 21 e acesso à imagem e às dependências no primeiro uso quando não estiverem em cache.

[Product Backlog](../../docs/product-backlog.md) · [Plano e evidências da SF-001](../001-backend-foundation/plan.md) · [ADR 001](../../docs/adr/001-definicao-da-stack.md)

## Escopo

- Disponibilizar o PostgreSQL via Docker Compose com imagem de versão definida, dados em volume local e instruções para subir e parar o serviço. Restringir ao host local a porta do banco, caso seja publicada para o backend.
- Rodar o backend pelo Maven Wrapper com um perfil explícito de desenvolvimento para habilitar a conexão com PostgreSQL e o Flyway. Preparar Spring Data JPA e Hibernate para os primeiros módulos. Usar migrações versionadas para alterações de esquema e manter desativada a criação ou atualização automática do esquema pelo Hibernate.
- Usar configuração externa para as credenciais do Compose e do backend. Versionar apenas instruções e um modelo com nomes de variáveis e valores meramente ilustrativos. Arquivos com os valores reais ficam fora do Git.
- Preservar o teste de inicialização da SF-001 e o build padrão sem Docker ou PostgreSQL. Documentar uma verificação explícita de integração com PostgreSQL real para comprovar as migrações.
- Reservar a SF-003 à persistência local. Entidades, tabelas e dados iniciais de negócio pertencem aos módulos que os exigirem. CI, autenticação, provisionamento remoto e migração de bancos legados ficam fora do escopo desta entrega.

## Decisões técnicas propostas

- **Compose sobe apenas o PostgreSQL.** O backend roda no host com o Wrapper existente. Fixar a versão da imagem oficial, montar um volume nomeado no caminho documentado para essa versão e publicar a porta em `127.0.0.1`. A porta no host será configurável para executar a verificação isolada em paralelo. Uma checagem de prontidão por TCP indicará quando o banco está disponível. [Imagem oficial do PostgreSQL](https://hub.docker.com/_/postgres) · [Variáveis no Docker Compose](https://docs.docker.com/compose/how-tos/environment-variables/variable-interpolation/)
- **O perfil `local` ativa a persistência.** Adicionar o starter de JPA, o starter de Flyway, o driver JDBC e o módulo PostgreSQL do Flyway com as versões gerenciadas pelo Spring Boot onde disponíveis. O perfil local habilita a conexão e a execução automática do Flyway. A configuração padrão mantém o contexto web executável sem banco. O Hibernate usa `ddl-auto=none` para reservar as mudanças de esquema ao Flyway. [Perfis do Spring Boot](https://docs.spring.io/spring-boot/reference/features/profiles.html) · [Inicialização do banco e Flyway](https://docs.spring.io/spring-boot/how-to/data-initialization.html)
- **A configuração do banco fica fora do código.** Documentar um arquivo `.env` ignorado para o Compose e as variáveis `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD` no ambiente do processo Java. O modelo versionado terá apenas nomes e valores ilustrativos. A URL do banco de teste apontará para a porta exclusiva do projeto Compose de verificação. [Interpolação no Compose](https://docs.docker.com/compose/how-tos/environment-variables/variable-interpolation/) · [Projetos isolados no Compose](https://docs.docker.com/compose/how-tos/project-name/)
- **O teste usa o mesmo perfil local em um PostgreSQL isolado.** Reusar o Compose com outro nome de projeto, outro volume e outra porta. Executar `LocalPersistenceIT` sob demanda pelo Surefire existente, com `test -Dtest=LocalPersistenceIT`. A única substituição de comportamento no teste será apontar o Flyway para a migração mínima em `src/test/resources`. Isso exercita a integração de inicialização em PostgreSQL real com os recursos já previstos para a tarefa. [Seleção de testes no Surefire](https://maven.apache.org/surefire/maven-surefire-plugin/examples/single-test.html)

## Critérios de aceitação e verificações

| ID | Critério proposto | Verificação planejada |
|---|---|---|
| SF-003-CA-01 | A partir de um checkout limpo, as instruções permitem iniciar o PostgreSQL via Compose com uma versão definida. Os dados permanecem disponíveis após recriar o contêiner com o mesmo volume. | Validar a configuração com `docker compose config --quiet`, iniciar o banco com volume novo, conferir a prontidão e executar uma consulta. No projeto descartável de verificação, gravar um dado de teste, executar `down` sem `-v` e `up` e consultar o mesmo dado. Registrar a versão da imagem e a evidência da leitura antes e depois. |
| SF-003-CA-02 | Com o perfil local e configuração válida, o backend inicia e consulta o PostgreSQL. Com o banco indisponível, a inicialização nesse perfil falha com diagnóstico suficiente para identificar o problema de conexão. | Iniciar pelo comando documentado. Em `LocalPersistenceIT`, executar `SELECT 1` pelo `DataSource` do contexto Spring e conferir o retorno. Após a verificação positiva, parar somente o banco do projeto descartável e repetir a inicialização normal com `local`. Registrar o relatório do teste e a mensagem de falha sanitizada. |
| SF-003-CA-03 | O Flyway é executado na inicialização local. Em um banco limpo de integração, aplica uma migração versionada e, em nova inicialização, valida o histórico sem reaplicar a mesma versão. | Registrar a execução do Flyway na inicialização normal pelo log. Em `LocalPersistenceIT`, usar um banco isolado sem histórico, confirmar a tabela de teste e uma entrada bem-sucedida para a versão em `flyway_schema_history`. Fechar e abrir novo contexto sobre o mesmo banco, conferir a validação e confirmar que a aplicação registrada continua sendo a mesma. Inspecionar o conteúdo do JAR para comprovar a ausência do SQL de teste. |
| SF-003-CA-04 | Credenciais reais ficam fora do repositório e as instruções explicam como fornecer os valores ao Compose e ao backend. | Seguir o README em checkout sem configuração local prévia. Revisar o modelo e o conjunto de arquivos a versionar, confirmar com `git check-ignore` que os arquivos preenchidos são ignorados e conferir que os valores sensíveis não aparecem em logs ou relatórios coletados. |
| SF-003-CA-05 | O teste de inicialização e o build padrão da SF-001 continuam executáveis sem Docker ou PostgreSQL. | Executar `test` e `clean verify` pelo Wrapper sem banco, perfil `local` ou configuração de integração. Conferir os relatórios do Surefire para identificar o teste da SF-001 e confirmar que `LocalPersistenceIT` só roda com a seleção explícita. Conferir a geração do JAR. |

## Tarefas após aprovação

| Tarefa | Entrega | Critérios |
|---|---|---|
| T01 — Preparar versões e dependências | Trabalhar em branch própria para a SF-003. Selecionar a tag exata da imagem oficial, conferir a compatibilidade com o PostgreSQL suportado pela versão resolvida do Flyway e verificar no Maven o driver, o módulo PostgreSQL do Flyway e as dependências do Spring Boot 4.2.0. Registrar as versões efetivas. | SF-003-CA-01, SF-003-CA-02, SF-003-CA-03 |
| T02 — Configurar PostgreSQL local | Adicionar o `compose.yaml` e o modelo de ambiente na raiz. Configurar mapeamento de porta, volume, prontidão e credenciais externas. Conferir as regras de exclusão do Git para os arquivos preenchidos. | SF-003-CA-01, SF-003-CA-04 |
| T03 — Configurar persistência no backend | Adicionar as dependências verificadas ao POM e a configuração do perfil `local`. Manter o caminho padrão executável sem banco e deixar o Flyway responsável pelo esquema. | SF-003-CA-02, SF-003-CA-03, SF-003-CA-05 |
| T04 — Implementar a verificação de integração | Criar `LocalPersistenceIT` e o SQL mínimo em recursos de teste. Iniciar dois contextos com o perfil `local` sobre o mesmo banco descartável para verificar conexão, aplicação e validação do histórico. Usar banco limpo, sem baseline. Alterações posteriores a migrações aplicadas em ambientes persistentes entram em novas versões. | SF-003-CA-02, SF-003-CA-03, SF-003-CA-05 |
| T05 — Documentar execução e diagnóstico | Atualizar o README para PowerShell e shells POSIX com pré-requisitos, versões, configuração do Compose e da JVM, comandos para iniciar e parar, execução do teste sob demanda em projeto isolado e diagnóstico de indisponibilidade. | SF-003-CA-01, SF-003-CA-02, SF-003-CA-03, SF-003-CA-04 |
| T06 — Validar e registrar evidências | Reproduzir as instruções em checkout limpo. Executar as verificações acima e registrar, neste plano, comando, resultado, evidência sanitizada e qualquer limitação para cada critério. | Todos |

## Evidências da implementação

Verificações iniciadas em 23/12/2026 na branch `sf-003-local-persistence`, em Windows com JDK 21.0.13.1, Maven 3.10.3 e Spring Boot 4.2.0. O JAR contém Hibernate 7.4.15.Final, driver PostgreSQL 42.7.14 e Flyway 12.11.0 com seu módulo PostgreSQL. A imagem selecionada é `postgres:18.7-trixie`. A primeira rodada usou um processo PostgreSQL 18.7 temporário no Windows. Após a instalação do Docker, a validação foi concluída em projetos Compose descartáveis, com Docker Engine 29.10.2 e Docker Compose 5.8.1. [Imagem oficial do PostgreSQL](https://hub.docker.com/_/postgres) · [Suporte do Flyway a PostgreSQL](https://documentation.red-gate.com/flyway/reference/database-driver-reference/postgresql-database)

| ID | Resultado | Evidência |
|---|---|---|
| SF-003-CA-01 | Verificado | `docker compose config --quiet` passou em uma cópia limpa dos arquivos da entrega. A imagem `postgres:18.7-trixie` iniciou com status `healthy` e reportou PostgreSQL 18.7. Após `down` sem `-v` e novo `up`, o ID do contêiner mudou, o volume permaneceu o mesmo e a consulta recuperou o valor `317` gravado antes. |
| SF-003-CA-02 | Verificado | O JAR com o perfil `local` iniciou o Flyway e o servidor web com PostgreSQL no Compose. `LocalPersistenceIT` retornou `1` no `SELECT 1` pelo `DataSource` do Spring. Com o contêiner parado, o JAR encerrou com código `1`, SQLSTATE `08001` e conexão recusada. A senha temporária ficou fora do diagnóstico. |
| SF-003-CA-03 | Verificado | Na execução normal, o Flyway validou zero migrações e o backend iniciou. `test -Dtest=LocalPersistenceIT` passou contra o PostgreSQL do Compose com 1 teste, 0 falhas e 0 erros. O teste partiu de um banco sem histórico, conferiu a tabela criada e a entrada bem-sucedida de `V1`. Na segunda inicialização, o Flyway registrou uma migração validada e nenhuma pendente, com histórico idêntico. `jar tf` confirmou a ausência do SQL e da classe de teste no JAR. |
| SF-003-CA-04 | Verificado | O Compose recebeu as credenciais de um `.env` gerado a partir de `.env.example`. O backend conectou com as mesmas credenciais fornecidas como variáveis de ambiente. `git check-ignore` confirmou que `.env` e `.env.integration` são ignorados e que o modelo pode ser versionado. A senha temporária ficou fora dos logs coletados do PostgreSQL e do backend, da saída do Maven e do XML do Surefire. |
| SF-003-CA-05 | Verificado | `test` no PowerShell e `clean verify` no PowerShell e no Git Bash passaram sem banco, perfil `local` ou variáveis de integração. Cada execução registrou o teste web da SF-001, com 0 falhas e 0 erros. Os builds em cópias dos fontes sem `target/` geraram o JAR. `LocalPersistenceIT` só executou na seleção explícita. |

O primeiro `test` no sandbox falhou ao tentar criar o repositório Maven em `C:\.m2\repository`. O Wrapper executado com acesso ao cache do usuário passou. Na primeira rodada com Docker, a tabela criada para testar o volume deixou o esquema ocupado sem histórico de migração. O Flyway recusou a inicialização nesse cenário. A repetição em um projeto separado, com banco limpo, passou. Os contêineres e volumes descartáveis foram removidos. Os builds padrão emitiram o aviso de carregamento dinâmico do agente Mockito. Git Bash foi verificado no Windows. Linux e macOS nativos permanecem sem verificação.

O escopo foi conferido com a [Constitution](../../docs/constitution.md), a [visão do produto](../../docs/product-vision.md) e o [escopo do MVP](../../docs/mvp-scope.md).
