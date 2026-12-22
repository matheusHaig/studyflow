# Constitution - StudyFlow

Esta Constitution reúne os princípios que orientam o desenvolvimento do StudyFlow. Eles apoiam a entrega do produto e o aprendizado em Spec-Driven Development e desenvolvimento com agentes de IA.

## 1. Simplicidade e controle de complexidade

- Implementar o necessário para os requisitos atuais, escolhendo a solução mais simples que os atenda.
- Justificar a introdução de abstrações, dependências ou preparação para necessidades futuras com uma necessidade concreta. Registrar a justificativa.
- Não adicionar funcionalidades fora do escopo solicitado.

## 2. Princípios arquiteturais

- Separar claramente as responsabilidades, incluindo entrada da API, regras de negócio e acesso a dados.
- Introduzir interfaces, padrões e outras abstrações quando resolverem um problema concreto; não exigi-los indiscriminadamente.
- Respeitar a stack definida para o projeto e justificar eventuais mudanças.

## 3. Qualidade e organização do código

- Usar nomes claros e organizar unidades de código em torno de responsabilidades compreensíveis.
- Manter regras de negócio identificáveis e evitar sua duplicação desnecessária.
- Seguir as convenções existentes do projeto e usar DTOs nos contratos da API.
- Evitar o uso de `any` no TypeScript e utilizar migrações para alterações no banco de dados.

## 4. Testes e validação

- Testar regras de negócio e cenários relevantes, incluindo entradas ou operações inválidas.
- Executar os testes e demais verificações apropriadas antes de concluir cada tarefa. Informar verificações que não puderem ser executadas e suas limitações.
- Executar os testes relevantes após mudanças para detectar regressões.
- Ao corrigir um defeito de comportamento, adicionar um teste de regressão quando for viável e útil.
- Não alterar testes apenas para fazê-los passar. Não exigir, por enquanto, uma meta percentual de cobertura ou uma suíte de regressão separada.

## 5. Segurança

- Não incluir credenciais ou dados sensíveis no código, em logs ou no controle de versão.
- Armazenar senhas de forma segura, usando soluções consolidadas.
- Verificar a identidade e a permissão do usuário em operações sobre dados privados.
- Validar entradas e apresentar erros sem expor detalhes internos.
- Informar riscos e limitações conhecidos, incluindo a ausência de recuperação de senha no MVP.

## 6. Desenvolvimento com agentes de IA

- Ler as instruções e especificações relevantes antes de realizar uma tarefa.
- Pedir esclarecimento quando uma dúvida de negócio afetar o comportamento esperado.
- Trabalhar no escopo solicitado e justificar dependências ou complexidade adicionais.
- Explicar as decisões técnicas, as verificações realizadas e as limitações, sem ocultar falhas.
- Não executar operações destrutivas sem autorização nem fazer commits ou pushes sem solicitação.
- O responsável pelo projeto mantém as decisões de produto e a validação das entregas; agentes podem tomar decisões técnicas rotineiras dentro do escopo autorizado.

## 7. Versionamento

- Usar uma branch para cada item de trabalho ou conjunto pequeno de alterações relacionadas.
- Verificar as mudanças antes de integrá-las à branch principal. Branches, por si só, não garantem compatibilidade.
- Agrupar mudanças relacionadas em commits compreensíveis e usar mensagens que descrevam a alteração.
- Agentes somente fazem commits ou pushes quando solicitados.

## 8. Processo de desenvolvimento

1. Identificar o objetivo e o escopo do item.
2. Especificar o comportamento e os critérios de aceitação relevantes, em detalhe proporcional à complexidade.
3. Esclarecer dúvidas de negócio antes da implementação.
4. Implementar somente o que foi especificado.
5. Executar as verificações apropriadas e conferir a entrega contra os critérios de aceitação.
6. Atualizar a documentação afetada quando houver mudança de decisão.

## 9. Governança da Constitution

- Discutir e obter aprovação do responsável pelo projeto antes de alterar seus princípios.
- Registrar a justificativa da alteração no histórico de versionamento ou em uma decisão documentada, conforme sua relevância.
- Apresentar ao responsável conflitos entre uma tarefa e estes princípios antes de prosseguir com a parte conflitante.
- Revisar a Constitution quando a experiência mostrar que algum princípio está inadequado.