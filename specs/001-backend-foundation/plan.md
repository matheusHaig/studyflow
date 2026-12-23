# SF-001 — Preparar a base do backend

**Estado** — Aprovado.

**Responsável e data da aprovação** — Responsável pelo projeto, em 22/12/2026, por mensagem nesta conversa.

## Objetivo e escopo

Entregar uma base reproduzível para desenvolver e testar a API do StudyFlow. Em um checkout limpo, os comandos documentados devem compilar o backend com Java 21 e executar o teste inicial. A SF-001 não tem dependências de entrega no backlog. A SF-002 (Angular) pode avançar em paralelo. A base do backend é pré-requisito para SF-003 (persistência local), SF-004 (CI) e SF-005 (conta e acesso).

A issue e o Product Backlog (`docs/product-backlog.md`) definem as condições de aceite. Como a tarefa trata de build e inicialização e antecede o primeiro comportamento da API, os critérios técnicos e as tarefas cabem neste plano. As regras de cadastro e acesso serão especificadas na SF-005. [Issue #1](https://github.com/matheusHaig/studyflow/issues/1) · [Constitution](../../docs/constitution.md) · [AGENTS.md](../../AGENTS.md)

## Decisões técnicas propostas

| Decisão | Proposta e justificativa |
|---|---|
| Java | Usar JDK 21 e definir `java.version=21` no POM para compilar com alvo Java 21. Documentar como confirmar o JDK usado pelo Maven. |
| Spring Boot | Fixar `4.2.0`, versão estável compatível com Java 21 e Maven a partir de 3.6.3. Usar `spring-boot-starter-parent` para gerenciar versões de dependências e plugins. |
| Maven | Fixar `3.10.3` no Maven Wrapper. Incluir os scripts para Windows e sistemas POSIX para que a execução dispense um Maven global. O primeiro uso precisa de acesso à distribuição do Maven e a um repositório de dependências. |
| Identidade do projeto | Criar o projeto Maven em `backend/` com `groupId` e pacote raiz `br.com.studyflow`, `artifactId` `studyflow-backend` e empacotamento JAR. |
| Organização | Manter um único processo Spring Boot e um único projeto Maven. Introduzir pacotes por funcionalidade conforme surgirem os módulos de negócio, com responsabilidades de API, regras e persistência separadas dentro de cada módulo conforme necessário. |

[ADR 001](../../docs/adr/001-definicao-da-stack.md) · [Requisitos do Spring Boot](https://docs.spring.io/spring-boot/system-requirements.html) · [Distribuições do Maven](https://maven.apache.org/download.cgi) · [Maven Wrapper](https://maven.apache.org/tools/wrapper/)

## Dependências

- `spring-boot-starter-webmvc` para inicializar a aplicação web com Spring MVC e servidor embutido.
- `spring-boot-starter-test` em escopo de teste para executar a verificação inicial com JUnit Jupiter e Spring Test. O teste de inicialização dispensa mocks.
- `spring-boot-maven-plugin` para execução local e empacotamento do JAR executável.

PostgreSQL, Spring Data JPA, Hibernate, Flyway e Docker Compose serão tratados na SF-003. GitHub Actions pertence à SF-004 e Spring Security à SF-005. A inclusão de OpenAPI/Swagger acompanha a criação de um contrato de API. [Starters do Spring Boot](https://docs.spring.io/spring-boot/reference/using/build-systems.html) · [Dependências de teste do Spring Boot](https://docs.spring.io/spring-boot/reference/testing/test-scope-dependencies.html)

## Estrutura proposta

```text
studyflow/
├── README.md
├── backend/
│   ├── .gitattributes
│   ├── .mvn/
│   │   └── wrapper/
│   │       └── maven-wrapper.properties
│   ├── mvnw
│   ├── mvnw.cmd
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   └── java/br/com/studyflow/StudyFlowApplication.java
│       └── test/
│           └── java/br/com/studyflow/StudyFlowApplicationTests.java
└── specs/
    └── 001-backend-foundation/
        └── plan.md
```

O scaffold contém a classe de inicialização e seu teste. Configuração adicional, contratos HTTP, entidades e pacotes de negócio entram nas atividades que os exigirem.

## Estratégia de implementação e tarefas

1. Registrar a aprovação e criar a branch `sf-001-backend-foundation`.
2. Inicializar `backend/` com o POM, os scripts do Wrapper e a classe principal Spring Boot. Verificar que o script POSIX tem permissão de execução.
3. Adicionar um teste JUnit Jupiter com `@SpringBootTest(webEnvironment = RANDOM_PORT)` para verificar a subida do contexto web e do servidor em porta dinâmica, sem serviços externos.
4. Atualizar o README da raiz com pré-requisitos, versões e comandos para teste, build e execução local em Windows e sistemas POSIX.
5. Reproduzir as instruções em checkout limpo, conferir o JAR e registrar os resultados de cada critério com as versões efetivamente usadas.

## Testes e critérios de aceitação

Executar os comandos a partir de `backend/`.

| ID | Critério da issue | Verificação planejada |
|---|---|---|
| SF-001-CA-01 | Versões e comandos registrados | Revisar se o README documenta JDK 21, Spring Boot, Maven e comandos, conferindo com o POM e o Wrapper. |
| SF-001-CA-02 | Build e teste inicial executáveis | Executar `./mvnw test` e `./mvnw clean verify` no POSIX, ou `.\mvnw.cmd test` e `.\mvnw.cmd clean verify` no Windows. Confirmar execução do teste no relatório do Surefire e geração do JAR em `target/`. |
| SF-001-CA-03 | Checkout limpo compila o backend com Java 21 e roda o teste inicial | Repetir as instruções em checkout limpo, sem artefatos de build prévios. Conferir que o Wrapper informa Java 21 e Maven 3.10.3 em `--version`, que o POM define alvo Java 21 e que `clean verify` compila e executa o teste. |

Como verificação complementar, iniciar o JAR gerado com `java -jar` e confirmar a subida do servidor pelo log. O README também deve indicar a opção `spring-boot:run` pelo Wrapper. A cobertura nesta atividade é de build e inicialização.

## Evidências da implementação

Verificações executadas em 22/12/2026 na branch `sf-001-backend-foundation`. A [issue #1](https://github.com/matheusHaig/studyflow/issues/1) foi movida para **Em progresso** no GitHub Projects.

| ID | Resultado | Evidência |
|---|---|---|
| SF-001-CA-01 | Atendido | O README registra JDK 21, Spring Boot 4.2.0, Maven 3.10.3 e Wrapper 3.3.4. Os números conferem com o POM, as propriedades do Wrapper e a saída de `--version`. Os comandos foram executados a partir de `backend/`. |
| SF-001-CA-02 | Atendido | `test` e `clean verify` passaram no Windows PowerShell e no Git Bash. Em cada comando, o Surefire registrou 1 teste executado, 0 falhas, 0 erros e 0 ignorados. O plugin Spring Boot gerou `target/studyflow-backend-0.0.1-SNAPSHOT.jar`. |
| SF-001-CA-03 | Atendido | Os comandos do README foram repetidos a partir de dois diretórios extraídos com `git checkout-index`, usando um índice temporário e começando sem `target/`. Ambos usaram Maven 3.10.3 com JDK 21.0.13.1, compilaram com `release 21` e executaram o teste. O bytecode foi conferido com `javap` (versão 65). |

- `java -jar target/studyflow-backend-0.0.1-SNAPSHOT.jar` iniciou o Tomcat na porta local dinâmica 55349. `spring-boot:run` iniciou o mesmo backend na porta local dinâmica 55363. Os processos foram encerrados após a confirmação pelos logs.
- `git check-ignore` confirmou que `target/` e `.env` são ignorados e que o POM e os arquivos do Wrapper podem ser versionados. A extração pelo Git preservou o modo `100755` de `mvnw` no índice e as regras LF para `mvnw` e CRLF para `mvnw.cmd`. O script POSIX passou na checagem de sintaxe e foi executado diretamente em Git Bash.
- A execução POSIX foi feita em Git Bash no Windows. Linux e macOS nativos ficam sem verificação neste ambiente. O starter de testes emitiu um aviso de carregamento dinâmico do agente do Mockito no Java 21. Todos os testes passaram.
