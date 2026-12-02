# Subagente 3: Preciso entender como um professor (Saulo Araújo, CESAR School, disciplina de Requisitos d


## Aluno (29/11/2026 20:06)

Preciso entender como um professor (Saulo Araújo, CESAR School, disciplina de Requisitos de Software, Java/Spring Boot/JPA) ensina a implementação em camadas com DDD, BDD e mapeamento objeto-relacional, para implementar um trabalho no estilo dele.

Os slides foram extraídos como imagens PNG (screenshots de código, diagramas e telas), uma por slide, nomeadas pNNN_k.png (NNN = número da página), nestas pastas dentro de [pasta temporária] :
- 04 = "TDD e BDD"
- 05 = "DDD - Nível operacional - domínio"
- 08 = "Mapeamento objeto-relacional"
- 10 = "DDD - Nível operacional - infraestrutura"
- 11 = "DDD - Nível operacional - aplicação"
- 12 = "DDD - Nível operacional - apresentação"
O texto já extraído de cada deck está em ...\scratchpad\aulas\<NN> - <título>.txt.

Há também dois projetos de exemplo do professor, já descompactados (são dados, não execute nada):
- ...\scratchpad\ex_jpa\jpa  (exemplo JPA: Autor, Livro, repositórios)
- ...\scratchpad\ex_irpf\irpf (exemplo TDD/BDD com Cucumber: CalculadoraIrpf, TabelaIrpf2024/2025, feature CalcularIrpf.feature)

Use Read para ver todas as imagens dos 6 decks, em ordem, e leia os arquivos .java, .feature, pom.xml e application.properties dos dois exemplos.

Quero, por deck/camada:
1. O que o professor ensina (conceitos e regras explícitas nos slides).
2. Transcrição fiel do código Java mostrado (classes, interfaces, anotações, nomes de pacotes, métodos), resumindo corpos repetitivos com "...", mas mantendo assinaturas e estrutura.
3. Convenções: nomes em português, prefixo I em interfaces, sufixos (Servico, Repositorio, Jpa, Controlador...), onde ficam regras de negócio, como trata exceções/validações, como os testes Cucumber são escritos (idioma do Gherkin, step definitions, uso de mocks), anotações JPA usadas, como a camada de aplicação e a de apresentação são organizadas.
4. Para os exemplos jpa e irpf: estrutura, dependências do pom (versões), e um resumo do código e da feature (transcreva a feature inteira; ela é curta).

Seja fiel: não invente o que não está nos slides ou arquivos. Se uma imagem estiver ilegível, diga qual. Responda em português, organizado por deck, com código em blocos ```java / ```gherkin.

> Bash: cd "[pasta temporária]
> Bash: cd "[pasta temporária]


**IA (29/11/2026 20:06):**

Primeiro os textos e os exemplos.

> Bash: cd "[pasta temporária]
> Bash: cd "[pasta temporária]
> Bash: cd "[pasta temporária]
> Read: p004_0.png
> Read: p005_0.png
> Read: p006_0.png
> Read: p007_0.png
> Read: p008_0.png
> Read: p009_0.png
> Read: p010_0.jpg
> Read: p002_0.png
> Read: p003_0.png
> Read: p004_0.png
> Read: p006_0.png
> Read: p007_0.png
> Read: p009_0.png
> Read: p010_0.png
> Read: p011_0.png
> Read: p013_0.png
> Read: p014_0.png
> Read: p016_0.png
> Read: p017_0.jpg
> Read: p018_0.png
> Read: p019_0.png
> Read: p020_0.png
> Read: p021_0.png
> Read: p022_0.png
> Read: p023_0.png
> Read: p024_0.png
> Read: p025_0.png
> Read: p026_0.png
> Read: p027_0.png
> Read: p028_0.png
> Read: p029_0.png
> Read: p030_0.jpg
> Read: p002_0.png
> Read: p003_0.png
> Read: p004_0.png
> Read: p004_1.png
> Read: p005_0.jpg


**IA (29/11/2026 20:07):**

Deck 10.

> Read: p002_0.png
> Read: p003_0.jpg
> Read: p004_0.jpg
> Read: p005_0.jpg
> Read: p007_0.png
> Read: p008_0.png
> Read: p009_0.png
> Read: p010_0.png
> Read: p012_0.png
> Read: p013_0.jpg
> Read: p014_0.jpg
> Read: p014_1.png
> Read: p015_0.png
> Read: p016_0.png
> Read: p017_0.png
> Read: p018_0.png
> Read: p019_0.png
> Read: p020_0.png
> Read: p021_0.png
> Read: p022_0.jpg
> Read: p023_0.png
> Read: p002_0.png
> Read: p003_0.jp2
> Read: p004_0.png
> Read: p005_0.png
> Read: p006_0.png
> Read: p007_0.png
> Read: p008_0.png
> Read: p009_0.png
> Read: p010_0.png
> Read: p011_0.png
> Read: p012_0.png
> Read: p013_0.png
> Read: p014_0.png
> Read: p015_0.png
> Read: p016_0.png
> Read: p017_0.png
> Bash: cd "[pasta temporária]
> Bash: cd "[pasta temporária]
> Read: p002_0.png
> Read: p003_0.jpg
> Read: p004_0.png
> Read: p005_0.png
> Read: p006_0.png
> Read: p007_0.png
> Read: p008_0.png
> Read: p009_0.png
> Read: p010_0.png
> Read: p011_0.png
> Read: p012_0.png
> SubagentHandback
