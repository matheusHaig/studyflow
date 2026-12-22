# ADR 001 — Definição da stack tecnológica

**Status:** Aceito  
**Decisão principal:** Angular com TypeScript e Java 21 com Spring Boot  
**Tecnologias e abordagens complementares:** aprovadas como direcionamento, com adoção conforme a necessidade

## 1. Contexto

O StudyFlow é uma aplicação de gerenciamento de estudos voltada inicialmente a estudantes que se preparam para vestibulares. O MVP contempla contas individuais, organização semanal, registro de resultados e acompanhamento de assuntos para revisão.

O projeto também tem finalidade de aprendizagem em engenharia de software, Spec-Driven Development e desenvolvimento com agentes de IA. A escolha da stack deve apoiar esses objetivos e permitir uma implementação proporcional ao escopo inicial.

## 2. Critérios de decisão

A stack foi avaliada considerando:

- Conhecimento prévio do desenvolvedor.
- Objetivo profissional de atuar como desenvolvedor Java.
- Valor do projeto como demonstração de competências no portfólio.
- Aprendizado de engenharia de software e de colaboração com agentes de IA.
- Possibilidade de manter uma arquitetura simples e adequada ao MVP.
- Uso de tecnologias consolidadas, com documentação e recursos de aprendizagem disponíveis.

Não foram utilizados benchmarks ou metas de desempenho para esta decisão.

## 3. Alternativas consideradas

| Alternativa | Pontos favoráveis | Trade-offs para o projeto |
|---|---|---|
| **Angular + Spring Boot** | Aproveita o conhecimento prévio e permite desenvolver experiência com Java alinhada ao objetivo profissional. | Exige trabalhar com tecnologias e ferramentas distintas no front-end e no back-end. |
| **React + NestJS** | Permite utilizar TypeScript no front-end e no back-end. | Não atende diretamente ao objetivo de desenvolver experiência profissional com Java no back-end. |
| **Angular + NestJS** | Mantém Angular e permite utilizar TypeScript nas duas aplicações. | Não exercita Java e Spring Boot no back-end, que são parte importante dos objetivos do projeto. |
| **Next.js Full Stack** | Oferece uma abordagem integrada para construir partes da interface e do servidor. | Exigiria adotar um ecossistema diferente do escolhido e não atenderia diretamente ao objetivo de desenvolver o back-end em Java. |

As alternativas são tecnicamente possíveis. A escolha reflete os objetivos e o contexto do projeto, sem afirmar superioridade geral de uma stack sobre as demais.

## 4. Decisão

### Decisão principal

- **Front-end:** Angular com TypeScript.
- **Back-end:** Java 21 com Spring Boot.

### Tecnologias e abordagens complementares

| Área | Escolha | Finalidade |
|---|---|---|
| Estilização | Tailwind CSS | Apoiar a construção e manutenção da interface. |
| Persistência | Spring Data JPA e Hibernate | Apoiar o acesso a dados relacionais no back-end. |
| Banco de dados | PostgreSQL | Armazenar os dados da aplicação. |
| Migrações | Flyway | Versionar e aplicar alterações no esquema do banco. |
| Segurança | Spring Security | Apoiar a implementação dos mecanismos de segurança do back-end. |
| Contrato da API | OpenAPI/Swagger | Documentar e facilitar a consulta do contrato da API. |
| Build e dependências | Maven e npm | Gerenciar build e dependências do back-end e do front-end, respectivamente. |
| Testes do back-end | JUnit e Mockito | Apoiar testes automatizados e, quando útil, o isolamento de colaboradores. |
| Ambiente de desenvolvimento | Docker Compose | Apoiar a execução coordenada dos serviços necessários ao desenvolvimento. |
| Integração contínua | GitHub Actions | Automatizar verificações do projeto. |
| Organização da aplicação | Monólito modular | Organizar o back-end em módulos com responsabilidades claras, sem distribuir o sistema em múltiplos serviços. |
| Organização do repositório | Monorepo | Manter front-end e back-end separados dentro do mesmo repositório. |

A aprovação dessas escolhas não determina a instalação imediata de todas as dependências ou a implementação de toda a infraestrutura. Sua adoção e configuração devem acompanhar as necessidades reais das tarefas.

As versões, além de Java 21, e detalhes como mecanismo de autenticação, organização interna dos módulos e ferramenta específica de integração com OpenAPI permanecem em aberto. A compatibilidade entre versões deverá ser verificada quando forem selecionadas.

## 5. Justificativas

Angular e Spring Boot aproveitam o conhecimento prévio do desenvolvedor e aproximam o projeto de seu objetivo profissional com Java. A combinação também permite exercitar a construção de uma aplicação completa e apresentar essas competências no portfólio.

O monólito modular permite manter uma aplicação de back-end única, com responsabilidades organizadas. Ele oferece uma forma de praticar organização arquitetural sem pressupor a complexidade operacional de serviços distribuídos.

O monorepo mantém código e documentação do produto próximos, preservando a separação entre front-end e back-end. As demais ferramentas apoiam necessidades já identificadas, como persistência, migrações, segurança, testes e documentação da API.

## 6. Consequências positivas

- O projeto fica alinhado ao objetivo de aprendizado e atuação profissional com Java.
- Front-end e back-end podem evoluir com responsabilidades distintas.
- O uso de migrações permite registrar alterações no esquema do banco.
- Ferramentas de teste e integração contínua podem apoiar a detecção de regressões.
- Um repositório único facilita localizar código, especificações e decisões relacionadas ao produto.
- O monólito modular permite iniciar com uma implantação de back-end conceitualmente mais simples do que uma arquitetura distribuída.

## 7. Desvantagens e trade-offs

- Trabalhar com Angular e Spring Boot exige manter ambientes, ferramentas e conhecimentos de dois ecossistemas.
- Spring Data JPA e Hibernate exigem compreender o mapeamento entre objetos e banco relacional, além de observar as consultas geradas.
- Tailwind CSS adiciona uma abordagem de estilização e sua respectiva curva de aprendizado.
- Um monólito modular exige disciplina para preservar limites entre responsabilidades; a modularidade não é garantida apenas pelo nome.
- Um monorepo pode exigir organização das verificações para distinguir mudanças do front-end e do back-end.
- GitHub Actions, Docker Compose e outras ferramentas acrescentam configuração e manutenção, mesmo quando simplificam atividades recorrentes.
- A compatibilidade e o suporte das versões ainda precisam ser verificados antes da adoção.

## 8. Compatibilidade com a Constitution e o MVP

A decisão é compatível em princípio com a Constitution: preserva a separação de responsabilidades, prevê migrações e apoia testes e segurança. Ela também pode atender ao MVP sem ampliar suas funcionalidades.

Essa compatibilidade depende de uma adoção proporcional: cada dependência e abstração deve ter uma necessidade concreta, e os detalhes de segurança e validação precisarão ser especificados e verificados durante o desenvolvimento. Escolher Spring Security, por exemplo, não garante por si só que autenticação e autorização estejam corretas.

O MVP continuará limitado ao escopo aprovado; a stack não implica adicionar relatórios avançados, flashcards ou recuperação de senha.