# Cartões: compras, faturas e pagamentos (F011)

## Descrição do domínio

O cliente usa o **cartão de crédito** para fazer **compras**. Cada compra é **à vista** ou **parcelada** em até 12 **parcelas**, e o cliente pode **simular o parcelamento** antes de comprar. Enquanto não são pagas, as parcelas futuras continuam **comprometendo o limite** do cartão.

As compras são agrupadas em **ciclos de faturamento**. O ciclo **fecha** no dia 25 e a **fatura** **vence** no dia 10 do mês seguinte. Uma compra feita até o fechamento entra na fatura do ciclo corrente. Uma compra feita depois dele entra no ciclo seguinte.

Ao fechar, a fatura reúne os **lançamentos** do ciclo: compras à vista, parcelas que vencem no ciclo, **encargos**, **tarifas** e **créditos por estorno**. A soma desses lançamentos é o **valor total**. O **valor mínimo** é 15% do total. A fatura fica **disponível** ao cliente antes do vencimento, com todos os lançamentos detalhados.

O cliente pode fazer o **pagamento total**, o **pagamento mínimo** ou um **pagamento parcial** de qualquer valor entre o mínimo e o total. Pagamento abaixo do mínimo é recusado. O limite é **recomposto** no valor pago, mas só depois da **liquidação** do pagamento.

Quando o cliente paga menos que o total, o **saldo remanescente** vai para a fatura seguinte com os **encargos do rotativo** (12% ao mês), proporcionais aos dias entre o vencimento e o novo fechamento. Quando a fatura é paga depois do vencimento, entram **multa** (2%) e **juros de mora** (1% ao mês) sobre o valor em atraso, somados aos encargos do rotativo. Se a fatura passa de 5 dias em **atraso**, o cartão é **bloqueado por inadimplência**. Ele é desbloqueado quando o débito é **regularizado**.

O cliente também pode **antecipar parcelas** futuras. Nesse caso, ele paga só o principal e ganha o **desconto** dos encargos ainda não incorridos, o que libera o limite correspondente.

A **situação da fatura** é sempre uma destas: **aberta**, **fechada**, **paga**, **paga parcialmente** ou **em atraso**. Ela só muda pelas transições previstas, e cada mudança fica registrada.

Uma compra que está em **contestação** (F012) fica **suspensa**: seus lançamentos saem do total, do mínimo e do rotativo até a decisão.

## Linguagem onipresente

| Termo | Significado |
|---|---|
| Cartão de crédito | Cartão emitido ao cliente (F010). Tem limite total e situação. |
| Limite total | Valor máximo de crédito do cartão. |
| Limite disponível | Limite total menos o que está comprometido em compras (descontados os pagamentos já liquidados) e em reservas. |
| Autorização de compra | Reserva de limite feita no momento da compra (F010). Quando confirmada, vira compra. |
| Compra | Uso confirmado do cartão, à vista ou parcelado. |
| Parcela | Fração de uma compra parcelada, lançada na fatura do mês em que vence. |
| Simulação de parcelamento | Cálculo das parcelas de uma compra antes de ela ser feita. |
| Ciclo de faturamento | Período entre dois fechamentos, identificado pelo mês de vencimento (por exemplo, 2026-12). |
| Data de fechamento | Dia em que o ciclo é encerrado (dia 25). |
| Data de vencimento | Dia limite para pagar a fatura sem atraso (dia 10 do mês seguinte). |
| Fatura | Documento do ciclo com os lançamentos, o valor total e o valor mínimo. |
| Lançamento | Linha da fatura: compra à vista, parcela, encargo, tarifa ou crédito por estorno. |
| Valor total | Soma dos lançamentos da fatura, sem os suspensos. |
| Valor mínimo | Menor pagamento aceito: 15% do valor total. |
| Pagamento total, mínimo, parcial | Formas de pagar a fatura. O parcial fica entre o mínimo e o total. |
| Liquidação | Confirmação de que o pagamento foi efetivado. Só depois dela o limite é recomposto. |
| Saldo remanescente | Parte do total que não foi paga e vai para a fatura seguinte. |
| Rotativo | Crédito usado quando se paga menos que o total. Gera encargos de 12% ao mês, proporcionais aos dias. |
| Multa por atraso | 2% sobre o valor em atraso, cobrada uma vez. |
| Juros de mora | 1% ao mês sobre o valor em atraso, proporcionais aos dias. |
| Encargos | Rotativo, multa e juros de mora lançados na fatura seguinte. |
| Atraso | Fatura não paga até o vencimento. |
| Bloqueio por inadimplência | Bloqueio automático do cartão quando o atraso passa de 5 dias. |
| Regularização | Pagamento do débito em atraso, que desfaz o bloqueio por inadimplência. |
| Antecipação de parcelas | Pagamento adiantado de parcelas futuras, com desconto dos encargos não incorridos. |
| Situação da fatura | Aberta, fechada, paga, paga parcialmente ou em atraso. |
| Compra suspensa | Compra em contestação, fora da cobrança até a decisão. |

## Mapa de histórias

As atividades formam a espinha, da esquerda para a direita, na ordem em que o cliente vive o processo. Abaixo de cada uma estão as histórias, das mais importantes para as menos importantes. A linha separa a primeira entrega do que vem depois.

| Comprar com o cartão | Acompanhar a fatura | Pagar a fatura | Cuidar das parcelas | Manter a cobrança em dia (sistema) |
|---|---|---|---|---|
| Como cliente, eu gostaria de simular o parcelamento de uma compra | Como cliente, eu gostaria de ver a fatura do ciclo com seus lançamentos | Como cliente, eu gostaria de pagar o total da fatura | Como cliente, eu gostaria de ver as parcelas futuras que comprometem meu limite | Como banco, eu gostaria de fechar a fatura no dia do fechamento |
| Como cliente, eu gostaria que minha compra confirmada entrasse na fatura certa | Como cliente, eu gostaria de saber o valor total e o mínimo | Como cliente, eu gostaria de pagar o mínimo ou um valor intermediário | | Como banco, eu gostaria de levar o saldo remanescente ao rotativo |
| Como cliente, eu gostaria de parcelar uma compra em até 12 vezes | Como cliente, eu gostaria de receber a fatura antes do vencimento | Como cliente, eu gostaria de ter meu limite de volta depois que o pagamento for liquidado | | Como banco, eu gostaria de cobrar multa e juros de mora no atraso |
| | | | | Como banco, eu gostaria de bloquear o cartão com mais de 5 dias de atraso |
| **— primeira entrega —** | | | | |
| | Como cliente, eu gostaria de ver o histórico de situações da fatura | Como cliente, eu gostaria de ter o cartão desbloqueado ao regularizar a fatura | Como cliente, eu gostaria de antecipar parcelas com desconto dos encargos | |

## Protótipo de alta fidelidade

As telas da F011 estão no protótipo navegável do grupo ([cesbank-front](https://github.com/avelinoandre/cesbank-front), arquivos `integrante4/fatura.js` e `integrante4/fatura.css`) e nos slides 40 e 41 da apresentação: faturas e compras, pagar esta fatura (total, mínimo ou outro valor), pagamento do mínimo com entrada no rotativo e antecipação de parcela. As telas React da etapa de frontend seguem esse visual.
