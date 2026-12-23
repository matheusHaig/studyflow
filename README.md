# StudyFlow

O StudyFlow é um projeto de aplicação de gerenciamento de estudos para estudantes que se preparam para vestibulares de forma autônoma. A proposta é ajudar na organização da rotina semanal e no acompanhamento de resultados e dificuldades, apoiando escolhas sobre o que estudar ou revisar.

## Estágio do projeto

A base do backend já pode ser compilada, testada e iniciada localmente. A aplicação Angular e as funcionalidades do MVP estão previstas nas próximas atividades.

O MVP pretende reunir organização de matérias e assuntos, rotina semanal, registro de resultados e dificuldades percebidas e marcação manual de assuntos para revisão. Essas capacidades ainda serão detalhadas e validadas em especificações próprias.

## Direção tecnológica

A stack definida é Angular com TypeScript no frontend e Java 21 com Spring Boot no backend. PostgreSQL, Spring Data JPA, Flyway e Tailwind CSS integram a direção tecnológica, com adoção conforme a necessidade.

## Executar o backend

Use um JDK 21 disponível em `JAVA_HOME` ou no `PATH`. O backend usa Spring Boot 4.2.0 e Maven 3.10.3. O Maven Wrapper 3.3.4 baixa a versão definida para o projeto e reutiliza a distribuição em execuções posteriores. A primeira execução precisa de acesso ao Maven Central para baixar o Maven e as dependências.

A partir da raiz do repositório, execute os comandos da sua plataforma. `--version` deve exibir Java 21 e Maven 3.10.3. `test` executa o teste inicial e `clean verify` recompila, executa o teste e gera o JAR.

**Windows PowerShell**

```powershell
Set-Location backend
.\mvnw.cmd --version
.\mvnw.cmd test
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

**Linux e macOS**

```sh
cd backend
./mvnw --version
./mvnw test
./mvnw clean verify
./mvnw spring-boot:run
```

O servidor local usa a porta `8080` por padrão. Confira a inicialização no log e use Ctrl+C para encerrar. Após `clean verify`, também é possível iniciar a aplicação com `java -jar target/studyflow-backend-0.0.1-SNAPSHOT.jar`, a partir de `backend/`.

## Documentação

- [Visão do produto](docs/product-vision.md)
- [Escopo do MVP](docs/mvp-scope.md)
- [Constitution](docs/constitution.md)
- [ADR 001 — Definição da stack](docs/adr/001-definicao-da-stack.md)
- [Instruções para agentes](AGENTS.md)
- [Especificações](specs/)

O desenvolvimento segue um processo de Spec-Driven Development: o comportamento e os critérios de aceitação são especificados e aprovados antes da implementação.
