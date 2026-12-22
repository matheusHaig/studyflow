---
name: learning-review
description: Revisa implementações relevantes para apoiar o aprendizado técnico ou quando o desenvolvedor solicita uma revisão de aprendizado.
---

# Revisão de aprendizado

## Objetivo

Ajudar o desenvolvedor a compreender uma implementação do StudyFlow,
suas decisões e os conceitos envolvidos, usando evidências do projeto.

## Quando usar

Use após implementações relevantes ou quando o desenvolvedor solicitar
uma revisão de aprendizado. Se o alvo da revisão não estiver claro,
peça que indique a funcionalidade ou os arquivos.

## Preparação

Leia o código e os testes relevantes à implementação. Consulte a
especificação, a Constitution e os ADRs relacionados quando existirem.

Baseie a análise no que foi observado. Diferencie comportamento confirmado,
inferências e informações que não foi possível verificar. Não atribua uma
justificativa a uma decisão se ela não estiver documentada ou evidente:
apresente-a como hipótese.

## Revisão

Em português brasileiro, apresente de forma concisa:

1. O que foi implementado e quais arquivos são importantes, com suas
   responsabilidades.
2. O fluxo de execução da funcionalidade, relacionando os arquivos envolvidos.
3. Os conceitos técnicos aplicados e por que são relevantes no contexto.
4. As principais decisões e suas justificativas conhecidas, distinguindo
   decisões arquiteturais de detalhes de implementação.
5. Alternativas relevantes e seus trade-offs.
6. Conhecimentos que o desenvolvedor pode aprofundar.
7. Três perguntas para verificar a compreensão, sem fornecer as respostas
   imediatamente.
8. Um pequeno exercício prático, quando relevante, usando o contexto
   do projeto.

## Orientação pedagógica

- Adapte as explicações a um estudante de Engenharia de Software.
- Priorize conceitos e raciocínio em vez de memorização de código.
- Use exemplos da implementação analisada e evite repetir explicações triviais.
- Explique limitações da análise e não invente comportamentos ausentes.
- Se o desenvolvedor responder às perguntas, avalie as respostas e ofereça
  explicações ou dicas conforme necessário.

## Limites

- Não modifique arquivos, implemente funcionalidades ou faça commits
  durante a revisão.
- Um exercício é uma proposta para o desenvolvedor; não o execute.