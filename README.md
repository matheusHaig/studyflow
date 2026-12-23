# StudyFlow

O StudyFlow é um projeto de aplicação de gerenciamento de estudos para estudantes que se preparam para vestibulares de forma autônoma. A proposta é ajudar na organização da rotina semanal e no acompanhamento de resultados e dificuldades, apoiando escolhas sobre o que estudar ou revisar.

## Estágio do projeto

As bases do backend e do frontend já podem ser compiladas e testadas localmente. As funcionalidades do MVP estão previstas nas próximas atividades.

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

## Executar as verificações do frontend

O frontend está em `frontend/` e não depende do backend para o teste inicial e o build. Use Node.js 24.14.0 e npm 11.9.0, versões verificadas nesta entrega. Angular 21 aceita Node.js `^20.19.0`, `^22.12.0` ou `^24.0.0`; outras versões do ambiente não foram testadas aqui.

A base foi gerada pelo Angular CLI 21.2.0. O lockfile registra Angular Core 21.2.28, Angular CLI local 21.2.34, TypeScript 5.9.3 e Vitest 4.1.12. Os scripts usam o CLI local, dispensando instalação global. `npm ci` instala as versões do lockfile e precisa de acesso ao registro npm ou de um cache completo. Preserve o `package-lock.json` no versionamento.

**Windows PowerShell**

```powershell
Set-Location frontend
node --version
npm.cmd --version
npm.cmd ci
npm.cmd test -- --watch=false
npm.cmd run build
```

Use `npm.cmd` para evitar o bloqueio de `npm.ps1` pela política de execução de scripts do PowerShell.

**Linux e macOS**

```sh
cd frontend
node --version
npm --version
npm ci
npm test -- --watch=false
npm run build
```

O teste termina após uma execução e verifica a criação do componente e a renderização do título inicial. O build de produção fica em `frontend/dist/studyflow-frontend/`. A interface ainda é o exemplo inicial do Angular CLI. A auditoria npm reportou alertas nas dependências; veja os resultados e limitações no [plano da SF-002](specs/002-frontend-foundation/plan.md).

## Documentação

- [Visão do produto](docs/product-vision.md)
- [Escopo do MVP](docs/mvp-scope.md)
- [Constitution](docs/constitution.md)
- [ADR 001 — Definição da stack](docs/adr/001-definicao-da-stack.md)
- [Instruções para agentes](AGENTS.md)
- [Especificações](specs/)

O desenvolvimento segue um processo de Spec-Driven Development: o comportamento e os critérios de aceitação são especificados e aprovados antes da implementação.
