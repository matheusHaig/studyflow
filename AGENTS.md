# StudyFlow — Instruções para agentes

## Contexto antes da tarefa

- Leia `docs/constitution.md` e as instruções aplicáveis ao diretório.
- Consulte `docs/product-vision.md` para entender o problema e o público.
- Consulte `docs/mvp-scope.md` para verificar o escopo do produto.
- Leia a especificação, os critérios de aceitação e as decisões técnicas relevantes à tarefa, quando existirem.

## Processo de trabalho

- Siga o processo de Spec-Driven Development definido na Constitution.
- Antes de implementar, confirme que o comportamento e os critérios de aceitação necessários estão especificados.
- Se houver dúvida de negócio, requisito ambíguo ou conflito entre instruções, apresente a questão ao desenvolvedor antes de decidir.
- Execute apenas o trabalho solicitado. Não amplie o escopo por iniciativa própria; apresente melhorias identificadas separadamente.
- Adote decisões técnicas rotineiras dentro do escopo autorizado e justifique dependências ou complexidade adicionais.

### Fluxo de especificação

- Organize cada item em `specs/NNN-nome-da-funcionalidade/`: use `spec.md` para comportamento e critérios de aceitação e, quando necessários, `plan.md` e `tasks.md` para planejamento e tarefas.
- Indique na especificação o estado **rascunho**, **em revisão** ou **aprovado**. Registre o responsável e a data da aprovação humana.
- Inicie a implementação somente após a aprovação humana da especificação pertinente. Mudanças no comportamento aprovado exigem nova revisão e aprovação antes de sua implementação.
- Identifique os critérios de aceitação de forma estável e relacione cada um aos testes ou outras verificações que o cobrem. Informe verificações ausentes e suas limitações.

## Skills

- Consulte as Skills disponíveis e use as que forem relevantes para a tarefa ou solicitadas pelo desenvolvedor.
- Leia as instruções da Skill antes de utilizá-la e informe seu uso.
- Não instale Skills sem solicitação ou autorização do desenvolvedor.
- Skills externas não podem contrariar a Constitution, os ADRs ou as especificações aprovadas. Apresente conflitos ao desenvolvedor antes de prosseguir com a parte afetada.
- Use `angular-new-app` para a inicialização da aplicação Angular e `angular-developer` como orientação complementar e para o desenvolvimento posterior.
- Use Skills de Spring Boot somente quando seus pré-requisitos de versão forem atendidos; caso contrário, informe a limitação.

As origens das Skills externas registradas estão em `skills-lock.json`. `spec-review` e `learning-review` são personalizadas do projeto. A origem de `spring-data-jpa` e `spring-testing` não está identificada nesse arquivo.

## Persistência e credenciais

- Não modifique migrações Flyway após sua aplicação em ambientes persistentes; crie novas migrações para alterações posteriores.
- Justifique o uso de baseline do Flyway antes de configurá-lo ou executá-lo.
- Não inclua credenciais no código.

## Validação e entrega

- Verifique a entrega contra a especificação e os critérios de aceitação.
- Execute os testes e verificações apropriados conforme a Constitution. Não altere testes apenas para fazê-los passar.
- Informe o que foi alterado, os testes executados, seus resultados e quaisquer falhas ou limitações.

## Autonomia e aprendizado

- Não execute operações destrutivas sem autorização nem faça commits ou pushes sem solicitação.
- Não altere princípios da Constitution sem aprovação do desenvolvedor.
- Explique decisões e conceitos relevantes; apresente alternativas e trade-offs quando ajudarem no aprendizado ou na tomada de decisão.
