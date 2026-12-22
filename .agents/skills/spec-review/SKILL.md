---
name: spec-review
description: Revisa especificações funcionais antes do planejamento técnico ou da implementação, identificando lacunas, ambiguidades e conflitos com as decisões do projeto.
---

# Revisão de especificações funcionais

## Objetivo

Avaliar se a especificação está clara, consistente e verificável para
orientar o planejamento técnico. A revisão apoia, mas não substitui,
a validação do desenvolvedor.

## Contexto

Leia a especificação indicada e consulte os documentos de referência
exigidos pelo `AGENTS.MD`, incluindo a Constitution, a visão do produto,
o escopo do MVP e os ADRs relevantes.

Se a especificação não estiver identificada, peça ao desenvolvedor que
informe qual deve ser revisada. Informe se algum documento necessário
estiver ausente ou inacessível.

## Revisão

Avalie, conforme o escopo da funcionalidade:

- Objetivo, atores, ações e resultados esperados.
- Requisitos ambíguos, incompletos ou contraditórios e regras de negócio
  ausentes.
- Cenários principais e alternativos, condições de erro e limites relevantes.
- Critérios de aceitação: clareza, possibilidade de verificação e cobertura
  dos comportamentos relevantes.
- Conformidade com a Constitution, o escopo do MVP e as decisões aprovadas.
- Funcionalidades fora do escopo e complexidade sem necessidade identificada.

Diferencie uma regra ausente de uma regra que pode ser inferida com segurança
dos documentos existentes. Não apresente hipóteses como decisões aprovadas.

## Gravidade

Classifique cada problema pelo impacto na revisão:

- **Alta:** impede uma decisão relevante, a verificação do comportamento
  ou contraria uma decisão aprovada.
- **Média:** pode causar interpretações diferentes ou deixar um cenário
  relevante sem definição.
- **Baixa:** dificulta a compreensão ou manutenção, mas não impede o
  planejamento da funcionalidade.

Explique o motivo da classificação. Não trate automaticamente toda
informação ausente como bloqueadora: considere o escopo e a etapa do trabalho.

## Resultado

Apresente os problemas em ordem de gravidade. Para cada um, informe:

- Trecho ou seção relacionada.
- Problema e possível impacto.
- Pergunta ou sugestão para resolvê-lo, sem decidir pelo desenvolvedor.

Ao final, reúna as perguntas que exigem decisão e apresente um parecer
provisório: **há bloqueios para o planejamento** ou **não foram identificados
bloqueios na revisão realizada**. Informe também lacunas de contexto ou
limitações da análise.

## Limites

- Não tome decisões de negócio sem aprovação do desenvolvedor.
- Não altere a especificação nem implemente código durante a revisão.
- Não declare a especificação definitivamente aprovada: a validação final
  cabe ao desenvolvedor.