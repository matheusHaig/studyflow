# SF-005 — Plano de cadastro e acesso

**Estado** — Aprovado.

**Aprovação do plano** — Responsável pelo projeto, em 23/12/2026, por mensagem nesta conversa.

## Escopo

Entregar a [especificação aprovada](spec.md) no monorepo, com Angular 21.2, Java 21, Spring Boot 4.2, PostgreSQL e Flyway. A área privada inicial terá informação mínima da conta e a ação de sair. A verificação de titularidade começa com os dados da própria conta e com recursos de teste. Catálogo, rotina e resultados aplicarão a regra aos seus recursos quando forem entregues.

O plano usa o PostgreSQL e o CI das fundações existentes. A SF-005 valida o comportamento HTTPS em ambiente controlado e documenta a configuração exigida. A confirmação em produção fica vinculada à disponibilização do ambiente na [SF-014](../../docs/product-backlog.md#preparação-e-validação-da-entrega).

## Decisões técnicas propostas

### Conta e credenciais

- Concentrar cadastro, autenticação e acesso aos dados da conta em um módulo no backend, com DTOs na API, regras no serviço e acesso a dados via Spring Data JPA. Persistir em `app_user` um ID interno, e-mail normalizado, hash da senha e data de criação. A normalização compartilhada entre cadastro e entrada remove espaços externos e usa minúsculas independentes da localidade. A validação de formato e comprimento ocorre após essa normalização.
- Garantir unicidade com restrição no PostgreSQL e mapear apenas a violação dessa restrição para a resposta genérica de cadastro recusado. Gravar a conta em transação e iniciar a sessão depois do commit. Se a conta já estiver gravada e a abertura da sessão falhar, permitir nova entrada pela tela de login sem pedir outro cadastro.
- Usar Argon2id pelo `PasswordEncoder` do Spring Security com salt por senha e formato que identifique o algoritmo. Partir de 19 MiB, duas iterações e paralelismo 1, medir custo com concorrência no ambiente alvo e verificar a integridade de senhas Unicode de até 128 caracteres. Confirmar a dependência criptográfica exigida pela versão resolvida. [Spring Security Password Storage](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html) · [OWASP Password Storage Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html#argon2id)
- Na criação de conta, verificar senhas comuns com uma lista local pequena e versionada que inclua padrões previsíveis do StudyFlow. Consultar senhas comprometidas pela API de intervalo do Pwned Passwords, via HTTPS, com preenchimento da resposta e comparação local. O filtro remoto recebe apenas um prefixo do hash usado para a consulta. Senha, hash completo e e-mail ficam fora da solicitação externa e o material de consulta fica fora dos logs. A base remota é mantida pelo fornecedor e a lista local pode ser revisada no repositório. Começar com prazo total de dois segundos e sem nova tentativa automática. Em caso de indisponibilidade, informar falha temporária de cadastro e manter a entrada de contas já criadas operacional. Usar respostas simuladas em testes e CI. [NIST SP 800-63B-4](https://pages.nist.gov/800-63-4/sp800-63b.html#passwordver) · [API do Pwned Passwords](https://haveibeenpwned.com/API/v3#PwnedPasswords)

### Sessão e contrato HTTP

- Usar sessão HTTP no servidor com Spring Security e cookie persistente restrito ao host, com `HttpOnly`, `SameSite=Lax` e `Secure` em produção. O cookie mantém o identificador por até 24 horas no mesmo navegador. O backend decide se a sessão continua válida. Uma instância do backend atende o MVP e mantém as sessões em memória. Uma reinicialização do processo encerra as sessões abertas e exige nova entrada. Essa escolha evita um segundo armazenamento para sessões nesta etapa.
- Aplicar no backend 60 minutos desde o último uso autenticado iniciado pelo estudante e 24 horas desde a criação da sessão. Usar um relógio injetável nos testes e classificar explicitamente as requisições que registram atividade. A consulta feita automaticamente pelo guard e a obtenção do token CSRF ficam fora dessa contagem. Rotacionar o identificador na autenticação, persistir o contexto pelo fluxo suportado pelo Spring Security e invalidar a sessão pelo mecanismo de logout do framework. [Spring Security Session Management](https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html) · [Spring Security Logout](https://docs.spring.io/spring-security/reference/servlet/authentication/logout.html)
- Servir interface e API na mesma origem em produção e usar o proxy do Angular CLI para `/api` no desenvolvimento. Proteger as operações de escrita, inclusive cadastro, entrada e saída, com CSRF integrado ao XSRF do Angular. Obter o token antes da primeira escrita e renová-lo após autenticação e logout. A API privada exige autenticação pelo backend. O guard redireciona para o login e a interface limpa seu estado de conta ao receber a indicação de sessão inválida. [Spring Security CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html) · [Angular HTTP XSRF](https://angular.dev/best-practices/security#httpclient-xsrfcsrf-security)
- Prever `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/session`, `POST /api/auth/logout` e `GET /api/auth/csrf`. Usar DTOs e códigos de erro estáveis para situações que a UI precisa distinguir. Login inválido tem resposta pública uniforme e usa a verificação de senha do provedor do Spring Security também no caminho de e-mail ausente. A sessão retorna somente os dados necessários da própria conta, derivados do principal autenticado. Respostas de autenticação e dados privados usam `Cache-Control: no-store`. [Spring Security Password Storage](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html)

### Limitação de tentativas e transporte

- Adotar janelas iniciais de 15 minutos, independentes por fluxo. Na entrada, permitir até 5 tentativas por combinação de e-mail normalizado e origem e 30 por origem. No cadastro, permitir até 3 por combinação e 15 por origem. Contar tentativas admitidas independentemente do resultado e desde antes de consultar a conta, derivar o hash ou consultar a lista externa. Ao esgotar uma cota, responder `429` com orientação genérica e `Retry-After`. A janela começa na primeira tentativa admitida. As tentativas recusadas não estendem a janela. Usar o endereço da conexão ou o endereço encaminhado exclusivamente pelo proxy confiável.
- Usar o PostgreSQL já disponível para contadores com atualização atômica, expiração e remoção periódica. Atualizar os dois escopos em ordem fixa em uma transação curta para que requisições concorrentes respeitem as cotas. Aplicar primeiro o limite por origem para conter a criação de registros por combinação. Guardar chaves pseudonimizadas com segredo de configuração, sem registrar e-mail ou endereço bruto na tabela de limites. Se o controle ficar indisponível, recusar temporariamente os fluxos de cadastro e entrada. Os valores iniciais são configuráveis e deverão ser observados no teste do MVP. [OWASP Authentication Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Authentication_Cheat_Sheet.html#protect-against-automated-attacks)
- Terminar TLS no componente de borda definido para a implantação. Redirecionar navegação pública de HTTP para HTTPS e rejeitar operações de autenticação ou acesso privado pela origem HTTP. O backend só será acessível pela borda em produção e reconhecerá informações de protocolo e origem apenas a partir dessa borda. A SF-014 confirma o comportamento com a configuração real. [OWASP Session Management Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html#transport-layer-security)

## Tarefas após avaliação

| Ordem | Tarefa | Critérios |
| --- | --- | --- |
| T01 | Confirmar versões gerenciadas no POM e os módulos de segurança, validação e teste necessários. Preparar perfis de execução com banco para a aplicação e perfil de teste padrão sem banco. Criar as migrações Flyway da conta e dos contadores e validar o mapeamento JPA. Preservar a migração exclusiva do teste da SF-003. | CA-01, CA-02, CA-04, CA-11 |
| T02 | Implementar DTOs, normalização e validação de cadastro, política e consulta de senhas recusadas, armazenamento protegido, unicidade transacional e tratamento de erros. Documentar contrato, configuração e indisponibilidade do fornecedor. | CA-01, CA-02, CA-03, CA-04, CA-10 |
| T03 | Implementar autenticação, sessão, consulta da conta, CSRF, expiração e logout. Aplicar titularidade pelo ID autenticado e recusa por padrão na API privada. Ligar o cadastro concluído à autenticação automática. | CA-01, CA-03, CA-05, CA-06, CA-08, CA-10, CA-13 |
| T04 | Implementar limitação atômica, expiração dos contadores e respostas públicas. Configurar origem confiável, regras de transporte e cookies para produção. Documentar o proxy local e o contrato de implantação. | CA-10, CA-11, CA-12 |
| T05 | Implementar login, cadastro e área autenticada inicial em Angular com componentes standalone, Reactive Forms, rotas protegidas e estado de conta derivado da API. Usar o Design System para formulários e feedback com foco visível, rótulos associados e estados de envio. | CA-01, CA-02, CA-03, CA-05, CA-07, CA-08, CA-09, CA-10, CA-11, CA-13 |
| T06 | Automatizar as verificações unitárias e de integração abaixo. Incluir `AccountAccessIT` na etapa PostgreSQL do CI existente, com banco descartável exclusivo e migrações reais. Reusar o serviço PostgreSQL da SF-004 e manter a execução padrão sem Docker. Documentar reprodução local com Compose, executar a jornada em navegador e registrar evidências e pendências. | CA-01 a CA-13 |

## Verificações e evidências

Os IDs abaixo correspondem a `SF-005-CA-NN` na [especificação](spec.md#critérios-de-aceitação-e-verificações-previstas). Usar JUnit para regras e integração HTTP com Spring Security e PostgreSQL real. Usar Vitest para formulário, serviço HTTP e roteamento Angular, com verificações em navegador para cookies, acessibilidade e jornada completa. As suítes integradas não dependem do fornecedor externo ao vivo.

| Critério | Verificação e evidência esperada |
| --- | --- |
| CA-01 | Jornada de navegador e integração HTTP em PostgreSQL. Cadastrar com domínio distinto, maiúsculas e espaços externos. Conferir e-mail persistido e acesso imediato ao recurso privado. Repetir a inicialização com as migrações aplicadas e conferir validação do Flyway. |
| CA-02 | JUnit para campos ausentes, formato, e-mail de 254 e 255 caracteres e senhas de 14, 15, 128 e 129 pontos de código com Unicode e espaços. Testar bloqueio local, compromisso indicado pelo fornecedor e indisponibilidade. Integração PostgreSQL para duplicatas sequenciais e concorrentes, e falha de gravação. Conferir estado do banco e ausência de autenticação nas recusas. |
| CA-03 | Integração HTTP com e-mail normalizado, senha com espaços preservados, senha alterada e e-mail sem conta. Conferir acesso ao recurso privado somente com as credenciais válidas. |
| CA-04 | Com senha fictícia, conferir que o banco tem apenas a representação protegida e que senhas longas que diferem no fim não são tratadas como iguais. Inspecionar a configuração, respostas, registros e arquivos versionados. |
| CA-05 | Visitar rota privada sem sessão, com sessão expirada e após saída. Conferir redirecionamento no navegador e recusa sem dados privados na chamada direta à API. Verificar também que um POST sem proteção CSRF válida é recusado. |
| CA-06 | Usar duas contas de teste para verificar que cada uma recebe apenas os próprios dados. Em recurso restrito à suíte, verificar acesso e alteração pelo titular e recusa de ambos pela outra conta, conferindo que os dados permanecem intactos após a tentativa recusada. Vincular a verificação com recursos reais aos módulos futuros. |
| CA-07 | Conferir aviso de ausência de recuperação e sua consequência na tela de entrada. Validar leitura e navegação por teclado no navegador. |
| CA-08 | Usar relógio controlado para testar imediatamente antes e no instante dos dois limites. Cobrir atividade recente antes do limite absoluto e requisições automáticas antes do limite de inatividade. Em navegador com o mesmo perfil, recarregar e reabrir com sessão válida. |
| CA-09 | Vitest e navegador para confirmação ausente, divergente e coincidente, visibilidade inicial e alternância sem alteração do conteúdo. Conferir foco, rótulos, contraste e resultado da análise com axe. |
| CA-10 | Comparar status, corpo e tipo de resposta para senha errada e e-mail inexistente. Verificar que ambos executam o caminho de comparação de senha e medir amostras alternadas em ambiente controlado, com cotas ampliadas apenas na verificação. Conferir mensagens genéricas de duplicidade e de limitação, inclusive para endereços sem conta. Registrar as condições da comparação temporal. |
| CA-11 | Com relógio controlado e PostgreSQL, atingir cada cota e conferir `429`, `Retry-After`, ausência de conta ou sessão e liberação ao fim da janela. Enviar tentativas concorrentes para conferir a aplicação atômica. |
| CA-12 | Em ambiente controlado com configuração de produção, conferir navegação HTTPS, atributos dos cookies, recusa de autenticação e acesso privado por HTTP e ausência de dados privados na resposta. Registrar a verificação equivalente no ambiente final durante a SF-014. |
| CA-13 | Sair pela interface, reenviar uma solicitação de teste com o identificador anterior e confirmar recusa pelo servidor. Verificar cookie removido, nova entrada válida e funcionamento de CSRF após a troca de sessão. |

Executar `./mvnw -B clean verify` sem banco. Rodar `LocalPersistenceIT` e `AccountAccessIT` em bancos descartáveis separados usando a seleção explícita pelo Surefire e a configuração PostgreSQL da SF-004. Executar `npm ci`, `npm test -- --watch=false` e `npm run build` no frontend. Registrar comandos, resultados, ambiente e critérios ainda sem evidência, especialmente o HTTPS na implantação final.

## Evidências parciais de T01 a T04 — 23/12/2026

Execução local em Windows, JDK 21, Spring Boot 4.2.0 e PostgreSQL 18.7 descartável. O JAR contém Spring Security 7.2.0, Jakarta Validation 3.1.1, Bouncy Castle 1.87 e as duas migrações da aplicação. A migração de teste da SF-003 ficou restrita ao classpath de teste.

| Verificação | Resultado e cobertura |
| --- | --- |
| `.\mvnw.cmd -B -ntp clean verify` no backend | Build e cinco testes passaram. Inicialização sem banco, tratamento do preenchimento e de resposta inválida da API externa, Argon2id com senha Unicode de 128 caracteres e espaços e limites de sessão com relógio controlado. Cobertura parcial de CA-02, CA-04 e CA-08. |
| `.\mvnw.cmd -B -ntp test '-Dtest=LocalPersistenceIT'` | Um teste passou em banco limpo com duas inicializações. A verificação da SF-003 usa somente seu esquema de teste, com a validação JPA das tabelas de negócio desativada nessa execução. |
| Verificações temporárias de integração local | Quatro cenários passaram com PostgreSQL, migrações da aplicação, validação JPA e serviço de senhas simulado. Foram exercitados cadastro e sessão, recusa de escrita sem CSRF, login válido e inválido, logout e recusa da sessão anterior, cadastro simultâneo, senhas recusadas, indisponibilidade do fornecedor e cotas. Duas requisições de cadastro para o mesmo endereço criaram uma conta. De 15 tentativas de login simultâneas por par, cinco foram admitidas. Conferidos 429, Retry-After e reabertura da janela. Cobertura parcial de CA-01 a CA-05, CA-10, CA-11 e CA-13. |
| Verificação temporária do perfil de produção | Um cenário passou para CA-12 com cabeçalhos de proxy em loopback, recusa de HTTP e de origem sem confiança e cookies protegidos quando o proxy sinaliza HTTPS. O teste simulou a terminação TLS. |

As verificações temporárias serviram à validação desta etapa. A T06 incorporará a suíte reproduzível de integração ao CI. Ainda faltam a interface e a jornada no navegador (T05 e T06), o isolamento com duas contas e recurso privado de teste (CA-06), as verificações completas dos limites de entrada, falhas, logs e tempos de resposta, e o transporte com TLS real. A SF-014 confirma o ambiente implantado. O provedor externo ao vivo e o custo do Argon2id no ambiente alvo também ficaram sem medição.

## Evidências da T05 — 23/12/2026

O frontend segue a composição do wireframe de autenticação, com o Flow e as fontes locais Inter e Plus Jakarta Sans. Os ícones Lucide identificam as ações de visibilidade e saída. O aviso da SF-005 ocupa o espaço de apoio do formulário. A interface usa o proxy local descrito no README.

O build de produção e dois testes Vitest passaram. No Chrome com API simulada, foram verificados redirecionamento da rota privada, cadastro, divergência de confirmação, exibição da senha, cabeçalho XSRF, recarga da conta, saída e nova entrada. A inspeção incluiu o aviso de recuperação e as telas em 1280 × 800 e 375 × 812. O axe reportou zero violações nas três telas verificadas. São evidências parciais de CA-01, CA-03, CA-05, CA-07, CA-08, CA-09 e CA-13. A T06 deve verificar a jornada com a API real, a persistência ao reabrir o navegador e os cenários de erro, além de automatizar a cobertura prevista.

## Evidências da T06 — 23/12/2026

As suítes do backend e do navegador usam Spring Security, Flyway e PostgreSQL 18.7 reais. O fornecedor externo de senhas é simulado. O Chromium usa o build Angular servido em loopback com proxy de mesma origem para a API de teste. O [README](../../README.md#verificar-a-conta-e-a-jornada-angular-com-postgresql) descreve a reprodução local e o [workflow](../../.github/workflows/ci.yml) cria um banco exclusivo para a SF-005 no serviço PostgreSQL existente.

Em Windows com JDK 21 e Node 24, passaram os cinco testes do build padrão do backend sem banco, os quatro testes Vitest, o build de produção Angular e o teste `LocalPersistenceIT` em banco separado. A suíte da SF-005 passou com 11 testes em PostgreSQL limpo, incluindo TLS e a jornada na versão do Chrome instalada na máquina.

| Critérios | Evidências automatizadas |
| --- | --- |
| CA-01 a CA-04 | `AccountAccessIT` e `PasswordPolicyTest` cobrem normalização, domínios distintos, limites de entrada, duplicidade concorrente, falha de gravação, bloqueio de senhas, Argon2id e ausência de senha ou hash nas respostas e nos logs da aplicação testados. `AccountBrowserIT` confirma cadastro e acesso imediato. As inicializações seguintes validam as migrações já aplicadas. |
| CA-05, CA-06 e CA-08 | `AccountAccessIT` verifica recusa sem autenticação ou sem CSRF válido, expiração com relógio controlado e consultas isoladas de duas contas. A jornada Playwright confere redirecionamento, recarga e a reabertura do mesmo perfil. Vitest confere redirecionamento quando a API recusa a sessão. |
| CA-07, CA-09 e CA-13 | Playwright verifica o aviso no login, foco por teclado, confirmação e visibilidade de senha, logout e novo login. O axe não detectou violações nos estados verificados de login, cadastro com erro e conta. `AccountAccessIT` verifica que o servidor recusa a sessão antiga, inclusive após o logout. |
| CA-10 e CA-11 | `AccountAccessIT` compara status, corpo e tipo de conteúdo dos erros de login. Também verifica mensagens de duplicidade e limitação, todas as cotas, concorrência, `Retry-After` e a liberação no fim da janela. |
| CA-12 | `AccountTransportIT` estabelece TLS real com certificado temporário, verifica cookies com `Secure` e recusa de operações e acesso privado por HTTP. A configuração do proxy de implantação e o certificado do ambiente final serão conferidos na SF-014. |

Limitações registradas. A SF-005 disponibiliza somente a leitura da própria conta. A verificação de alterações em recursos de outra conta depende dos módulos com esses recursos. A comparação de latência dos erros de login e a medição do custo do Argon2id sob carga no ambiente alvo continuam pendentes. O CI foi validado estaticamente com `actionlint` e os comandos foram reproduzidos em Windows. A execução hospedada depende do PR.
