# language: pt
Funcionalidade: Pagar a fatura do cartão de crédito (F011)
  Para quitar ou reduzir minha dívida no cartão
  Como cliente do Cesbank
  Quero pagar o total, o mínimo ou um valor entre os dois, e ver o limite voltar depois da liquidação

  Contexto:
    Dado que o cliente "u" tem um cartão de crédito com limite de "20000.00"
    E que o cartão tem as compras:
      | data       | estabelecimento | valor  | parcelas | taxa |
      | 20/11/2026 | Loja Exemplo    | 600.00 | 3        | 0    |
      | 25/11/2026 | Padaria         | 150.00 | 1        | 0    |
    E que a data atual é "20/11/2026"
    E que as faturas do cartão foram atualizadas
    E que a data atual passa a ser "26/11/2026" e as faturas do cartão são atualizadas

  # RN005, RN008
  Cenário: Pagar o total deixa o pagamento em processamento até a liquidação
    Quando eu pago a fatura "2026-11" pela forma "TOTAL"
    Então o pagamento de "350.00" fica em processamento
    E a fatura "2026-11" está "FECHADA"
    E o limite disponível do cartão é "19250.00"

  # RN008
  Cenário: O valor pago sai da conta do cliente na hora
    Dado que a conta do cliente tem saldo de "1000.00"
    Quando eu pago a fatura "2026-11" pela forma "TOTAL"
    Então a conta do cliente foi debitada em "350.00" e ficou com "650.00"
    E o pagamento de "350.00" fica em processamento

  # RN008
  Cenário: Sem saldo na conta o pagamento é recusado e nada muda
    Dado que a conta do cliente tem saldo de "100.00"
    Quando eu pago a fatura "2026-11" pela forma "TOTAL"
    Então a operação é recusada com a mensagem "Saldo insuficiente na conta para debitar R$ 350,00"
    E a conta do cliente não foi debitada
    E a fatura "2026-11" não tem pagamentos

  # RN005
  Cenário: Um pagamento recusado pelas regras da fatura não debita a conta
    Quando eu pago a fatura "2026-11" pela forma "PARCIAL" com o valor "50.00"
    Então a conta do cliente não foi debitada

  # RN005, RN008, RN011
  Cenário: Depois da liquidação a fatura fica paga e o limite é recomposto
    Dado que paguei a fatura "2026-11" pela forma "TOTAL"
    Quando a data atual passa a ser "27/11/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-11" está "PAGA"
    E o limite disponível do cartão é "19600.00"
    E o histórico da fatura "2026-11" termina com a situação "PAGA" registrada em "27/11/2026 10:00" por "sistema"

  # RN005, RN008
  Cenário: Pagar o mínimo deixa a fatura paga parcialmente
    Dado que paguei a fatura "2026-11" pela forma "MINIMO"
    Quando a data atual passa a ser "27/11/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-11" está "PAGA_PARCIALMENTE"
    E a fatura "2026-11" tem "52.50" pagos e "297.50" a pagar
    E o limite disponível do cartão é "19302.50"

  # RN005
  Cenário: Pagar um valor entre o mínimo e o total
    Quando eu pago a fatura "2026-11" pela forma "PARCIAL" com o valor "100.00"
    Então o pagamento de "100.00" fica em processamento

  # RN005
  Cenário: Um pagamento menor que o mínimo é recusado
    Quando eu pago a fatura "2026-11" pela forma "PARCIAL" com o valor "50.00"
    Então a operação é recusada com a mensagem "O valor pago é menor que o valor mínimo da fatura, de R$ 52,50"

  # RN005
  Cenário: Um pagamento maior que o valor devido é recusado
    Quando eu pago a fatura "2026-11" pela forma "PARCIAL" com o valor "400.00"
    Então a operação é recusada com a mensagem "O pagamento não pode passar do valor ainda devido, de R$ 350,00"

  # RN005
  Cenário: Depois de pagar o mínimo, o cliente pode complementar com qualquer valor
    Dado que paguei a fatura "2026-11" pela forma "MINIMO"
    Quando eu pago a fatura "2026-11" pela forma "PARCIAL" com o valor "10.00"
    Então o pagamento de "10.00" fica em processamento
    E a fatura "2026-11" tem "62.50" em processamento e "287.50" a pagar

  # RN005, RN011
  Cenário: Complementar até o total deixa a fatura paga
    Dado que paguei a fatura "2026-11" pela forma "MINIMO"
    E que a data atual passa a ser "27/11/2026" e as faturas do cartão são atualizadas
    Quando eu pago a fatura "2026-11" pela forma "TOTAL"
    E a data atual passa a ser "28/11/2026" e as faturas do cartão são atualizadas
    Então o pagamento de "297.50" foi liquidado
    E a fatura "2026-11" está "PAGA"

  # RN005, RN011
  Cenário: A fatura aberta ainda não pode ser paga
    Quando eu pago a fatura "2026-12" pela forma "TOTAL"
    Então a operação é recusada com a mensagem "Aguarde o fechamento da fatura para pagar"

  # RN011
  Cenário: A fatura paga não aceita novo pagamento
    Dado que paguei a fatura "2026-11" pela forma "TOTAL"
    E que a data atual passa a ser "27/11/2026" e as faturas do cartão são atualizadas
    Quando eu pago a fatura "2026-11" pela forma "MINIMO"
    Então a operação é recusada com a mensagem "A fatura já está paga"

  # RN006
  Cenário: O saldo remanescente vai para a fatura seguinte com os encargos do rotativo
    Dado que paguei a fatura "2026-11" pela forma "MINIMO"
    Quando a data atual passa a ser "26/12/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-12" tem os lançamentos:
      | data       | descricao                                                          | valor  |
      | 20/11/2026 | Loja Exemplo, parcela 2 de 3                                       | 200.00 |
      | 10/12/2026 | Saldo remanescente da fatura nov/2026                              | 297.50 |
      | 25/12/2026 | Encargos do rotativo da fatura nov/2026 (12% ao mês por 15 dias)   | 17.85  |
    E a fatura "2026-12" tem total de "515.35" e mínimo de "77.30"
    E a fatura "2026-11" não aceita mais pagamento: "O saldo desta fatura já foi levado para a fatura seguinte"

  # RN006
  Cenário: Quem paga o total não paga rotativo
    Dado que paguei a fatura "2026-11" pela forma "TOTAL"
    Quando a data atual passa a ser "26/12/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-12" tem os lançamentos:
      | data       | descricao                    | valor  |
      | 20/11/2026 | Loja Exemplo, parcela 2 de 3 | 200.00 |

  Cenário: O cliente não paga a fatura do cartão de outro cliente
    Quando o cliente "maria" tenta pagar a fatura "2026-11" pela forma "TOTAL"
    Então a consulta é recusada por falta de autorização
