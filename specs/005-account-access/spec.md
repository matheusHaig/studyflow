# SF-005 — Criar conta e acessar o StudyFlow

**Estado** — Aprovado.

**Aprovação humana** — Responsável pelo projeto, em 23/12/2026, por mensagem nesta conversa.

## Objetivo

Permitir que um estudante crie uma conta individual e acesse o StudyFlow com e-mail e senha. A conta identifica o titular dos dados privados de estudo, como matérias próprias, rotina e resultados, à medida que esses recursos forem entregues.

## Dependências

| Item | O que viabiliza |
| --- | --- |
| [SF-001 — Base do backend](../001-backend-foundation/plan.md) | API Java com Spring Boot. |
| [SF-002 — Base do frontend](../002-frontend-foundation/plan.md) | Interface Angular para cadastro e entrada. |
| [SF-003 — Persistência local](../003-local-persistence/plan.md) | PostgreSQL e Flyway para persistir as contas. |

A SF-006 depende desta entrega para aplicar a titularidade ao catálogo personalizado. A SF-004 fornece as verificações de CI do projeto. As dependências diretas da SF-005 constam no [Product Backlog](../../docs/product-backlog.md#funcionalidades-de-negócio).

## Comportamento

### Cadastro

- O cadastro é aberto a qualquer estudante, sem restrição de domínio de e-mail. O e-mail é obrigatório, deve ter formato válido e admite até 254 caracteres depois da remoção de espaços externos e da conversão para minúsculas.
- O e-mail normalizado é único. Tentativas de cadastro para o mesmo e-mail, inclusive simultâneas, podem criar no máximo uma conta e jamais alteram as credenciais de uma conta existente.
- A senha é obrigatória e aceita de 15 a 128 caracteres, inclusive espaços em qualquer posição, sem exigência de maiúsculas, números ou símbolos. Cada ponto de código Unicode conta como um caractere. Senhas comuns ou conhecidas como comprometidas são recusadas no cadastro, com orientação para escolher outra senha.
- A interface exige que a confirmação corresponda à senha digitada. Os campos de senha e confirmação começam ocultos e permitem mostrar e ocultar o valor.
- Após criar e persistir a conta, o sistema autentica o estudante automaticamente e abre a área autenticada. Se a gravação falhar, o estudante continua sem autenticação e recebe uma mensagem de que o cadastro não foi concluído.

### Entrada e sessão

- Um estudante com conta criada pode entrar usando o e-mail, com a mesma normalização do cadastro, e a senha. Credenciais válidas dão acesso à área autenticada. E-mail sem conta e senha incorreta mantêm o estudante sem acesso.
- A sessão permanece válida ao recarregar a página ou reabrir o mesmo navegador enquanto os limites de validade forem respeitados.
- O backend encerra a sessão ao atingir 60 minutos de inatividade ou 24 horas desde a autenticação, o que ocorrer primeiro. Para o limite de inatividade, conta o uso autenticado iniciado pelo estudante. Requisições automáticas em segundo plano não prolongam a sessão.
- A interface oferece a ação de sair. O backend invalida a sessão encerrada, inclusive para solicitações que ainda apresentem a credencial dessa sessão.
- A interface redireciona o estudante à tela de entrada ao acessar uma página privada sem sessão válida. O backend recusa solicitações à API privada sem autenticação válida.
- A interface de entrada informa que o MVP não oferece recuperação de senha e que esquecer a senha pode impedir o acesso aos registros.

### Proteção dos dados

- O backend exige autenticação para acessar recursos privados e verifica a titularidade em cada operação sobre dados privados. A conta autenticada determina o titular dos dados que o estudante cria.
- Sem autenticação válida ou quando o recurso privado pertence a outra conta, o backend recusa a operação sem divulgar dados privados nem produzir a alteração solicitada.
- As senhas são armazenadas de forma segura, com solução consolidada, e ficam fora das respostas da API, dos logs e do código versionado.
- Para entradas rejeitadas por e-mail sem conta ou senha incorreta, a interface e a API apresentam a mesma resposta pública de credenciais inválidas. O backend evita diferenças sistemáticas no tempo de resposta que indiquem a existência da conta. Quando o cadastro é recusado por duplicidade, a resposta pública é genérica e evita identificar o e-mail como já cadastrado. O resultado de um cadastro bem-sucedido inclui o acesso automático, uma diferença residual em relação a um cadastro recusado.
- O backend limita tentativas de entrada e cadastro. Ao atingir o limite aplicável, recusa novas tentativas temporariamente sem criar conta ou iniciar sessão e apresenta uma resposta que orienta a tentar mais tarde, sem confirmar a existência de uma conta. O planejamento define os limiares, as janelas, os critérios de aplicação e quando uma nova tentativa é permitida.
- Em produção, a interface e a API são disponibilizadas por HTTPS. Credenciais, identificadores de sessão e dados privados trafegam somente pelo canal protegido. Requisições por HTTP não podem processar operações de autenticação nem entregar dados privados.

## Fora do escopo

- Confirmação de e-mail, recuperação de senha, OAuth, MFA e a opção “Lembrar de mim”. A ausência de recuperação de senha está registrada no [escopo do MVP](../../docs/mvp-scope.md).
- Catálogo, rotina, histórico, resultados e revisões, tratados nos itens próprios do backlog. A SF-005 estabelece a regra de titularidade para esses módulos.

## Decisões para o planejamento técnico

O planejamento definirá o mecanismo de autenticação com Spring Security, a proteção das credenciais, a fonte e a atualização da lista de senhas recusadas, o tratamento da indisponibilidade dessa consulta e a política de limitação de tentativas. A verificação de HTTPS em ambiente de produção se conecta à preparação da entrega na SF-014. [ADR 001](../../docs/adr/001-definicao-da-stack.md#4-decisão) · [Product Backlog](../../docs/product-backlog.md#preparação-e-validação-da-entrega)

Referências para a política de senhas, limitação, respostas públicas e validade da sessão. [NIST SP 800-63B-4](https://pages.nist.gov/800-63-4/sp800-63b.html#passwordver) · [OWASP Authentication Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Authentication_Cheat_Sheet.html) · [OWASP Session Management Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html)

## Critérios de aceitação e verificações previstas

| ID | Resultado verificável | Verificação prevista |
| --- | --- | --- |
| SF-005-CA-01 | Um cadastro válido cria uma conta com e-mail normalizado e dá acesso imediato à área autenticada, inclusive para e-mails de domínios distintos e sem etapa de confirmação de e-mail. | Cadastrar contas pela interface com PostgreSQL, incluindo maiúsculas e espaços externos no e-mail. Conferir o valor persistido e o acesso efetivo a um recurso protegido sem uma segunda entrada. |
| SF-005-CA-02 | Dados inválidos, senha recusada, cadastro duplicado e falha de gravação deixam o cliente sem autenticação e não criam ou alteram contas. Para cadastros simultâneos com o mesmo e-mail normalizado, no máximo um cria conta. | Testar e-mail ausente, inválido e com 254 e 255 caracteres após normalização. Testar senhas ausentes e com 14, 15, 128 e 129 caracteres, inclusive Unicode e espaços, além de senhas comuns e comprometidas de tamanho válido. Usar uma lista controlada no teste. Enviar cadastros duplicados sequenciais e simultâneos e simular falha de gravação. Conferir estados da conta e da autenticação. |
| SF-005-CA-03 | E-mail e senha válidos dão acesso à área autenticada. E-mail sem conta e senha incorreta deixam o cliente sem acesso. | Testar login válido com variação de maiúsculas e espaços externos no e-mail. Testar senha com espaços preservados e verificar que a senha alterada pela remoção desses espaços é recusada. Testar e-mail sem conta e senha incorreta, conferindo a recusa no backend. |
| SF-005-CA-04 | A senha é persistida em formato protegido pela solução adotada. O valor informado fica ausente das respostas, dos logs da aplicação e do código versionado. | Inspecionar a configuração de armazenamento e, com senha de teste, conferir o valor persistido, as respostas e os logs gerados no cadastro e na entrada. Revisar os arquivos da entrega. |
| SF-005-CA-05 | A interface redireciona para a entrada ao abrir página privada sem sessão válida. A API recusa a operação sem divulgar dados privados. | Abrir uma página privada e chamar diretamente a API sem sessão, com sessão expirada e após logout. Verificar o redirecionamento da interface, a recusa da API e a ausência de dados privados. |
| SF-005-CA-06 | Uma conta autenticada pode operar sobre seus próprios dados privados. Outra conta não pode consultá-los nem alterá-los. | Verificar a autorização no backend com duas contas distintas. Usar dados de teste na SF-005 e repetir com recursos reais nos módulos que os entregarem. Conferir a ausência de dados na resposta de recusa e a ausência de alteração no armazenamento. |
| SF-005-CA-07 | A interface de entrada explica a ausência de recuperação de senha no MVP e sua consequência para o acesso. | Inspecionar a tela de entrada e conferir a presença e o sentido do aviso. |
| SF-005-CA-08 | A sessão continua válida entre recargas e reaberturas do navegador e expira pelo primeiro limite atingido, 60 minutos sem atividade do estudante ou 24 horas desde a autenticação. | Recarregar e reabrir o navegador com sessão válida. Verificar no backend o acesso imediatamente antes e a recusa ao atingir cada limite, incluindo atividade recente antes do limite absoluto e apenas requisições automáticas no cenário de inatividade. |
| SF-005-CA-09 | A interface exige confirmação de senha coincidente e permite controlar a visibilidade dos dois campos. | Conferir que os valores começam ocultos e permanecem intactos ao mostrar e ocultar. Testar confirmação ausente, divergente e coincidente. |
| SF-005-CA-10 | O login trata e-mail sem conta e senha incorreta com respostas públicas equivalentes. Uma recusa de cadastro por duplicidade não confirma a existência de conta. A limitação também não revela essa informação. | Comparar mensagem, código HTTP, formato da resposta e comportamento temporal para falhas equivalentes de login com contas de teste existentes e inexistentes. Conferir a resposta genérica do cadastro duplicado e as respostas ao atingir limites. |
| SF-005-CA-11 | Quando os limites de entrada ou cadastro são atingidos, o backend recusa tentativas temporariamente sem iniciar sessão ou criar conta. O fluxo volta a aceitar tentativas conforme a política definida. | Exceder o limite de cada fluxo em ambiente de teste, verificar a recusa e a ausência de efeitos, e repetir após o prazo de liberação definido no planejamento. |
| SF-005-CA-12 | Em produção, HTTPS protege a interface, a API e o tráfego de autenticação. HTTP não processa operações de autenticação nem fornece dados privados. | Verificar a configuração e o comportamento no ambiente de produção com dados de teste. Confirmar o funcionamento por HTTPS e a recusa ou o redirecionamento seguro por HTTP. |
| SF-005-CA-13 | O comando de sair invalida a sessão no backend e o estudante precisa se autenticar novamente para acessar recursos privados. | Sair pela interface e verificar que uma nova solicitação com a credencial da sessão encerrada é recusada pelo backend. Confirmar que uma nova entrada válida volta a dar acesso. |

As verificações estão previstas para a implementação e a preparação da entrega. A verificação com recursos reais de catálogo, rotina e resultados depende da entrega desses módulos. O plano deve registrar os limites de tentativas e as condições de comparação das respostas antes da execução dos respectivos testes.
