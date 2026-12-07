# F012: padrão Iterator no prazo da contestação

## Onde o padrão entra

A contestação tem prazo de resposta de 10 dias úteis, contados a partir do dia seguinte à abertura, e o analista pode prorrogar uma vez por mais 10 dias úteis (RN006). Dia útil é o que não cai em sábado, domingo ou feriado nacional. Os feriados são os de data fixa da lei federal mais a Sexta-feira Santa, calculada pela Páscoa. Carnaval e Corpus Christi são ponto facultativo e contam como dia útil.

Para achar o fim do prazo é preciso andar pelo calendário pulando o que não é dia útil. Essa caminhada é o Iterator: quem calcula o prazo pede o próximo dia útil até completar a quantidade e não sabe como fins de semana e feriados são pulados. O modelo é o iterador da lista ligada da aula, com `existeProximo()` e `proximo()`.

| Participante | Papel no padrão | Responsabilidade |
|---|---|---|
| `CalendarioDiasUteis` | Agregado (coleção) | Sabe o que é dia útil (`isDiaUtil`, `calcularPascoa`) e cria o iterador em `diasUteisDepoisDe(data, quantidade)`. Também oferece `somarDiasUteis`, que percorre o iterador até o fim e devolve o último dia. |
| `DiasUteisIterator` | Iterador | Guarda a posição atual e quantos dias já entregou. `existeProximo()` diz se ainda falta dia; `proximo()` avança, pulando o que não é dia útil, e devolve o dia. Depois da quantidade pedida, `proximo()` lança `NoSuchElementException`. O construtor é do pacote, então só o calendário cria iteradores. |
| `ContestacaoServico` | Cliente | Usa `somarDiasUteis` na abertura (prazo a partir da data de abertura) e na prorrogação (mais 10 dias úteis a partir do prazo atual), com a constante `PRAZO_ANALISE_DIAS_UTEIS = 10`. |

Os dias são calculados um de cada vez, na hora em que são pedidos; nenhuma lista de datas é montada antes. Cada chamada a `diasUteisDepoisDe` cria um iterador novo, então dois cálculos de prazo não interferem um no outro.

Os arquivos estão em `dominio-contestacoes/src/main/java/br/com/cesbank/cesbank/dominio/contestacoes/diautil/`. No modelo, o calendário aparece em `docs/contestacoes/projeto.cml` como `Service CalendarioDiasUteis`, com o comentário do padrão.

## Validação

`DiasUteisIteratorTest`, no mesmo pacote do domínio, testa o iterador diretamente, com 7 casos:

- depois da sexta 13/11/2026, os 5 dias úteis seguintes pulam o fim de semana e o feriado de 20/11: 16, 17, 18, 19 e 23/11;
- a Páscoa calculada para 2026 e 2027 (05/04 e 28/03) e o pulo da Sexta-feira Santa de 26/03/2027;
- o Carnaval de 09/02/2027 conta como dia útil;
- o iterador entrega um dia por vez, para depois da quantidade pedida e recusa `proximo()` quando acabou;
- dois iteradores do mesmo calendário andam de forma independente;
- com quantidade zero não há o que percorrer e o prazo é a própria data; quantidade negativa é recusada;
- 10 dias úteis depois de 13/11/2026 terminam em 30/11/2026.

O padrão também é coberto pelos cenários BDD do prazo, que passam pelo `ContestacaoServico`: "O prazo de resposta é de 10 dias úteis depois da abertura" (`abertura-contestacao.feature`) e "A prorrogação estende o prazo por mais 10 dias úteis" (`analise-contestacao.feature`).

Resultado em 07/12/2026: 43 testes no módulo `dominio-contestacoes` (7 do iterador e 36 cenários BDD), sem falhas. Comando, na raiz do projeto, com JDK 25: `mvn test -pl dominio-contestacoes`.

## Escopo

O Iterator foi implementado na Etapa 6 da F012, junto com a abertura da contestação. Agora entraram só o teste próprio e este documento; o código do padrão não mudou. Nenhum arquivo de outro integrante foi alterado.
