# language: pt
Funcionalidade: Abrir contestação de compra do cartão (F012)
  Para não pagar por uma compra que não reconheço
  Como cliente do Cesbank
  Quero contestar a compra, receber um protocolo e ter a cobrança suspensa até a decisão

  Contexto:
    Dado que as compras de cartão contestáveis são:
      | referencia | cliente | descricao                    | valor  | data       |
      | 7          | u       | Loja Exemplo em 20/11/2026   | 600.00 | 20/11/2026 |
      | 8          | maria   | Mercado Central em 21/11/2026 | 90.00  | 21/11/2026 |
    E que o cliente autenticado é "u"
    E que agora é "01/12/2026 10:00"

  # RN001, RN007
  Cenário: A contestação gera um protocolo do ano e começa aberta
    Quando eu contesto a compra "7" pelo motivo "Não reconheço esta compra"
    Então a contestação é aberta com o protocolo "2026-0000000001"
    E a contestação "2026-0000000001" está "ABERTA"

  # RN001
  Cenário: O sequencial do protocolo continua a partir do último do ano
    Dado que o último protocolo de 2026 é "2026-0000000041"
    Quando eu contesto a compra "7" pelo motivo "Não reconheço esta compra"
    Então a contestação é aberta com o protocolo "2026-0000000042"

  # RN006
  Cenário: O prazo de resposta é de 10 dias úteis depois da abertura
    Quando eu contesto a compra "7" pelo motivo "Não reconheço esta compra"
    Então a contestação "2026-0000000001" deve ser respondida até "15/12/2026"

  # RN006
  Cenário: Fins de semana e feriados nacionais não contam no prazo
    Dado que agora é "18/12/2026 10:00"
    Quando eu contesto a compra "7" pelo motivo "Não reconheço esta compra"
    Então a contestação "2026-0000000001" deve ser respondida até "05/01/2027"

  # RN002
  Cenário: Não é possível contestar a compra de outro cliente
    Quando eu contesto a compra "8" pelo motivo "Não reconheço esta compra"
    Então a contestação é recusada com a mensagem "A transação contestada deve existir e pertencer ao cliente"

  # RN002
  Cenário: Não é possível contestar uma compra que não existe
    Quando eu contesto a compra "99" pelo motivo "Não reconheço esta compra"
    Então a contestação é recusada com a mensagem "A transação contestada deve existir e pertencer ao cliente"

  # RN002
  Cenário: O motivo da contestação é obrigatório
    Quando eu contesto a compra "7" pelo motivo " "
    Então a contestação é recusada com a mensagem "Descreva o motivo da contestação"

  # RN003
  Cenário: A contestação é aceita até o 80º dia depois da compra
    Dado que agora é "08/02/2027 10:00"
    Quando eu contesto a compra "7" pelo motivo "Não reconheço esta compra"
    Então a contestação é aberta com o protocolo "2027-0000000001"

  # RN003
  Cenário: Depois de 80 dias a contestação é recusada
    Dado que agora é "09/02/2027 10:00"
    Quando eu contesto a compra "7" pelo motivo "Não reconheço esta compra"
    Então a contestação é recusada com a mensagem "O prazo para contestar, de 80 dias contados da data da transação, terminou em 08/02/2027"

  # RN004
  Cenário: Uma compra não pode ter duas contestações em aberto
    Dado que contestei a compra "7"
    Quando eu contesto a compra "7" pelo motivo "Contesto de novo"
    Então a contestação é recusada com a mensagem "Já existe a contestação 2026-0000000001 em aberto para esta transação"

  # RN011
  Cenário: A abertura suspende a cobrança da compra no cartão
    Quando eu contesto a compra "7" pelo motivo "Não reconheço esta compra"
    Então a cobrança da compra "7" é suspensa pela contestação "2026-0000000001"

  # RN012
  Cenário: O cliente é notificado da abertura e a mudança fica no histórico
    Quando eu contesto a compra "7" pelo motivo "Não reconheço esta compra"
    Então o cliente "u" recebe a notificação "Contestação 2026-0000000001 aberta: Loja Exemplo em 20/11/2026, R$ 600,00. Resposta até 15/12/2026."
    E o histórico da contestação "2026-0000000001" tem a situação "ABERTA" registrada em "01/12/2026 10:00" por "u"

  Cenário: Só o cliente abre contestações
    Dado que o usuário autenticado é o analista "a"
    Quando eu contesto a compra "7" pelo motivo "Não reconheço esta compra"
    Então a contestação é recusada por falta de autorização
