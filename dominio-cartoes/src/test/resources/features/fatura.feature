# language: pt
Funcionalidade: Fechar e consultar a fatura do cartão de crédito (F011)
  Para saber quanto devo e até quando pagar
  Como cliente do Cesbank
  Quero que as compras de cada ciclo sejam reunidas numa fatura fechada no dia 25, com total, mínimo e vencimento

  Contexto:
    Dado que o cliente "u" tem um cartão de crédito com limite de "20000.00"
    E que o cartão tem as compras:
      | data       | estabelecimento | valor  | parcelas | taxa |
      | 20/11/2026 | Loja Exemplo    | 600.00 | 3        | 0    |
      | 25/11/2026 | Padaria         | 150.00 | 1        | 0    |
      | 26/11/2026 | Farmácia        | 80.00  | 1        | 0    |
    E que a data atual é "20/11/2026"

  # RN001, RN011
  Cenário: A fatura do ciclo corrente começa aberta
    Quando as faturas do cartão são atualizadas
    Então o cartão tem uma fatura aberta do ciclo "2026-11"
    E a fatura "2026-11" tem o histórico:
      | situacao | responsavel |
      | ABERTA   | sistema     |

  # RN001
  Cenário: No dia do fechamento a fatura ainda está aberta
    Dado que as faturas do cartão foram atualizadas
    Quando a data atual passa a ser "25/11/2026" e as faturas do cartão são atualizadas
    Então o cartão tem uma fatura aberta do ciclo "2026-11"

  # RN001, RN002, RN004
  Cenário: Depois do dia 25 a fatura fecha com as compras do ciclo
    Dado que as faturas do cartão foram atualizadas
    Quando a data atual passa a ser "26/11/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-11" está "FECHADA"
    E a fatura "2026-11" tem os lançamentos:
      | data       | descricao                    | valor  |
      | 20/11/2026 | Loja Exemplo, parcela 1 de 3 | 200.00 |
      | 25/11/2026 | Padaria                      | 150.00 |
    E a fatura "2026-11" tem total de "350.00" e mínimo de "52.50"
    E o cartão tem uma fatura aberta do ciclo "2026-12"

  # RN002, RN006, RN007
  Cenário: A fatura seguinte reúne a parcela do mês, as compras feitas depois do fechamento e o que não foi pago
    Dado que as faturas do cartão foram atualizadas
    Quando a data atual passa a ser "26/12/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-12" tem os lançamentos:
      | data       | descricao                                                        | valor  |
      | 20/11/2026 | Loja Exemplo, parcela 2 de 3                                     | 200.00 |
      | 26/11/2026 | Farmácia                                                         | 80.00  |
      | 10/12/2026 | Saldo remanescente da fatura nov/2026                            | 350.00 |
      | 25/12/2026 | Encargos do rotativo da fatura nov/2026 (12% ao mês por 15 dias) | 21.00  |
      | 25/12/2026 | Multa de 2% e juros de mora da fatura nov/2026 (15 dias de atraso) | 8.75   |
    E a fatura "2026-12" tem total de "659.75" e mínimo de "98.96"

  # RN001
  Cenário: Quando vários fechamentos passaram, cada ciclo vira uma fatura
    Dado que as faturas do cartão foram atualizadas
    Quando a data atual passa a ser "26/01/2027" e as faturas do cartão são atualizadas
    Então as faturas "2026-11", "2026-12" e "2027-01" estão disponíveis
    E a fatura "2026-11" está "EM_ATRASO"
    E a fatura "2027-01" está "FECHADA"
    E o cartão tem uma fatura aberta do ciclo "2027-02"

  # RN002
  Cenário: A parcela com encargos de parcelamento entra na fatura pelo valor com encargos
    Dado que o cartão também tem a compra de "600.00" em 3 parcelas com taxa de "2.00" por cento em "Eletro Loja" em "21/11/2026"
    E que as faturas do cartão foram atualizadas
    Quando a data atual passa a ser "26/11/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-11" tem o lançamento "Eletro Loja, parcela 1 de 3" de "208.05"
    E a fatura "2026-11" tem total de "558.05" e mínimo de "83.70"

  # RN004
  Cenário: O valor mínimo é arredondado para baixo em centavos
    Dado que o cartão também tem a compra de "33.33" em 1 parcelas com taxa de "0" por cento em "Banca" em "22/11/2026"
    E que as faturas do cartão foram atualizadas
    Quando a data atual passa a ser "26/11/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-11" tem total de "383.33" e mínimo de "57.49"

  # RN011
  Cenário: Cada mudança de situação fica registrada com data, hora e responsável
    Dado que as faturas do cartão foram atualizadas
    Quando a data atual passa a ser "26/11/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-11" tem o histórico:
      | situacao | momento          | responsavel |
      | ABERTA   | 20/11/2026 10:00 | sistema     |
      | FECHADA  | 26/11/2026 10:00 | sistema     |

  # RN011
  Cenário: Uma fatura fechada não pode ser fechada de novo
    Dado que as faturas do cartão foram atualizadas
    E que a data atual passa a ser "26/11/2026" e as faturas do cartão são atualizadas
    Quando o sistema tenta fechar de novo a fatura "2026-11"
    Então a operação é recusada com a mensagem "A fatura não pode passar de FECHADA para FECHADA"

  # RN001, RN011
  Cenário: A fatura não fecha antes do dia do fechamento
    Dado que as faturas do cartão foram atualizadas
    Quando o sistema tenta fechar a fatura aberta em "25/11/2026"
    Então a operação é recusada com a mensagem "A fatura do ciclo 2026-11 só fecha depois de 25/11/2026"

  # RN012
  Cenário: A fatura fechada fica disponível ao cliente no fechamento, antes do vencimento
    Dado que as faturas do cartão foram atualizadas
    Quando a data atual passa a ser "26/11/2026" e as faturas do cartão são atualizadas
    Então a fatura "2026-11" está disponível desde "25/11/2026", 15 dias antes do vencimento em "10/12/2026"
    E a fatura aberta do ciclo "2026-12" ainda não está disponível
    E o cliente vê a prévia da fatura aberta com o lançamento "Loja Exemplo, parcela 2 de 3" de "200.00"

  # RN003, RN008
  Cenário: Depois do fechamento, a parcela inteira, com encargos, passa a comprometer o limite
    Dado que o cartão também tem a compra de "600.00" em 3 parcelas com taxa de "2.00" por cento em "Eletro Loja" em "21/11/2026"
    E que as faturas do cartão foram atualizadas
    Então o limite disponível do cartão é "18570.00"
    Quando a data atual passa a ser "26/11/2026" e as faturas do cartão são atualizadas
    Então o limite disponível do cartão é "18558.00"

  Cenário: O cliente não vê a fatura do cartão de outro cliente
    Dado que as faturas do cartão foram atualizadas
    Quando o cliente "maria" consulta a fatura aberta do cartão
    Então a consulta é recusada por falta de autorização
