# StudyFlow — Design System v0.1

## Identidade
Playful Productivity + Modern Tech. Público: adolescentes e jovens adultos. Profissional, acolhedor, organizado e motivador, sem infantilização. Slogan: Organize. Estude. Evolua.

## Marca
A referência aprovada em `references/brand-reference.png` orienta o símbolo de livro estilizado com estrela, wordmark StudyFlow e mascote Flow, um robô arredondado com visor expressivo, fones e acessórios de estudo. Preservar silhueta, proporções e identidade roxa. Usar o mascote em boas-vindas, estados vazios, revisões e celebrações, sem competir com tarefas. A prancha é referência conceitual raster, não um conjunto de assets finais separados. Preparar SVG da logo e ilustrações isoladas antes da publicação; validar fidelidade visual. Não usar a prancha inteira como logo.

## Cores
Roxo primário #7C3AED; acento #A78BFA; roxo suave #EDE9FE. Neutros: #0F0D1C, #1C192B, #F8F7FC. Verde, amarelo e vermelho apenas para feedback semântico. Consultar `design-tokens.json` para os papéis de cada tema. Usar texto escuro sobre fundos claros e texto claro sobre fundos escuros; não usar roxo claro como texto sobre branco. Gradientes restritos à marca e a destaques pontuais.

## Tipografia
Plus Jakarta Sans para títulos, Inter para interface, fallback system-ui. Títulos: 32/24/20/16 px, pesos 700/700/600/600. Corpo 14 px, auxiliar 12 px, entrelinha 1.5 para corpo. Não usar texto pequeno para informação essencial.

## Layout
Escala de espaçamento 4, 8, 12, 16, 24, 32, 48 px. Sidebar no desktop, navegação compacta em telas menores. Cards com bordas discretas e raio 12–16 px. Evitar excesso de sombras e decoração. Layout responsivo sem rolagem horizontal indevida.

## Componentes
- Botões: primário roxo com texto branco, secundário tonal, terciário discreto, destrutivo semântico. Estados hover, focus-visible, active, disabled e loading.
- Inputs: label persistente, ajuda e erro associados ao campo; foco visível; placeholder não substitui label.
- Cards: título, conteúdo e ações claras. Indicadores com unidade e contexto.
- Tabelas e calendário: hierarquia clara, navegação por teclado, estados vazios e carregamento.
- Flashcards: pergunta e resposta distinguíveis; revelar resposta por controle acessível, sem depender de gesto ou animação.
- Badges: texto e cor para status; nunca depender apenas da cor.
- Diálogos: foco gerenciado, retorno de foco, fechamento acessível.
- Ícones: Lucide, consistência de traço; rótulo acessível em ações sem texto.

## Movimento
150 ms para microinterações, 200 ms para transições, 400 ms para celebrações pontuais. Priorizar opacity e transform; respeitar prefers-reduced-motion. Não bloquear ações por animações. Evitar efeitos contínuos e flashes.

## Acessibilidade
Almejar WCAG 2.2 AA: contraste mínimo 4.5:1 para texto normal e 3:1 para texto grande e elementos não textuais relevantes. Validar pares reais, foco, teclado, zoom e leitores de tela. Não considerar conformidade comprovada sem testes.

## Implementação Angular
Proposta: Tailwind CSS e Spartan UI, condicionados à compatibilidade e aprovação no ADR. Preferir CSS nativo para movimento; bibliotecas externas somente com necessidade comprovada. Centralizar tokens em CSS custom properties derivados do JSON, evitando valores de marca dispersos. Componentes compartilhados surgem conforme o MVP exige; não criar biblioteca completa antecipadamente. Verificar licença, acessibilidade e compatibilidade de componentes externos; não copiar componentes React diretamente.

## Governança
Consultar esta documentação e a referência antes de criar interfaces. Usar a skill frontend-design em conjunto com as skills Angular. Não ampliar o MVP por razões estéticas. Registrar mudanças de identidade e tokens mediante aprovação. Esta versão é uma proposta inicial; validar com telas reais e testes antes de consolidar.
