# Relatório de uso de IA · Integrante 5

**Caio Mathews de Farias Ferreira** · Cesbank · Atividade 2026.02

## Solicitação consolidada

Reúne o que pedi ao longo das conversas sobre a minha parte do Cesbank.

> Prepare um relato breve, em primeira pessoa, sobre como usei IA durante o projeto. Considere meu trabalho com agendamentos, favoritos e documentos bancários. Conte o que pedi em cada etapa, por que recorri a esse apoio e como ele ajudou na implementação, nos testes e na revisão da entrega. Use situações registradas no projeto e explique como o aprendizado em aula orientou minhas decisões.

## Resposta

Usei o ChatGPT em várias conversas ao longo do projeto. Quando estava detalhando as funcionalidades, pedi ajuda para organizar as regras do enunciado e pensar em como testar cada comportamento. Durante a implementação, usei esse apoio para revisar trechos do código e entender como minha parte se ligava às funcionalidades dos colegas.

Na integração, pedi verificações que acompanhassem o fluxo da interface até a API e o banco. Isso me ajudou a perceber onde uma regra que funcionava isoladamente ainda precisava de ajuste. Na revisão final, pedi para organizar as evidências dos testes e registrar os limites encontrados, como a segunda via dos boletos antigos sem os dados históricos da conta pagadora.

### Pedidos e resultados

Estes são os principais pedidos e os resultados registrados no projeto.

| Funcionalidade | O que pedi à IA | Resultado registrado |
| --- | --- | --- |
| [F004 · Agendamentos](../../agendamentos/funcionalidades/F004.md) | Conferir a integração com boletos e testar o que acontece quando falta saldo na data de execução. | O teste confirmou três tentativas, falha definitiva sem débito e um único aviso ao cliente. |
| [F008 · Favoritos](../../favoritos/funcionalidades/F008.md) | Revisar as regras de cadastro, edição e remoção e conferir o uso de favoritos em transferências. | A validação cobriu o destino inválido, a exigência de revalidação e a preservação dos dados das transferências anteriores após editar ou remover o favorito. |
| [F014 · Extratos e segunda via](../../documentacaobancaria/funcionalidades/F014.md) | Investigar a segunda via de boleto e completar a integração com o mínimo de alterações na F003. | A segunda via em PDF e CSV preservou os dados disponíveis da liquidação original. Os testes conferiram acesso à conta correta, saldo e compatibilidade com o comprovante da F003. O relatório registra a limitação dos boletos antigos sem os dados históricos da conta pagadora. |

### Como apliquei o que aprendi em aula

As regras da atividade e o conteúdo da disciplina orientaram a forma como comparei o comportamento esperado com o que aparecia nos testes. Na integração com a F003, por exemplo, pedi que a mudança se limitasse ao necessário para a F014 e que o commit só fosse feito depois de conferir o código, a documentação e os testes. Usei a IA para apoiar essa revisão. O aprendizado em aula continuou sendo a base para interpretar os requisitos e avaliar se o resultado fazia sentido.

## Evidências

- [Conclusão da integração do Integrante 5](../../entrega/integrante-5/conclusao-integracao.md), com regras, cenários e resultados da validação.
- [Relatório de validação da F008](../../favoritos/validacao-F008.md) e [relatório de validação da F014](../../documentacaobancaria/validacao-F014.md), com registros de implementação assistida.
- [Commit da segunda via de boleto](https://github.com/Rodrigo603/cesbank/commit/5b89c5de58acba5301344e951bc44d01696b6716), com a integração e o teste de reemissão.
