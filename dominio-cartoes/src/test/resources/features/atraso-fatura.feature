# language: pt
Funcionalidade: Atraso da fatura e bloqueio do cartão (F011)
  Para entender o custo de pagar depois do vencimento e quando o cartão volta a funcionar
  Como cliente do Cesbank
  Quero que o atraso gere multa e mora na fatura seguinte e que o cartão seja bloqueado e desbloqueado conforme a regularização

  Contexto:
    Dado que o cliente "u" tem um cartão de crédito com limite de "20000.00"
    E que o cartão tem as compras:
      | data       | estabelecimento | valor  | parcelas | taxa |
      | 20/11/2026 | Loja Exemplo    | 600.00 | 3        | 0    |
      | 25/11/2026 | Padaria         | 150.00 | 1        | 0    |
    E que a data atual é "20/11/2026"
    E que as faturas do cartão foram atualizadas
    E que a data atual passa a ser "26/11/2026" e as faturas do cartão são atualizadas

  # RN007, RN011
  Cenário: No dia do vencimento a fatura ainda não está em atraso
    Quando a data atual passa a ser "10/12/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-11" está "FECHADA"

  # RN007, RN011
  Cenário: Sem o mínimo pago até o vencimento, a fatura fica em atraso no dia seguinte
    Quando a data atual passa a ser "11/12/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-11" está "EM_ATRASO"
    E o histórico da fatura "2026-11" termina com a situação "EM_ATRASO" registrada em "11/12/2026 10:00" por "sistema"

  # RN007
  Cenário: Quem paga o mínimo até o vencimento não fica em atraso
    Dado que a data atual passa a ser "10/12/2026" e as faturas do cartão são atualizadas
    E que paguei a fatura "2026-11" pela forma "MINIMO"
    Quando a data atual passa a ser "11/12/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-11" está "PAGA_PARCIALMENTE"

  # RN009
  Cenário: Com mais de 5 dias de atraso o cartão é bloqueado para novas compras
    Dado que a data atual passa a ser "15/12/2026" e as faturas do cartão são atualizadas
    E que o cartão está "ATIVO"
    Quando a data atual passa a ser "16/12/2026" e as faturas do cartão são atualizadas
    Então o cartão está "BLOQUEADO"
    E uma nova compra de "50.00" é recusada com a mensagem "O cartão precisa estar ativo."

  # RN008, RN009
  Cenário: Pagando o mínimo em atraso, o cartão é desbloqueado depois da liquidação
    Dado que a data atual passa a ser "16/12/2026" e as faturas do cartão são atualizadas
    E que paguei a fatura "2026-11" pela forma "MINIMO"
    E que o cartão está "BLOQUEADO"
    Quando a data atual passa a ser "17/12/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-11" está "PAGA_PARCIALMENTE"
    E o cartão está "ATIVO"

  # RN009
  Cenário: A regularização não desfaz um bloqueio feito pelo próprio cliente
    Dado que o cliente bloqueou o cartão
    E que a data atual passa a ser "16/12/2026" e as faturas do cartão são atualizadas
    E que paguei a fatura "2026-11" pela forma "MINIMO"
    Quando a data atual passa a ser "17/12/2026" e as faturas do cartão são atualizadas
    Então o cartão está "BLOQUEADO"

  # RN006, RN007
  Cenário: O atraso gera multa e mora na fatura seguinte, somadas ao rotativo
    Dado que a data atual passa a ser "16/12/2026" e as faturas do cartão são atualizadas
    E que paguei a fatura "2026-11" pela forma "MINIMO"
    Quando a data atual passa a ser "26/12/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-12" tem os lançamentos:
      | data       | descricao                                                          | valor  |
      | 20/11/2026 | Loja Exemplo, parcela 2 de 3                                       | 200.00 |
      | 10/12/2026 | Saldo remanescente da fatura nov/2026                              | 297.50 |
      | 25/12/2026 | Encargos do rotativo da fatura nov/2026 (12% ao mês por 15 dias)   | 17.85  |
      | 25/12/2026 | Multa de 2% e juros de mora da fatura nov/2026 (6 dias de atraso)  | 7.70   |
    E a fatura "2026-12" tem total de "523.05" e mínimo de "78.45"

  # RN007
  Cenário: A fatura paga pelo total depois do vencimento também gera multa e mora
    Dado que a data atual passa a ser "13/12/2026" e as faturas do cartão são atualizadas
    E que paguei a fatura "2026-11" pela forma "TOTAL"
    Quando a data atual passa a ser "26/12/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-11" está "PAGA"
    E a fatura "2026-12" tem os lançamentos:
      | data       | descricao                                                          | valor  |
      | 20/11/2026 | Loja Exemplo, parcela 2 de 3                                       | 200.00 |
      | 25/12/2026 | Multa de 2% e juros de mora da fatura nov/2026 (3 dias de atraso)  | 7.35   |

  # RN006, RN007, RN009
  Cenário: Sem pagamento até o fechamento seguinte, a dívida vai com rotativo, multa e mora e o cartão segue bloqueado
    Quando a data atual passa a ser "26/12/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-12" tem os lançamentos:
      | data       | descricao                                                          | valor  |
      | 20/11/2026 | Loja Exemplo, parcela 2 de 3                                       | 200.00 |
      | 10/12/2026 | Saldo remanescente da fatura nov/2026                              | 350.00 |
      | 25/12/2026 | Encargos do rotativo da fatura nov/2026 (12% ao mês por 15 dias)   | 21.00  |
      | 25/12/2026 | Multa de 2% e juros de mora da fatura nov/2026 (15 dias de atraso) | 8.75   |
    E o cartão está "BLOQUEADO"

  # RN009
  Cenário: Quando a dívida foi para a fatura seguinte, pagar o mínimo dela desbloqueia o cartão
    Dado que a data atual passa a ser "26/12/2026" e as faturas do cartão são atualizadas
    E que paguei a fatura "2026-12" pela forma "MINIMO"
    Quando a data atual passa a ser "27/12/2026" e as faturas do cartão são atualizadas
    Então o cartão está "ATIVO"
