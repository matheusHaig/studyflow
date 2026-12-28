# SF-006 — Consultar e personalizar matérias e assuntos

**Estado** — Aprovado.

**Aprovação humana** — Responsável pelo projeto, em 24/12/2026, por mensagem nesta conversa, incluindo a lista inicial e a regra de caracteres de CA-07.

**Revisão de 28/12/2026** — O responsável pelo projeto solicitou a apresentação da biblioteca conforme o [wireframe de Matérias](../../docs/design/references/wireframes/Wireframe%20da%20Biblioteca%20de%20Mat%C3%A9rias.png) e aprovou Favoritas e Recentes durante a sessão, separadas por conta.

## Objetivo

Permitir que o estudante de vestibular consulte um catálogo inicial de matérias e seus assuntos e o complemente com itens próprios. O catálogo fornece as matérias e os assuntos usados para organizar a rotina e registrar estudos e resultados nas entregas seguintes.

## Dependências

- A [SF-005 — Criar conta e acessar o StudyFlow](../005-account-access/spec.md) é a dependência direta. A conta autenticada identifica o titular dos itens próprios e o backend verifica sua permissão em cada operação sobre esses itens.
- A SF-005 depende das bases de backend, frontend e persistência (SF-001, SF-002 e SF-003). A SF-004 apoia a verificação automatizada. [Product Backlog](../../docs/product-backlog.md)
- A SF-007 usa as matérias na rotina e a SF-009 usa matérias e assuntos no registro de questões. A SF-012 define exclusão e ocultação com preservação do histórico. [Product Backlog](../../docs/product-backlog.md#funcionalidades-de-negócio)

## Comportamento

### Consultar o catálogo

- O estudante autenticado consulta as matérias globais e as que cadastrou. Em uma matéria global, vê os assuntos globais e os que ele próprio vinculou à matéria. Em uma matéria própria, vê seus assuntos vinculados a ela.
- O catálogo global é compartilhado, de somente leitura para o estudante e fica disponível desde o primeiro acesso autenticado. A [lista inicial aprovada](#catálogo-inicial) é genérica e inspirada na BNCC e na matriz de referência do ENEM.
- A interface identifica a matéria em consulta, indica quando ela não possui assuntos visíveis e apresenta uma mensagem de indisponibilidade se a consulta falhar.
- A biblioteca apresenta as matérias em grade ou lista com o total de assuntos visíveis de cada uma. Permite buscar pelo nome sem distinguir caixa ou acentos e ordenar pelo nome ou pela quantidade de assuntos. Ao abrir uma matéria, o estudante vê o detalhe e pode voltar à biblioteca.
- O estudante pode marcar e desmarcar favoritas. Recentes mostra as matérias abertas com sucesso, sem repetições, da mais recente para a mais antiga. As duas seleções valem apenas para a conta e sessão atuais na aba. Sobrevivem à recarga da página e são descartadas ao sair, expirar a sessão ou iniciar outro acesso. Não alteram o catálogo global.

### Adicionar e editar itens próprios

- O estudante pode cadastrar matérias próprias e adicionar assuntos próprios tanto a matérias globais quanto a matérias próprias. Cada assunto pertence a uma única matéria.
- O estudante pode editar somente o nome de suas matérias e de seus assuntos. No MVP, a matéria de um assunto e a titularidade dos itens próprios são fixadas na criação. O backend recusa tentativas de alterar qualquer um desses vínculos.
- Depois de salvar, o estudante vê o item criado ou editado na lista correspondente, inclusive ao recarregar o catálogo. A interface informa falhas de gravação. Uma operação recusada ou que falhe antes de concluir a gravação não altera os dados persistidos.

### Validar nomes

- O nome é obrigatório e deve ter de 2 a 100 pontos de código Unicode, inclusive, após a normalização dos espaços. Remover os espaços externos e reduzir cada sequência de espaços internos a um espaço.
- Exigir pelo menos uma letra ou um número. Permitir acentos, pontuação e símbolos, como hífen, parênteses e barra. Recusar controles que não correspondam a espaços normalizáveis. O nome exibido conserva a grafia, as maiúsculas, as minúsculas, os acentos e a pontuação após normalizar os espaços.
- Na criação e na edição, comparar nomes normalizados quanto a espaços e desconsiderar diferenças de maiúsculas, minúsculas e acentos. Na edição, excluir o próprio item da comparação.
- O nome de uma matéria deve ser único entre as matérias globais e as matérias próprias visíveis ao estudante. O nome de um assunto deve ser único entre os assuntos globais e próprios visíveis da mesma matéria. O mesmo nome pode aparecer em matérias diferentes e em itens privados de contas diferentes, desde que cada conta respeite a unicidade no seu catálogo visível.
- O backend aplica os limites e a unicidade também a operações simultâneas. Quando o nome é inválido ou já está em uso no contexto visível, a interface informa o motivo e a operação é recusada.

### Proteger a titularidade

- A conta autenticada determina a titularidade dos itens próprios, inclusive dos assuntos cadastrados em uma matéria global. Só o titular pode consultar e editar esses itens.
- O backend recusa consultas e alterações do catálogo sem sessão válida. Recusa edições de itens globais e consultas, edições ou vínculos diretos com itens privados de outra conta. As recusas não revelam dados privados nem produzem a alteração solicitada, mesmo em chamadas diretas à API.

## Limites desta entrega

- A SF-006 entrega consulta, criação e edição. Exclusão e ocultação ficam na SF-012.
- A SF-009 trata da criação de assuntos dentro do fluxo de registro de questões. A SF-007 trata da seleção de matérias na rotina.

### Avaliação da exclusão e da preservação do histórico

O escopo aprovado do MVP permite ao titular excluir itens próprios sem registros vinculados e ocultar itens vinculados, preservando o histórico. A especificação da SF-012 deve avaliar vínculos diretos e indiretos. Por exemplo, uma matéria pode ter um assunto ligado a um registro de estudo mesmo que o registro não a referencie diretamente. Excluir essa matéria por uma regra que considere apenas vínculos diretos poderia remover o assunto ou quebrar a consulta ao histórico. [Escopo do MVP](../../docs/mvp-scope.md#matérias-e-assuntos) · [Product Backlog](../../docs/product-backlog.md#funcionalidades-de-negócio)

Na SF-006, a edição preserva a identidade do item e seus vínculos no catálogo. Na SF-012, decidir se uma matéria com assuntos próprios sem registros exige remoção prévia dos assuntos, quais vínculos impedem exclusão, como itens ocultos aparecem no histórico, como afetam novas seleções e se seus nomes continuam reservados. Essas decisões podem ser verificadas na SF-012 com os registros reais dos módulos que criam vínculos.

## Catálogo inicial

**Aprovação da lista** — Responsável pelo projeto, em 24/12/2026, por mensagem nesta conversa. O catálogo inicial contém 14 matérias e 56 assuntos. As quatro áreas agrupam a tabela para revisão. Cada linha representa uma matéria global e sua lista completa de assuntos. Redação aparece como matéria para poder ser planejada no catálogo. Inglês e Espanhol ficam separados para permitir que o estudante organize a língua que estuda.

| Área de referência | Matéria | Assuntos iniciais |
| --- | --- | --- |
| Linguagens | Língua Portuguesa | Interpretação de textos · Gêneros textuais · Variação linguística · Literatura brasileira |
| Linguagens | Redação | Estrutura do texto dissertativo-argumentativo · Tese e repertório · Coesão textual · Proposta de intervenção |
| Linguagens | Inglês | Compreensão de textos · Vocabulário em contexto · Conectivos e referências · Leitura de textos verbo-visuais |
| Linguagens | Espanhol | Compreensão de textos · Vocabulário em contexto · Conectivos e referências · Leitura de textos verbo-visuais |
| Linguagens | Arte | Artes visuais · Música · Teatro e dança · Patrimônio e diversidade cultural |
| Linguagens | Educação Física | Esportes e jogos · Danças e lutas · Corpo e identidade · Atividade física e saúde |
| Matemática | Matemática | Razões, proporções e porcentagens · Equações e funções · Geometria plana e espacial · Estatística e probabilidade |
| Ciências da Natureza | Biologia | Células e metabolismo · Genética e evolução · Ecologia · Fisiologia humana |
| Ciências da Natureza | Física | Mecânica · Termologia · Ondas e óptica · Eletricidade e magnetismo |
| Ciências da Natureza | Química | Estrutura da matéria e ligações · Soluções e estequiometria · Energia e reações químicas · Química orgânica |
| Ciências Humanas | História | Colonização e escravidão no Brasil · Império e República no Brasil · Revoluções e industrialização · Guerras mundiais e Guerra Fria |
| Ciências Humanas | Geografia | Cartografia · Clima, relevo e ambiente · População e urbanização · Globalização e geopolítica |
| Ciências Humanas | Filosofia | Conhecimento e argumentação · Ética · Filosofia política · Ciência e tecnologia |
| Ciências Humanas | Sociologia | Cultura e identidade · Trabalho e desigualdades · Estado e cidadania · Movimentos sociais |

A BNCC orienta o agrupamento pelas áreas do Ensino Médio, e a matriz do ENEM orienta a seleção de assuntos a partir das competências e do anexo de objetos de conhecimento. A escolha de matérias, a granularidade dos assuntos e seus nomes são uma proposta para o StudyFlow. [BNCC, etapa do Ensino Médio, seção 5 (MEC)](https://cdn.mec.gov.br/basenacionalcomum.mec.gov.br/images/BNCC_EI_EF_110518_versaofinal_site.pdf#page=462) · [Matriz de Referência do ENEM, competências e anexo (Inep)](https://download.inep.gov.br/download/enem/matriz_referencia.pdf) · [Cartilha de Redação do ENEM 2026 (Inep)](https://www.gov.br/inep/pt-br/centrais-de-conteudo/acervo-linha-editorial/publicacoes-institucionais/avaliacoes-e-exames-da-educacao-basica/a-redacao-do-enem-2026-cartilha-do-a-participante)

## Critérios de aceitação e verificações previstas

| ID | Resultado verificável | Verificação prevista |
| --- | --- | --- |
| SF-006-CA-01 | Contas novas veem o mesmo catálogo global aprovado, com cada assunto na matéria correspondente. | Abrir o catálogo com duas contas sem personalizações e comparar matérias, assuntos e vínculos com a lista aprovada. |
| SF-006-CA-02 | O estudante cria uma matéria própria, edita seu nome e vê o resultado ao recarregar. | Criar e editar pela interface, recarregar a página e conferir o mesmo item com o nome atualizado. |
| SF-006-CA-03 | O estudante cria assuntos próprios em matérias globais e próprias. Cada assunto aparece somente na matéria selecionada. O backend recusa matéria ausente, inexistente ou fora do catálogo visível. | Criar um assunto em cada tipo de matéria, recarregar e conferir a listagem de cada uma. Enviar solicitações com matéria ausente, inexistente ou pertencente a outra conta e verificar que nada foi inserido. |
| SF-006-CA-04 | O titular edita o nome de um assunto próprio, preservando sua identidade e sua matéria. Alterações de matéria ou de titularidade são recusadas pelo backend. | Editar o nome de um assunto, recarregar e conferir identidade, titularidade e matéria. Tentar trocar sua matéria, inclusive por outra matéria visível. Tentar trocar a titularidade de uma matéria e de um assunto. Conferir recusas e dados persistidos. |
| SF-006-CA-05 | A consulta combina os itens globais e os itens próprios. O backend impede acesso e edição de itens privados por outra conta e qualquer edição de itens globais pelo estudante. | Com duas contas, criar matérias e assuntos privados, inclusive sob a mesma matéria global. Conferir que cada conta só vê seus itens privados. Acessar e editar itens da outra conta diretamente pela API, tentar alterar matéria e assunto globais e verificar a ausência de dados privados e alterações. Conferir que o titular de novos itens é sempre a conta autenticada, mesmo se a solicitação incluir outra conta. |
| SF-006-CA-06 | Sem sessão válida, o catálogo fica inacessível e nenhuma operação altera seus itens. | Abrir a interface e chamar diretamente a API de consulta, criação e edição sem sessão e com sessão expirada. Conferir as recusas e o estado persistido. |
| SF-006-CA-07 | Na criação e na edição, nomes de 2 a 100 caracteres após normalizar os espaços são aceitos se atenderem às demais regras. A apresentação preserva grafia, caixa, acentos, números e pontuação. | Exercitar nomes ausentes, só com espaços e com 1, 2, 100 e 101 caracteres após normalização, na interface e na API, para matérias e assuntos. Salvar a entrada `  Química   2 (A/B)  ` e verificar a exibição de `Química 2 (A/B)`. Conferir que entradas recusadas não alteram o catálogo. |
| SF-006-CA-08 | A interface distingue matéria sem assuntos de falha na consulta e informa falha de gravação. | Consultar uma matéria vazia, simular falha de consulta e simular falhas de criação e edição antes de concluir a gravação. Conferir mensagens e dados persistidos. |
| SF-006-CA-09 | Na criação e na edição, nomes equivalentes por espaços, caixa ou acentuação são recusados no mesmo contexto visível, inclusive em operações simultâneas. O nome do próprio item pode ser mantido ou ter sua grafia ajustada. | Testar colisões com item global e item próprio, tanto para matérias quanto para assuntos da mesma matéria. Confirmar a aceitação do mesmo nome de assunto em matérias diferentes e do mesmo nome privado em duas contas, inclusive para assuntos sob a mesma matéria global. Editar um item para manter seu nome ou ajustar sua grafia. Enviar criações ou edições simultâneas que resultariam em duplicidade e conferir que permanece no máximo um item com aquele nome no contexto. |
| SF-006-CA-10 | Nesta entrega, o catálogo oferece apenas consulta, criação e edição. | Conferir na interface e no contrato da API que exclusão e ocultação não estão disponíveis. A SF-012 verifica a preservação do histórico com registros vinculados. |
| SF-006-CA-11 | A biblioteca permite buscar, ordenar, alternar grade e lista e abrir o detalhe. A contagem inclui apenas assuntos visíveis. | `CatalogIT` confere totais com duas contas e matéria vazia. `AccountBrowserIT` verifica a busca, as visualizações, a ordenação, o retorno do foco e a atualização do total. |
| SF-006-CA-12 | Favoritas e Recentes ficam restritas à conta e à sessão da aba. | Verificar inclusão, remoção, ordem, ausência de repetições, recarga e troca de conta com `CatalogSession` e `AccountBrowserIT`. |

Em SF-006-CA-07, contar pontos de código Unicode e verificar também que `C++` e `2²` são aceitos, que `++` é recusado e que controles não normalizáveis são recusados.
