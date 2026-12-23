# SF-002 — Plano da base do frontend

**Estado:** aprovado pelo responsável pelo projeto em 23/12/2026, por mensagem nesta conversa.

## Objetivo e escopo

Implementar a [especificação aprovada](spec.md): criar uma base Angular reproduzível, com build, teste inicial e instruções. A SF-002 não depende da SF-001. Funcionalidades, integração com API e CI permanecem fora do escopo.

## Decisões técnicas propostas

| Tema | Proposta e justificativa |
|---|---|
| Local | Criar um único workspace e aplicação em `frontend/`, separado de `backend/` no monorepo. |
| Angular | Usar o Angular CLI 21.2.0 já instalado, conforme as instruções da Skill `angular-developer` para uma instalação existente. Confirmar a versão exata gerada e as dependências antes de documentá-las; Angular 21 está na tabela de versões suportadas. |
| Node e npm | Usar Node.js 24.14.0 e npm 11.9.0, identificados no ambiente. Node 24.14.0 atende à faixa de compatibilidade do Angular 21. Documentar os requisitos e as versões efetivamente verificadas. |
| TypeScript | Usar a versão compatível gerada pelo CLI, dentro da faixa `>=5.9.0 <6.0.0` para Angular 21, e registrar a versão instalada. |
| Geração | Usar CLI com aplicação standalone, verificação estrita, CSS, testes, npm, sem SSR e sem repositório Git aninhado. A estrutura criada será revisada para respeitar o `AGENTS.md` da raiz. |
| Teste | Usar o teste inicial e o runner gerados pelo CLI, sem trocar de ferramenta sem necessidade. Confirmar a execução de pelo menos um teste e usar execução única, sem modo de observação. |
| Dependências | Versionar `package-lock.json` para reproduzir a instalação com `npm ci`. Tailwind é uma direção aprovada no ADR, mas fica para quando houver necessidade de estilização. |

A documentação oficial relaciona [versões compatíveis](https://angular.dev/reference/versions) e descreve a [configuração de testes](https://angular.dev/guide/testing). As versões de pacotes e o comando efetivo serão conferidos novamente durante a implementação; acesso ao registro npm será necessário.

O CLI instalado aceita `--ai-config=agents`, conforme `ng.cmd new --help`. A Skill `angular-new-app` pede essa opção: o arquivo gerado será lido e qualquer conflito com as instruções do projeto será apresentado ao responsável antes da parte afetada. Não se prevê instalação global adicional. A Skill também pede autorização para iniciar a aplicação; este plano não inclui iniciar o servidor.

## Tarefas

1. **T001 — Preparação:** conferir branch, alterações existentes, acesso ao registro npm, Node, npm e CLI; criar uma branch para a atividade se necessário, sem sobrescrever trabalho existente. Resultado: condições e bloqueios registrados.
2. **T002 — Inicialização:** gerar `frontend/` pelo CLI existente, sem inicializar outro repositório e sem commit. Conferir configurações, instruções geradas e lockfile; não acrescentar funcionalidades. Resultado: aplicação inicial e teste disponíveis.
3. **T003 — Documentação:** acrescentar ao README os pré-requisitos, versões, instalação e comandos de teste e build. No PowerShell deste ambiente, usar `npm.cmd`, pois `npm.ps1` é bloqueado pela política de execução; incluir comandos usuais para POSIX. Resultado: passos reproduzíveis e claros.
4. **T004 — Validação:** executar instalação, teste e build, conferir evidências e repetir os passos em checkout limpo que inclua as alterações ainda não commitadas, sem alterar o trabalho existente. Registrar resultados e limitações por critério na especificação ou neste plano. Resultado: critérios avaliados com evidências.

## Verificações por critério

| Critério | Verificação planejada |
|---|---|
| SF-002-CA-01 | Comparar README, `package.json`, lockfile e saída de versões com Node, npm, Angular e TypeScript efetivamente usados. |
| SF-002-CA-02 | Executar os comandos documentados de instalação, teste em execução única e build; registrar número de testes, falhas e resultado do build. |
| SF-002-CA-03 | Em checkout limpo sem `node_modules` ou artefatos de build e contendo as alterações da entrega, repetir as instruções; registrar ambiente, versões e resultados. |

Comandos confirmados após geração: `npm ci`, `npm test -- --watch=false` e `npm run build` em `frontend/`; no PowerShell deste ambiente, substituir `npm` por `npm.cmd`.

## Limitações e riscos

- O sandbox bloqueou acesso ao registro npm e a resolução de caminhos pelo compilador. Instalação, testes e build passaram com execução autorizada fora do sandbox.
- Os testes iniciais verificam apenas a base gerada, não as funcionalidades ou a integração com a API.
- A compatibilidade documentada não comprova que a instalação e o build funcionam neste ambiente; isso será verificado na execução.

## Evidências da implementação — 23/12/2026

T001 a T004 executadas na branch `sf-002-frontend-foundation`, criada a partir da branch local da SF-001. As alterações locais preexistentes foram preservadas. Não houve commit, push ou atualização de Issue/Project.

- Gerado pelo CLI 21.2.0: `ng.cmd new studyflow-frontend --directory=frontend --standalone --strict --style=css --routing=false --ssr=false --skip-git --skip-install --package-manager=npm --ai-config=agents --interactive=false`.
- Lidas as instruções geradas em `frontend/AGENTS.md`. Aplicado `OnPush` ao componente inicial, conforme essas instruções. Preservados o exemplo e os dois testes iniciais do CLI.
- Instalação inicial: `npm.cmd install --cache ../.npm`, com 469 pacotes instalados. A instalação resolveu versões de correção mais recentes dentro das faixas geradas: Angular Core 21.2.28, CLI local 21.2.34, TypeScript 5.9.3 e Vitest 4.1.12; registradas no lockfile.

| Critério | Resultado e evidência |
|---|---|
| SF-002-CA-01 | Atendido: README documenta Node 24.14.0, npm 11.9.0 e versões Angular/TypeScript, confirmadas por `npm.cmd ls @angular/core @angular/cli typescript vitest --depth=0`, configurações e lockfile. |
| SF-002-CA-02 | Atendido: reinstalação `npm.cmd ci --cache ../.npm --offline --no-audit` passou; `npm.cmd test -- --watch=false` passou com 2 testes, sem falhas; `npm.cmd run build` passou e gerou `dist/studyflow-frontend`, bundle inicial de 122,60 kB, dentro dos limites configurados. |
| SF-002-CA-03 | Atendido no Windows: extração limpa de `git archive --format=zip HEAD`, acrescida dos fontes novos da entrega e README, em `.npm/sf002-clean`, inicialmente sem `node_modules`, `.angular` ou `dist`. Instalação com `npm.cmd ci` usando `--offline --no-audit` e o cache populado pela instalação inicial; depois os mesmos comandos de teste e build passaram (2 testes, 0 falhas). A cópia não depende de CLI global para teste/build. |

`git diff --check` passou; Git informou apenas conversão de finais de linha. Dependências, build e cópia de validação estão ignorados pelo Git. A cópia limpa foi preparada sem modificar o índice ou fazer commits.

### Pendências e limites da validação

- `npm audit --json` reportou **18 alertas: 13 moderados e 5 altos**, incluindo dependências transitivas de ferramentas de build e CLI. Algumas propostas do npm exigem mudança de versão principal; não foram aplicadas correções automáticas nem `--force`. A avaliação e correção dessas dependências permanece pendente; a entrega não deve ser interpretada como livre de vulnerabilidades.
- Linux/macOS, navegador real e auditoria AXE não foram verificados. Os testes usam Vitest com DOM simulado; não comprovam compatibilidade visual ou acessibilidade completa do exemplo gerado.
- O servidor de desenvolvimento não foi iniciado, conforme o plano. A instalação na cópia limpa usou cache local completo; não comprova disponibilidade do registro npm em outra máquina.
