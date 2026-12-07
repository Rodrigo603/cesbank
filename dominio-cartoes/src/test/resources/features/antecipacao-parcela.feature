# language: pt
Funcionalidade: Antecipar parcelas de compras no cartão (F011)
  Para pagar menos juros e liberar meu limite
  Como cliente do Cesbank
  Quero antecipar parcelas futuras pagando só o principal

  Contexto:
    Dado que o cliente "u" tem um cartão de crédito com limite de "20000.00"
    E que o cartão tem as compras:
      | data       | estabelecimento | valor  | parcelas | taxa |
      | 20/11/2026 | Loja Exemplo    | 600.00 | 3        | 0    |
      | 21/11/2026 | Eletro Loja     | 600.00 | 3        | 2.00 |
    E que a data atual é "20/11/2026"
    E que as faturas do cartão foram atualizadas
    E que a data atual passa a ser "26/11/2026" e as faturas do cartão são atualizadas

  # RN010
  Cenário: Antecipar uma parcela futura paga só o principal, com desconto dos encargos
    Quando eu antecipo a parcela 3 da compra em "Eletro Loja"
    Então pago "203.98" pela parcela, com desconto de "4.08"

  # RN010
  Cenário: A parcela da fatura ainda aberta também pode ser antecipada
    Quando eu antecipo a parcela 2 da compra em "Eletro Loja"
    Então pago "199.97" pela parcela, com desconto de "8.08"

  # RN010
  Cenário: O principal da parcela antecipada sai da conta do cliente
    Dado que a conta do cliente tem saldo de "500.00"
    Quando eu antecipo a parcela 3 da compra em "Eletro Loja"
    Então a conta do cliente foi debitada em "203.98" e ficou com "296.02"

  # RN010
  Cenário: Sem saldo na conta a parcela não é antecipada
    Dado que a conta do cliente tem saldo de "100.00"
    Quando eu antecipo a parcela 3 da compra em "Eletro Loja"
    Então a operação é recusada com a mensagem "Saldo insuficiente na conta para debitar R$ 203,98"
    E a parcela 3 da compra em "Eletro Loja" não foi antecipada

  # RN003, RN010
  Cenário: A antecipação libera o limite na hora
    Dado que o limite disponível do cartão é "18788.00"
    Quando eu antecipo a parcela 3 da compra em "Eletro Loja"
    Então o limite disponível do cartão é "18991.98"

  # RN002, RN010
  Cenário: A parcela antecipada não entra mais na fatura do seu ciclo
    Dado que antecipei a parcela 3 da compra em "Eletro Loja"
    Quando a data atual passa a ser "26/01/2027" e as faturas do cartão são atualizadas
    Então a fatura "2027-01" tem o lançamento "Loja Exemplo, parcela 3 de 3" de "200.00"
    E a fatura "2027-01" não tem o lançamento "Eletro Loja, parcela 3 de 3"

  # RN010
  Cenário: Uma parcela já faturada não pode ser antecipada
    Quando eu antecipo a parcela 1 da compra em "Eletro Loja"
    Então a operação é recusada com a mensagem "A parcela 1 já foi faturada e não pode ser antecipada"

  # RN010
  Cenário: Uma parcela não pode ser antecipada duas vezes
    Dado que antecipei a parcela 3 da compra em "Eletro Loja"
    Quando eu antecipo a parcela 3 da compra em "Eletro Loja"
    Então a operação é recusada com a mensagem "A parcela 3 já foi antecipada"

  Cenário: O cliente não antecipa parcelas do cartão de outro cliente
    Quando o cliente "maria" tenta antecipar a parcela 3 da compra em "Eletro Loja"
    Então a consulta é recusada por falta de autorização
