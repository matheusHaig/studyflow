# SF-002 — Preparar a base do frontend

**Estado:** aprovado.

**Aprovação humana:** responsável pelo projeto, em 23/12/2026, por mensagem nesta conversa.

## Objetivo e escopo

Preparar uma base Angular com TypeScript e npm, reproduzível em um checkout limpo, para o desenvolvimento das primeiras telas e futura integração com a API. A atividade não possui dependências de entrega no backlog e pode avançar independentemente da SF-001.

A entrega compreende a inicialização da aplicação, um teste inicial e instruções para instalar dependências, executar o teste e gerar o build. A escolha das versões compatíveis e os detalhes de inicialização serão definidos no planejamento, antes da implementação.

## Critérios de aceitação e verificações previstas

| ID | Critério de aceitação | Verificação prevista |
|---|---|---|
| SF-002-CA-01 | As versões de Node.js, npm, Angular e TypeScript utilizadas e os comandos necessários estão documentados. | Comparar a documentação com a configuração do projeto e as versões efetivamente utilizadas. |
| SF-002-CA-02 | O frontend pode instalar suas dependências e executar o teste inicial e o build por meio dos comandos documentados. | Executar os comandos documentados e registrar os resultados do teste e do build. |
| SF-002-CA-03 | As instruções permitem instalar dependências, executar o teste inicial e gerar o build em um checkout limpo. | Repetir os comandos em checkout limpo, registrar versões e resultados e informar qualquer limitação do ambiente. |

As verificações e suas limitações estão registradas nas [evidências da implementação](plan.md#evidências-da-implementação--23122026).

## Fora do escopo

- Funcionalidades de negócio, telas do MVP e integração efetiva com a API.
- Configuração de CI, pertencente à SF-004.
- Adoção antecipada de dependências ou infraestrutura sem necessidade para esta atividade.

## Referências e limitações

- [Product Backlog](../../docs/product-backlog.md): objetivo, ausência de dependências e condições gerais de conclusão.
- [ADR 001](../../docs/adr/001-definicao-da-stack.md): Angular com TypeScript, npm e monorepo.
- A Issue correspondente no GitHub estava inacessível neste ambiente. Em 23/12/2026, o responsável confirmou nesta conversa que seus critérios coincidem com os deste documento; não houve conferência direta da Issue.
