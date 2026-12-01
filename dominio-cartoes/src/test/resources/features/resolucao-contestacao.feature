# language: pt
Funcionalidade: Devolver à cobrança a compra cuja contestação foi decidida (F011 e F012)
  Para que a fatura reflita a decisão sobre a contestação
  Como cliente do Cesbank
  Quero receber o estorno quando a contestação for procedente e pagar a compra com os encargos quando for improcedente

  Contexto:
    Dado que o cliente "u" tem um cartão de crédito com limite de "20000.00"
    E que o cartão tem as compras:
      | data       | estabelecimento | valor  | parcelas | taxa |
      | 20/11/2026 | Loja Exemplo    | 600.00 | 3        | 0    |
      | 25/11/2026 | Padaria         | 150.00 | 1        | 0    |
    E que a data atual é "20/11/2026"
    E que as faturas do cartão foram atualizadas
    E que a data atual passa a ser "26/11/2026" e as faturas do cartão são atualizadas
    E que a compra em "Loja Exemplo" foi contestada pelo protocolo "2026-0000000001"
    E que paguei a fatura "2026-11" pela forma "TOTAL"
    E que a data atual passa a ser "01/12/2026" e as faturas do cartão são atualizadas

  # F012 RN011
  Cenário: Improcedente: o que estava suspenso volta à cobrança com os encargos devidos
    Quando a contestação "2026-0000000001" da compra em "Loja Exemplo" é resolvida como improcedente
    Então o lançamento "Loja Exemplo, parcela 1 de 3" da fatura "2026-11" foi retomado
    E a data atual passa a ser "26/12/2026" e as faturas do cartão são atualizadas
    E a fatura "2026-12" tem os lançamentos:
      | data       | descricao                                                          | valor  |
      | 20/11/2026 | Loja Exemplo, parcela 2 de 3                                       | 200.00 |
      | 01/12/2026 | Cobrança retomada após a contestação 2026-0000000001: Loja Exemplo | 200.00 |
      | 25/12/2026 | Encargos do rotativo da fatura nov/2026 (12% ao mês por 15 dias)   | 12.00  |
    E a fatura "2026-12" tem total de "412.00" e mínimo de "61.80"

  # F012 RN008
  Cenário: Procedente com devolução total: o crédito cobre a compra e sobra saldo credor
    Quando a contestação "2026-0000000001" da compra em "Loja Exemplo" é resolvida como procedente com devolução de "600.00"
    E a data atual passa a ser "26/12/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-12" tem os lançamentos:
      | data       | descricao                                                          | valor   |
      | 20/11/2026 | Loja Exemplo, parcela 2 de 3                                       | 200.00  |
      | 01/12/2026 | Cobrança retomada após a contestação 2026-0000000001: Loja Exemplo | 200.00  |
      | 01/12/2026 | Estorno da contestação 2026-0000000001: Loja Exemplo               | -600.00 |
    E a fatura "2026-12" está "PAGA"
    E a data atual passa a ser "26/01/2027" e as faturas do cartão são atualizadas
    E a fatura "2027-01" tem os lançamentos:
      | data       | descricao                      | valor   |
      | 20/11/2026 | Loja Exemplo, parcela 3 de 3   | 200.00  |
      | 10/01/2027 | Saldo credor da fatura dez/2026 | -200.00 |
    E a fatura "2027-01" está "PAGA"

  # F012 RN008
  Cenário: Procedente com devolução parcial: o cliente paga a diferença
    Quando a contestação "2026-0000000001" da compra em "Loja Exemplo" é resolvida como procedente com devolução de "250.00"
    E a data atual passa a ser "26/12/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-12" tem total de "150.00" e mínimo de "22.50"

  Cenário: Só a contestação que suspendeu a compra pode resolvê-la
    Quando a contestação "2026-0000000009" da compra em "Loja Exemplo" é resolvida como improcedente
    Então a operação é recusada com a mensagem "A compra não está em contestação pelo protocolo 2026-0000000009"
