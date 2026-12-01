# language: pt
Funcionalidade: Suspender da cobrança a compra contestada (F011 e F012)
  Para não pagar por uma compra enquanto ela está em contestação
  Como cliente do Cesbank
  Quero que a compra contestada saia do total, do mínimo e do rotativo das faturas até a decisão

  Contexto:
    Dado que o cliente "u" tem um cartão de crédito com limite de "20000.00"
    E que o cartão tem as compras:
      | data       | estabelecimento | valor  | parcelas | taxa |
      | 20/11/2026 | Loja Exemplo    | 600.00 | 3        | 0    |
      | 25/11/2026 | Padaria         | 150.00 | 1        | 0    |
    E que a data atual é "20/11/2026"
    E que as faturas do cartão foram atualizadas
    E que a data atual passa a ser "26/11/2026" e as faturas do cartão são atualizadas

  # F012 RN011
  Cenário: A compra contestada sai do total e do mínimo da fatura em cobrança
    Quando a compra em "Loja Exemplo" é contestada pelo protocolo "2026-0000000001"
    Então o lançamento "Loja Exemplo, parcela 1 de 3" da fatura "2026-11" está suspenso
    E a fatura "2026-11" tem total de "150.00" e mínimo de "22.50"

  # F012 RN011
  Cenário: As parcelas seguintes da compra contestada entram suspensas
    Dado que a compra em "Loja Exemplo" foi contestada pelo protocolo "2026-0000000001"
    E que paguei a fatura "2026-11" pela forma "TOTAL"
    Quando a data atual passa a ser "26/12/2026" e as faturas do cartão são atualizadas
    Então o lançamento "Loja Exemplo, parcela 2 de 3" da fatura "2026-12" está suspenso
    E a fatura "2026-12" tem total de "0.00" e mínimo de "0.00"

  # F012 RN011
  Cenário: A compra contestada não gera encargos de rotativo
    Dado que a compra em "Loja Exemplo" foi contestada pelo protocolo "2026-0000000001"
    E que paguei a fatura "2026-11" pela forma "MINIMO"
    Quando a data atual passa a ser "26/12/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-12" tem o lançamento "Saldo remanescente da fatura nov/2026" de "127.50"
    E a fatura "2026-12" tem o lançamento "Encargos do rotativo da fatura nov/2026 (12% ao mês por 15 dias)" de "7.65"

  # F012 RN004
  Cenário: A compra não pode ser suspensa por duas contestações
    Dado que a compra em "Loja Exemplo" foi contestada pelo protocolo "2026-0000000001"
    Quando a compra em "Loja Exemplo" é contestada pelo protocolo "2026-0000000002"
    Então a operação é recusada com a mensagem "A compra já está em contestação: 2026-0000000001"
