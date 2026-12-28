# Product Backlog do MVP — StudyFlow

**Estado do backlog:** aprovado pelo responsável pelo projeto.

## Contexto e escopo

O MVP ajuda estudantes que se preparam para vestibulares de forma autônoma a organizar a semana, acompanhar resultados e dificuldades e decidir quais assuntos revisar. O primeiro incremento utilizável reúne conta, catálogo e rotina semanal. A jornada completa conecta o registro de questões às decisões de revisão e será avaliada em um teste exploratório com uma estudante.

A [visão do produto](product-vision.md) orienta a experiência e as hipóteses. O [escopo do MVP](mvp-scope.md) delimita as funcionalidades e a validação inicial. A [Constitution](constitution.md) e o [AGENTS.md](../AGENTS.md) definem o fluxo de especificação, aprovação e verificação. O [ADR 001](adr/001-definicao-da-stack.md) define Angular com TypeScript e Java 21 com Spring Boot em um monorepo, com adoção incremental das tecnologias complementares.

Na elaboração deste backlog, frontend e backend ainda não estavam inicializados. Os artefatos de [gerenciamento de matérias](../specs/001-subject-management/) estavam vazios e disponíveis para o refinamento do catálogo.

## Convenções

- Os IDs `SF-NNN` são estáveis e independentes da numeração de Issues. As dependências indicam pré-requisitos de entrega. Preparação e refinamento podem ocorrer em paralelo quando couber.
- **High** identifica fundações ou entregas centrais para chegar ao teste do MVP. **Medium** identifica itens que podem entrar depois na sequência e continuam no escopo.
- Os tamanhos são relativos ao esforço e à incerteza, incluindo integração e testes. O detalhamento de implementação pertence a `tasks.md`.
- Para cada funcionalidade, a conclusão requer especificação aprovada por uma pessoa, critérios ligados a testes ou verificações, resultados registrados e limitações informadas. A entrega contempla interface, API, persistência quando necessária e testes proporcionais ao risco. Operações sobre dados privados exigem autorização verificada no backend.
- Um **Sim** na coluna de especificação indica que o comportamento precisa de aprovação funcional antes da implementação. Quando indicado, o comportamento pode ser tratado em uma extensão revisada da especificação do módulo. Itens técnicos podem exigir plano ou decisão técnica.

## Fundação técnica

| ID e título | Módulo | Tipo | Prioridade | Tamanho | Descrição | Objetivo | Dependências | Condições gerais de conclusão | Especificação funcional própria |
|---|---|---|---|---|---|---|---|---|---|
| **SF-001 — Preparar a base do backend** | Backend | Task | High | M | Definir versões compatíveis e preparar Java 21, Spring Boot e Maven no monorepo. | Ter uma base reproduzível para desenvolver e testar a API. | — | Versões e comandos registrados. Build e teste inicial executáveis. | Não |
| **SF-002 — Preparar a base do frontend** | Frontend | Task | High | M | Definir versões compatíveis e preparar Angular, TypeScript e npm. | Ter uma base reproduzível para as primeiras telas e a integração com a API. | — | Versões e comandos registrados. Build e teste inicial executáveis. | Não |
| **SF-003 — Preparar PostgreSQL e migrações locais** | Persistência e ambiente local | Task | High | M | Disponibilizar PostgreSQL via Docker Compose e preparar a configuração de persistência e Flyway para os primeiros módulos. | Permitir desenvolvimento e verificação em um banco reproduzível. | SF-001 | Banco local sobe conforme instruções. Backend conecta e Flyway valida a inicialização em banco limpo. Valores sensíveis ficam fora do repositório. | Não |
| **SF-004 — Automatizar builds e testes** | Qualidade e CI | Task | High | M | Configurar GitHub Actions para verificar frontend e backend, com PostgreSQL quando os testes de integração precisarem dele. | Detectar regressões antes da integração na branch principal. | SF-001, SF-002, SF-003 | O fluxo executa builds e testes, sinaliza falhas e permite reproduzir localmente as verificações aplicáveis. | Não |

## Funcionalidades de negócio

| ID e título | Módulo | Tipo | Prioridade | Tamanho | Descrição | Objetivo | Dependências | Condições gerais de conclusão | Especificação funcional própria |
|---|---|---|---|---|---|---|---|---|---|
| **SF-005 — Criar conta e acessar o StudyFlow** | Conta e segurança | Feature | High | L | Entregar cadastro e acesso com e-mail e senha. Definir as regras de acesso e a proteção dos dados de cada conta com Spring Security na especificação e no planejamento. | Permitir que cada estudante acesse seus próprios dados. | SF-001, SF-002, SF-003 | Cadastro e acesso funcionam. Senhas têm armazenamento seguro. Testes cobrem credenciais inválidas e acesso indevido. A interface informa a ausência de recuperação de senha no MVP. | Sim |
| **SF-006 — Consultar e personalizar matérias e assuntos** | Catálogo de estudos | Feature | High | L | Disponibilizar listas iniciais e permitir adicionar e editar itens próprios. | Dar ao estudante um catálogo para organizar a rotina e registrar estudos e resultados. | SF-005 | Listas iniciais disponíveis. Criação e edição de itens próprios verificadas. Assuntos pertencem à matéria correta e alterações respeitam a titularidade. | Sim. Aproveitar `001-subject-management`. |
| **SF-007 — Organizar a rotina semanal recorrente** | Rotina | Feature | High | M | Permitir distribuir uma ou mais matérias por dia e ajustar a distribuição semanal. | Permitir ao estudante montar e reorganizar sua semana. | SF-006 | A distribuição é salva, pode ser consultada e alterada e representa uma rotina recorrente. | Sim |
| **SF-008 — Registrar estudos realizados** | Histórico de estudos | Feature | Medium | M | Registrar o assunto estudado e a data, separadamente da rotina. | Preservar o histórico quando o planejamento muda. | SF-007 | Assunto e data são registrados. Alterar a rotina preserva os registros existentes, com verificação desse comportamento. | Sim |
| **SF-009 — Registrar conjuntos de questões e dificuldades** | Resultados | Feature | High | L | Registrar conjuntos com identificação, data e tempo opcional, além de questões e acertos por matéria e, quando conhecido, por assunto. Permitir criar um assunto da matéria selecionada durante o registro e informar dificuldade opcional e independente por matéria e assunto. | Transformar simulados e listas em resultados que ajudem o estudante a decidir o que revisar. | SF-006 | Totais por matéria e conjunto derivam dos registros. A seleção de assuntos respeita a matéria. Resultados sem assunto são aceitos. As avaliações opcionais são preservadas por conjunto nos níveis fácil, médio e difícil. | Sim |
| **SF-010 — Classificar questões sem assunto** | Resultados | Feature | Medium | M | Transferir quantidades de questões e acertos sem assunto para um assunto da matéria correspondente. | Completar a classificação conforme o estudante identifica os assuntos. | SF-009 | A transferência preserva totais e evita contagem duplicada. Testes cobrem transferências válidas e inválidas. A consulta indica quando ainda há resultados sem assunto. | Sim. Pode estender a especificação de resultados. |
| **SF-011 — Consultar resultados e marcar assuntos para revisão** | Acompanhamento e revisão | Feature | High | L | Oferecer consulta simples de resultados e dificuldades por matéria e assunto e permitir marcar e desmarcar assuntos para revisão. | Ajudar o estudante a decidir o próximo estudo e acompanhar o que quer revisar. | SF-008, SF-009 | A consulta apresenta questões e acertos em conjunto e sinaliza resultados sem assunto. A marcação independe da dificuldade e permanece até remoção manual, inclusive após registrar um estudo. | Sim |
| **SF-012 — Excluir ou ocultar itens próprios do catálogo** | Catálogo e preservação do histórico | Feature | Medium | M | Permitir excluir itens próprios sem registros vinculados e ocultar itens que possuem vínculos, preservando o histórico. | Manter o catálogo útil e preservar as informações já registradas. | SF-006, SF-007, SF-008, SF-010, SF-011 | Exclusão e ocultação respeitam titularidade e vínculos definidos na especificação. Testes cobrem itens com e sem vínculos e preservação dos registros. | Sim. Pode estender a especificação de catálogo. |

## Preparação e validação da entrega

| ID e título | Módulo | Tipo | Prioridade | Tamanho | Descrição | Objetivo | Dependências | Condições gerais de conclusão | Especificação funcional própria |
|---|---|---|---|---|---|---|---|---|---|
| **SF-013 — Verificar a jornada integrada do MVP** | Qualidade e segurança | Task | High | M | Verificar a jornada e as integrações com maior risco, incluindo isolamento entre contas, consistência dos resultados e preservação do histórico. | Confirmar que as funcionalidades trabalham juntas antes do teste com a estudante. | SF-004, SF-007, SF-008, SF-009, SF-010, SF-011, SF-012 | Jornada executada com dados de teste. Evidências ligadas aos critérios aprovados. Falhas relevantes corrigidas ou registradas para decisão do responsável. | Não. Usa as especificações aprovadas. |
| **SF-014 — Preparar ambiente e instruções para o teste** | Entrega e infraestrutura | Task | High | M | Disponibilizar a versão candidata no ambiente acordado, configurar banco, migrações e segredos e documentar o acesso e a execução. | Dar à estudante um ambiente utilizável para o primeiro teste. | SF-004, SF-013 para disponibilizar a versão candidata | Versão identificada. Acesso e fluxo básico verificados no ambiente escolhido. Instruções e limitações conhecidas registradas. | Não |
| **SF-015 — Conduzir o teste exploratório do MVP** | Validação de produto | Task | High | S | Observar a estudante montar a rotina, registrar um conjunto de questões e marcar ou consultar assuntos para revisão. | Identificar dificuldades de uso e obter evidências para priorizar ajustes. | SF-014 | Sessão realizada. Observações e dificuldades registradas. Possíveis ajustes encaminhados para decisão do responsável. | Não. Requer roteiro de teste. |

## Ordem recomendada e justificativas

1. **Fundação.** SF-001 e SF-002 podem avançar em paralelo. SF-003 vem após SF-001. SF-004 pode avançar em paralelo com a primeira funcionalidade assim que as bases estiverem disponíveis.
2. **Primeiro incremento utilizável.** SF-005 → SF-006 → SF-007. A conta estabelece a titularidade antes de gravar dados privados. Catálogo e rotina entregam a primeira jornada utilizável.
3. **Resultados e revisão.** SF-008 e SF-009 podem avançar em paralelo após suas dependências. SF-010 depende de SF-009. SF-011 pode avançar após SF-008 e SF-009 enquanto SF-010 é desenvolvido. Aceitar resultados sem assunto permite registrar e consultar resultados antes de completar a classificação.
4. **Preservação e entrega.** SF-012 → SF-013 → SF-014 → SF-015. Implementar exclusão e ocultação após os fluxos que criam vínculos permite conferir a preservação do histórico com os registros reais do MVP. As regras devem orientar o catálogo desde o refinamento. A preparação do ambiente pode começar durante a verificação integrada.

## Decisões pendentes

| Resolver antes de | Decisão a refinar |
|---|---|
| SF-005 | Regras de cadastro e acesso e mecanismo de autenticação. Especificar o comportamento e registrar a solução técnica no planejamento. |
| SF-006 e SF-012 | Conteúdo e origem das listas iniciais e efeitos da ocultação nas seleções e no histórico. |
| SF-010 e SF-011 | Apresentação de dificuldades após reclassificação, informações exibidas por padrão e sinalização de resultados incompletos. |
| SF-014 | Ambiente de acesso da estudante à versão candidata, considerando o formato da sessão, a necessidade de acesso remoto e o custo de operação. |
