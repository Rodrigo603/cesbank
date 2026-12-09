# language: pt
Funcionalidade: Comprar com o cartão de crédito (F011)
  Para usar o crédito do meu cartão sabendo quanto vou pagar
  Como cliente do Cesbank
  Quero simular o parcelamento e comprar à vista ou parcelado, com cada parcela na fatura do seu ciclo

  Contexto:
    Dado que sou o cliente "u"
    E que tenho um cartão de crédito ativo com limite de "20000.00"
    E que hoje é "20/11/2026"

  # RN003
  Cenário: Simular as opções de parcelamento sem juros
    Quando eu simulo uma compra de "600.00" sem juros
    Então recebo 12 opções de parcelamento
    E a opção em 3 parcelas tem parcela de "200.00" e total de "600.00"

  # RN003
  Cenário: Simular o parcelamento com encargos pela tabela Price
    Quando eu simulo uma compra de "600.00" com taxa de "2.00" por cento ao mês
    Então a opção em 3 parcelas tem parcela de "208.05" e total de "624.16"

  # RN003
  Cenário: Os centavos que sobram da divisão vão para as primeiras parcelas
    Quando eu compro "100.00" em 3 parcelas sem juros em "Loja Exemplo"
    Então a compra é registrada
    E as parcelas valem "33.34", "33.33" e "33.33"

  # RN003
  Cenário: Uma compra parcelada com encargos separa principal e encargos em cada parcela
    Quando eu compro "600.00" em 3 parcelas com taxa de "2.00" por cento ao mês em "Loja Exemplo"
    Então a compra é registrada
    E a parcela 1 tem principal de "196.05" e encargos de "12.00"
    E o total das parcelas é "624.16"

  # RN003
  Cenário: Não é possível parcelar em mais de 12 vezes
    Quando eu tento comprar "600.00" em 13 parcelas sem juros em "Loja Exemplo"
    Então a compra é recusada com a mensagem "Uma compra pode ser parcelada em no máximo 12 parcelas"

  # RN001
  Cenário: Uma compra até o fechamento entra na fatura do ciclo corrente
    Quando eu compro "600.00" em 3 parcelas sem juros em "Loja Exemplo"
    Então as parcelas ficam nos ciclos "2026-11", "2026-12" e "2027-01"

  # RN001
  Cenário: Uma compra no dia do fechamento ainda entra no ciclo corrente
    Dado que hoje é "25/11/2026"
    Quando eu compro "50.00" em 1 parcelas sem juros em "Loja Exemplo"
    Então a parcela fica no ciclo "2026-11", que fecha em "25/11/2026" e vence em "10/12/2026"

  # RN001
  Cenário: Uma compra depois do fechamento entra na fatura do ciclo seguinte
    Dado que hoje é "26/11/2026"
    Quando eu compro "50.00" em 1 parcelas sem juros em "Loja Exemplo"
    Então a parcela fica no ciclo "2026-12", que fecha em "25/12/2026" e vence em "10/01/2027"

  # RN003
  Cenário: As parcelas futuras comprometem o limite do cartão
    Quando eu compro "600.00" em 3 parcelas sem juros em "Loja Exemplo"
    Então o limite disponível do cartão passa a ser "19400.00"

  # RN003
  Cenário: Não é possível comprar acima do limite disponível
    Dado que já comprei "19500.00" em 10 parcelas sem juros em "Loja Exemplo"
    Quando eu tento comprar "600.00" em 3 parcelas sem juros em "Outra Loja"
    Então a compra é recusada com a mensagem "O limite de crédito disponível é insuficiente."

  Cenário: Não é possível comprar com um cartão bloqueado
    Dado que o meu cartão está bloqueado
    Quando eu tento comprar "50.00" em 1 parcelas sem juros em "Loja Exemplo"
    Então a compra é recusada com a mensagem "O cartão precisa estar ativo."

  Cenário: Não é possível comprar com o cartão de outro cliente
    Dado que sou o cliente "maria"
    Quando eu tento comprar "50.00" em 1 parcelas sem juros em "Loja Exemplo"
    Então a compra é recusada por falta de autorização

  # RN003 (integração com a F010)
  Cenário: Uma reserva ainda válida da F010 reduz o limite disponível
    Dado que a F010 reservou "15000.00" no cartão às "09:55" com validade até "10:10"
    Então o limite disponível do cartão passa a ser "5000.00"

  # RN003 (integração com a F010)
  Cenário: Uma compra acima do que a reserva da F010 deixou livre é recusada
    Dado que a F010 reservou "15000.00" no cartão às "09:55" com validade até "10:10"
    Quando eu tento comprar "6000.00" em 1 parcelas sem juros em "Outra Loja"
    Então a compra é recusada com a mensagem "O limite de crédito disponível é insuficiente."

  # RN003 (integração com a F010)
  Cenário: Depois que a reserva da F010 expira, o valor volta a ficar disponível
    Dado que a F010 reservou "15000.00" no cartão às "09:55" com validade até "10:10"
    E que agora são "10:10"
    Quando eu compro "6000.00" em 1 parcelas sem juros em "Outra Loja"
    Então a compra é registrada
    E o limite disponível do cartão passa a ser "14000.00"

  # RN003 (integração com a F010)
  Cenário: Uma compra confirmada na F010 ocupa o limite uma vez só
    Dado que a F010 confirmou uma compra de "1000.00" no cartão
    E que já comprei "600.00" em 3 parcelas sem juros em "Loja Exemplo"
    E que a autorização da compra em "Loja Exemplo" também está confirmada na F010
    Então o limite disponível do cartão passa a ser "18400.00"
