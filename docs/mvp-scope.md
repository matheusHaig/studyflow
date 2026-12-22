# Escopo do MVP - StudyFlow

## Objetivo

Ajudar estudantes que se preparam para vestibulares a identificar assuntos para revisão e organizar uma rotina semanal a partir das próprias necessidades. O MVP busca validar se a combinação de planejamento, registro de resultados e marcação de revisões ajuda nessa jornada, sem depender de análises avançadas.

## Público inicial

Estudantes de vestibular que organizam seus estudos de forma autônoma. O primeiro teste será realizado com a estudante que participou da entrevista registrada na visão do produto.

## Funcionalidades essenciais

### Conta individual

- Permitir cadastro e acesso com e-mail e senha.
- Manter os dados de estudo associados à conta do estudante.

### Matérias e assuntos

- Disponibilizar listas iniciais de matérias e respectivos assuntos.
- Permitir que o estudante cadastre matérias e assuntos adicionais e edite itens cadastrados por ele.
- Permitir a exclusão de itens cadastrados pelo estudante quando não houver registros vinculados. Quando houver vínculos, permitir sua ocultação, preservando o histórico.
- Ao associar questões, apresentar apenas os assuntos da matéria selecionada e permitir cadastrar um novo assunto para essa matéria durante o fluxo.

### Rotina e estudos realizados

- Permitir uma rotina semanal recorrente, com uma ou mais matérias por dia e possibilidade de alterar a distribuição.
- Permitir registrar o assunto estudado e a data do estudo, separadamente da rotina. Alterações na rotina não modificam esses registros.

### Conjuntos de questões e resultados

- Permitir registrar simulados, listas e outros conjuntos de questões resolvidas.
- Exigir um nome ou identificação e a data de resolução; permitir informar o tempo total gasto opcionalmente.
- Registrar quantidades de questões e acertos associadas a uma matéria e, opcionalmente, a um assunto dessa matéria. O conteúdo individual das questões não será armazenado.
- Calcular os totais por matéria e por conjunto a partir dos resultados registrados, sem exigir que sejam informados novamente.
- Permitir registrar questões sem assunto identificado e classificá-las depois, informando as quantidades de questões e acertos transferidas para o assunto. A classificação deve preservar os totais e evitar contagem duplicada.
- Deixar claro na consulta quando há questões sem assunto identificado, pois a análise por assunto estará incompleta.

### Dificuldades e revisões

- Permitir informar, opcionalmente, a dificuldade percebida em cada conjunto, tanto para uma matéria quanto para assuntos específicos. As avaliações são independentes e usam os níveis **fácil, médio e difícil**.
- Preservar as avaliações de dificuldade no histórico de cada conjunto.
- Permitir marcar e desmarcar manualmente assuntos como **preciso revisar**, independentemente da dificuldade percebida.
- Manter a marcação até que o estudante a remova; registrar um estudo não a remove automaticamente.
- Disponibilizar uma consulta simples aos resultados por matéria e assunto, às dificuldades registradas e aos assuntos marcados para revisão.

## Jornada principal

1. O estudante cria uma conta e acessa a aplicação.
2. Organiza as matérias na rotina semanal e, se necessário, cadastra matérias ou assuntos.
3. Registra um conjunto de questões resolvidas, seus resultados e, opcionalmente, dificuldades percebidas e tempo gasto.
4. Consulta os resultados e marca assuntos que deseja revisar. Questões ainda sem assunto podem ser classificadas posteriormente.
5. Escolhe e registra o assunto estudado no dia. Quando considerar apropriado, remove manualmente a marcação de revisão.

A jornada descreve o uso pretendido; suas etapas não precisam necessariamente acontecer nessa ordem em todas as sessões.

## Fora do escopo inicial

- Flashcards.
- Recuperação de senha por e-mail.
- Armazenamento de enunciados, alternativas ou gabaritos individuais.
- Gráficos, relatórios avançados e análise de evolução.
- Mini relatório da matéria do dia com evolução e indicadores.
- Planejamento separado para cada semana.
- Funcionalidades específicas para públicos além do público inicial.

Essas possibilidades poderão ser avaliadas em etapas futuras. Sem recuperação de senha no MVP, o esquecimento da senha poderá impedir o acesso aos registros; essa limitação deve ser informada ao estudante.

## Critérios de sucesso e validação

No primeiro teste, observar se a estudante consegue estruturar sua rotina semanal e registrar e consultar suas revisões com facilidade. Em particular, observar se consegue montar a rotina, registrar um conjunto de questões e marcar ou consultar assuntos para revisão, identificando onde encontra dificuldades.

O teste será exploratório e envolverá inicialmente uma estudante. Seus resultados poderão orientar ajustes e novas hipóteses, mas não permitem concluir que o produto atende a todos os vestibulandos. Não foram definidos limiares numéricos de sucesso.

##