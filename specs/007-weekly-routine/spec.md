# SF-007 — Organizar a rotina semanal recorrente

**Estado** — Aprovado.

**Aprovação humana** — Responsável pelo projeto em 28/12/2026, por mensagem na conversa, incluindo a decisão D01 e o [wireframe do planejador](../../docs/design/references/wireframes/Planejador%20semanal%20de%20estudos%20em%20roxo.png).

## Objetivo e dependências

Permitir que o estudante monte uma distribuição semanal recorrente de matérias e a ajuste conforme sua rotina. Depende da SF-006 para selecionar matérias globais e próprias acessíveis à conta. [Catálogo](../006-subject-catalog/spec.md) · [Backlog](../../docs/product-backlog.md)

## Comportamento

- O estudante autenticado consulta a sua distribuição por dia da semana, inclusive quando ainda não montou a rotina.
- O estudante atribui uma ou mais matérias a um dia e altera a distribuição já salva. A visão semanal reflete a última alteração confirmada e permanece disponível após recarregar e voltar a acessar a conta.
- A distribuição vale para as semanas seguintes até ser alterada. Ela é independente dos registros datados da SF-008. A SF-012 define o tratamento de matérias ocultas.
- A interface informa falhas de consulta e gravação. O backend verifica a sessão, a titularidade e o acesso às matérias selecionadas. Uma alteração recusada preserva a distribuição anterior.

## Decisão aprovada

- **SF-007-D01.** O estudante cria, edita e remove blocos de matérias do catálogo com início e término no dia escolhido. Pode deixar dias vazios e repetir a matéria no mesmo dia ou em dias diferentes. Os horários determinam a ordem. O término deve vir após o início e os blocos de um mesmo dia não podem se sobrepor. Navegar entre semanas ou voltar a hoje exibe a mesma rotina recorrente nas datas correspondentes.

## Critérios e verificações previstas

**Revisão aprovada em 28/12/2026 pelo responsável pelo projeto.** Ajustar o planejador à área visível sem barras de rolagem. Permitir escolher na criação e na edição uma cor por matéria para todos os cartões da conta, inclusive em semanas diferentes.

| Critério | Aceitação | Verificação prevista |
| --- | --- | --- |
| SF-007-CA-01 | Uma conta nova consulta sua semana e associa matérias globais e próprias aos dias escolhidos. A distribuição persiste. | Jornada na interface com várias matérias no mesmo dia, recarga e novo acesso. |
| SF-007-CA-02 | O estudante altera ou remove uma associação e a alteração passa a valer na rotina recorrente. | Editar a rotina, avançar a data de teste para a semana seguinte e conferir a distribuição salva. |
| SF-007-CA-03 | Dias vazios e blocos repetidos são aceitos em horários distintos. A grade exibe os blocos em ordem cronológica e recusa sobreposição e intervalos inválidos. | Criar blocos adjacentes e separados, repetir matérias, tentar sobrepor ou inverter horários e remover o último bloco. Conferir a API e a interface. |
| SF-007-CA-04 | Sessão inválida, acesso a rotina alheia, matéria inacessível ou falha de gravação não expõem dados privados nem aplicam a mudança pedida. | Teste de integração com duas contas e falhas controladas. Conferir feedback na interface. |
| SF-007-CA-05 | Alterar a rotina preserva registros de estudo existentes. | Cobertura integrada com SF-008-CA-02 durante SF-008 e SF-013. |
| SF-007-CA-06 | A grade cabe na janela e todos os cartões continuam acessíveis em telas menores e semanas densas. | Medir a área visível e navegar entre cartões no desktop e celular. |
| SF-007-CA-07 | A cor da matéria vale para todos os seus blocos, persiste após recarga e é privada da conta. | Repetir matéria, trocar cor, recarregar, conferir outras matérias e outra conta. |

Verificações previstas para a implementação. A evidência de CA-05 depende da SF-008.
