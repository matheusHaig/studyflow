# StudyFlow

O StudyFlow é um projeto de aplicação de gerenciamento de estudos para estudantes que se preparam para vestibulares de forma autônoma. A proposta é ajudar na organização da rotina semanal e no acompanhamento de resultados e dificuldades, apoiando escolhas sobre o que estudar ou revisar.

## Estágio do projeto

O backend oferece cadastro, entrada e sessão pelo perfil `local` ou `prod`. O frontend Angular permite criar conta, entrar e sair. O perfil padrão do backend permite compilar e testar a inicialização sem banco.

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

## Executar o backend com PostgreSQL local

Use Docker com o Compose v2 disponível em `docker compose version`. A imagem `postgres:18.7-trixie` usa um volume nomeado e publica a porta apenas em `127.0.0.1`. Na raiz do repositório, copie `.env.example` para `.env` e preencha `POSTGRES_PASSWORD` com uma senha local. Ajuste `POSTGRES_DB`, `POSTGRES_USER` e `POSTGRES_PORT` se necessário. O `.env` é ignorado pelo Git.

```sh
docker compose --env-file .env config --quiet
docker compose --env-file .env up -d --wait postgres
docker compose --env-file .env ps postgres
```

O Compose usa o `.env` para configurar o contêiner. Para o Maven e o Java, defina as variáveis abaixo na sessão de terminal. Use o mesmo banco, usuário, senha e porta que você configurou no `.env`. Informe a senha em uma entrada interativa para mantê-la fora do histórico de comandos.

**Windows PowerShell**

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://127.0.0.1:5432/studyflow'
$env:SPRING_DATASOURCE_USERNAME = 'studyflow_local'
$sfPassword = Read-Host 'Senha do PostgreSQL' -AsSecureString
$env:SPRING_DATASOURCE_PASSWORD = [System.Net.NetworkCredential]::new('', $sfPassword).Password
Remove-Variable sfPassword
Set-Location backend
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=local'
```

**Linux e macOS (Bash)**

```bash
export SPRING_DATASOURCE_URL='jdbc:postgresql://127.0.0.1:5432/studyflow'
export SPRING_DATASOURCE_USERNAME='studyflow_local'
read -rs -p 'Senha do PostgreSQL: ' sf_password
printf '\n'
export SPRING_DATASOURCE_PASSWORD="$sf_password"
unset sf_password
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

Confira no log que o Flyway aplicou ou validou as migrações de contas e de limites de tentativas e que o backend iniciou. Se a conexão falhar, confira `docker compose --env-file .env ps postgres`, a porta publicada e a configuração da sessão Java. Para parar o banco e preservar o volume, rode `docker compose --env-file .env down` na raiz. Encerrar o terminal descarta as variáveis da sessão.

### Política de cadastro

O cadastro valida o e-mail após remover espaços externos e converter para minúsculas. Senhas aceitam de 15 a 128 pontos de código Unicode, com espaços preservados. O backend compara a senha com a lista local em `AccountRegistration` e consulta a [API do Pwned Passwords](https://haveibeenpwned.com/API/v3#PwnedPasswords) por HTTPS com preenchimento e apenas o prefixo de cinco caracteres do hash de consulta. O banco armazena o hash Argon2id com salt individual.

O ambiente de execução precisa de saída HTTPS para `api.pwnedpasswords.com`. Uma falha na consulta ou o limite de dois segundos interrompe o cadastro com `503 registration_unavailable`. O login independe desse serviço. A lista local é atualizada por revisão do código.

### API de conta

Use a mesma origem para a aplicação e `/api`. Antes da primeira escrita e após autenticar ou sair, faça `GET /api/auth/csrf` e envie o valor do cookie `XSRF-TOKEN` no cabeçalho `X-XSRF-TOKEN` dos POSTs. O servidor recusa escritas sem token válido com 403. O navegador gerencia o cookie de sessão `JSESSIONID` com `HttpOnly` e `SameSite=Lax`.

| Operação | Requisição | Sucesso |
| --- | --- | --- |
| Obter CSRF | `GET /api/auth/csrf` | 204 e cookie XSRF |
| Cadastrar | `POST /api/auth/register` com JSON contendo `email` e `password` | 201, sessão iniciada e JSON com `id` e `email` |
| Entrar | `POST /api/auth/login` com os mesmos campos | 200, nova sessão e dados da própria conta |
| Consultar conta atual | `GET /api/auth/session` | 200 com `id` e `email` do titular. Sessão ausente ou expirada retorna 401 |
| Sair | `POST /api/auth/logout` | 204, sessão invalidada e cookie removido |

Nos formulários, leia o campo JSON `code`. Erros 400 incluem `invalid_input`, `invalid_password_length`, `choose_another_password` e `registration_failed`. O login devolve 401 com `invalid_credentials` para e-mail desconhecido ou senha incorreta. Em 503, `temporarily_unavailable` e `registration_unavailable` indicam indisponibilidade temporária. Para `login_required`, a conta foi criada e a pessoa deve entrar novamente.

Uma ação explícita do estudante que consulta a conta usa `X-StudyFlow-Activity: user`. Consultas de sessão automáticas e obtenção de CSRF não renovam o prazo. A sessão em memória expira após 60 minutos de inatividade ou 24 horas desde a autenticação. Reiniciar a instância exige nova entrada.

### Limites de tentativas

Após validar o formato do pedido, a API conta as tentativas admitidas de cadastro e login, inclusive as bem-sucedidas. Cada janela começa na primeira tentativa. A recusa devolve `429`, código `try_again_later` e `Retry-After` em segundos. Os limites são independentes por fluxo. Uma falha do controle de cotas devolve 503.

| Propriedade Spring | Padrão |
| --- | --- |
| `studyflow.limits.window` | 15m |
| `studyflow.limits.login-origin` | 30 por IP |
| `studyflow.limits.login-pair` | 5 por IP e e-mail normalizado |
| `studyflow.limits.register-origin` | 15 por IP |
| `studyflow.limits.register-pair` | 3 por IP e e-mail normalizado |

O PostgreSQL guarda as chaves dos contadores com HMAC e limpa janelas vencidas a cada 15 minutos. Defina `STUDYFLOW_LIMITS_SECRET` com um segredo aleatório estável de pelo menos 32 caracteres, obrigatório em produção. Em `local`, a ausência dessa variável gera uma chave temporária e reiniciar o processo reinicia as cotas.

### Proxy local e contrato de produção

No desenvolvimento, inicie a API em `local`. Em outro terminal, dentro de `frontend/`, execute `npm ci` e depois `npm start`. Acesse [StudyFlow local](http://localhost:4200). O Angular CLI usa [proxy.local.json](frontend/proxy.local.json) para encaminhar `/api/**` ao backend em loopback. A origem das tentativas será o próprio proxy.

Em produção, ative apenas o perfil `prod`. Forneça as três variáveis `SPRING_DATASOURCE_*` da conexão PostgreSQL, `STUDYFLOW_LIMITS_SECRET` e `STUDYFLOW_TRUSTED_PROXY` com o IP da borda em CIDR restrito, por exemplo `192.0.2.10/32`. Restrinja a porta do backend à borda. O Tomcat usa o protocolo e o IP encaminhados pelo proxy configurado. A API rejeita tráfego reconhecido como HTTP com 403 antes de processar a sessão.

Na borda, termine TLS com certificado válido, sirva a interface na mesma origem da API e encaminhe `/api/` preservando o caminho. Substitua os cabeçalhos encaminhados pelo cliente, incluindo `X-Forwarded-Proto` e `X-Forwarded-For`, pelo protocolo observado e pelo IP real da conexão. Redirecione apenas a navegação pública HTTP para HTTPS e recuse operações de autenticação e acesso privado via HTTP. Verifique em implantação que os cookies de sessão usam `Secure` e que a porta interna está isolada.

### Verificar Flyway em um banco isolado

Copie `.env.example` para `.env.integration` e use uma senha local, `POSTGRES_DB=studyflow_integration` e `POSTGRES_PORT=55432` (ou outra porta livre). A partir da raiz, escolha um nome de projeto Compose que ainda não foi usado. O teste exige um banco sem histórico Flyway e o nome do projeto separa o volume de teste do volume de desenvolvimento. Use um nome novo a cada execução que precisar de um banco limpo.

```sh
docker compose --env-file .env.integration -p sf003-it-01 up -d --wait postgres
```

No terminal do Maven, siga a configuração de variáveis acima para sua plataforma, usando a senha e o usuário de `.env.integration`. Neste exemplo, a URL é `jdbc:postgresql://127.0.0.1:55432/studyflow_integration`. Em `backend/`, execute o teste sob demanda.

**Windows PowerShell**

```powershell
.\mvnw.cmd test '-Dtest=LocalPersistenceIT'
```

**Linux e macOS**

```sh
./mvnw test -Dtest=LocalPersistenceIT
```

O teste consulta o PostgreSQL pelo backend, aplica a migração SQL de `src/test/resources` na primeira inicialização e verifica o histórico do Flyway na segunda. O relatório fica em `backend/target/surefire-reports/`. Ao terminar, pare o projeto isolado com `docker compose --env-file .env.integration -p sf003-it-01 down`, usando o mesmo nome informado ao subir o banco.

### Verificar a conta e a jornada Angular com PostgreSQL

Use o procedimento do Compose acima para iniciar um segundo banco descartável, com nome de projeto, volume, porta e banco distintos. Use, por exemplo, o projeto `sf005-it-01` e o banco `studyflow_accounts_it`. Aponte as variáveis `SPRING_DATASOURCE_*` para esse banco. O teste sobe a API em loopback, aplica as migrações da aplicação, cria contas fictícias e simula o fornecedor externo de senhas.

Em `backend/`, execute a suíte da API e do transporte da conta com o Wrapper da sua plataforma. O teste HTTPS usa um certificado temporário gerado pelo `keytool` do JDK.

```powershell
.\mvnw.cmd -B test '-Dtest=AccountAccessIT,AccountTransportIT'
```

```sh
./mvnw -B test -Dtest=AccountAccessIT,AccountTransportIT
```

### Verificar o catálogo e a jornada no navegador

Inicie outro PostgreSQL descartável pelo mesmo procedimento do Compose, com projeto e volume próprios. Use, por exemplo, o projeto `sf006-it-01`, o banco `studyflow_catalog_it` e uma porta livre. Aponte as variáveis `SPRING_DATASOURCE_*` para esse banco.

Em `frontend/`, prepare o build e o navegador.

```sh
npm ci
npm run build
npx playwright install chromium
```

No PowerShell, use `npm.cmd` e `npx.cmd`. Para usar um Chrome ou Chromium já instalado, informe o caminho absoluto em `STUDYFLOW_CHROMIUM_PATH`. O teste serve o build Angular em loopback e encaminha `/api` à instância Spring de teste.

Em `backend/`, execute as suítes de API, migração e navegador.

```powershell
.\mvnw.cmd -B test '-Dtest=CatalogIT,CatalogMigrationIT,AccountBrowserIT'
```

```sh
./mvnw -B test -Dtest=CatalogIT,CatalogMigrationIT,AccountBrowserIT
```

O Playwright percorre a autenticação, a consulta e a personalização do catálogo, incluindo o isolamento entre contas. Os relatórios ficam em `backend/target/surefire-reports/`. A saída do Playwright aparece no relatório de `AccountBrowserIT`.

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

## Integração contínua e merge

O workflow [CI](.github/workflows/ci.yml) roda na abertura, reabertura e atualização de PRs para `master`. Os checks `CI Backend` e `CI Frontend` rodam em paralelo. Um novo commit cancela a execução anterior em andamento para aquele PR. O cache reaproveita dependências Maven e npm. Cada execução continua compilando e rodando os testes.

| Check | Como reproduzir localmente |
|---|---|
| `CI Backend` | Use Java 21 e execute `clean verify` pelo [Maven Wrapper](#executar-o-backend) sem banco. Em seguida, execute as suítes de [persistência](#verificar-flyway-em-um-banco-isolado), [conta](#verificar-a-conta-e-a-jornada-angular-com-postgresql) e [catálogo e navegador](#verificar-o-catálogo-e-a-jornada-no-navegador) com bancos descartáveis separados. |
| `CI Frontend` | Use Node.js 24.14.0 e npm 11.9.0. Siga os [comandos de instalação, teste e build](#executar-as-verificações-do-frontend), usando `npm.cmd` no PowerShell. |

Antes do merge, atualize a branch do PR em relação à `master`, confira que os dois checks passaram e resolva as discussões de revisão. O responsável pelo projeto autoriza o merge manual, preferencialmente com **Squash and Merge**. A configuração aprovada e as evidências de validação constam no [plano da SF-004](specs/004-continuous-integration/plan.md).

## Documentação

- [Visão do produto](docs/product-vision.md)
- [Escopo do MVP](docs/mvp-scope.md)
- [Constitution](docs/constitution.md)
- [ADR 001 — Definição da stack](docs/adr/001-definicao-da-stack.md)
- [Instruções para agentes](AGENTS.md)
- [Especificações](specs/)

O desenvolvimento segue um processo de Spec-Driven Development: o comportamento e os critérios de aceitação são especificados e aprovados antes da implementação.
