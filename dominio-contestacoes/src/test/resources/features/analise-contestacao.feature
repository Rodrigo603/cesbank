# language: pt
Funcionalidade: Analisar, decidir e encerrar a contestação (F012)
  Para responder ao cliente dentro do prazo e devolver o que for devido
  Como analista do Cesbank
  Quero analisar a ocorrência, prorrogar o prazo quando necessário, decidir com a devolução e encerrar

  Contexto:
    Dado que as compras de cartão contestáveis são:
      | referencia | cliente | descricao                  | valor  | data       |
      | 7          | u       | Loja Exemplo em 20/11/2026 | 600.00 | 20/11/2026 |
    E que o cliente autenticado é "u"
    E que agora é "01/12/2026 10:00"
    E que contestei a compra "7"
    E que o usuário autenticado é o analista "a"
    E que agora é "02/12/2026 09:00"

  # RN007, RN012
  Cenário: O analista inicia a análise e o cliente é avisado
    Quando o analista inicia a análise da contestação "2026-0000000001"
    Então a contestação "2026-0000000001" está "EM_ANALISE"
    E o histórico da contestação "2026-0000000001" tem a situação "EM_ANALISE" registrada em "02/12/2026 09:00" por "a"
    E o cliente "u" recebe por último a notificação "Contestação 2026-0000000001 em análise. Resposta até 15/12/2026."

  # RN006
  Cenário: A prorrogação estende o prazo por mais 10 dias úteis
    Quando o analista prorroga a contestação "2026-0000000001" com a justificativa "Aguardando o estabelecimento"
    Então a contestação "2026-0000000001" deve ser respondida até "30/12/2026"
    E o cliente "u" recebe por último a notificação "Contestação 2026-0000000001 prorrogada até 30/12/2026: Aguardando o estabelecimento"

  # RN006
  Cenário: A prorrogação é admitida uma única vez
    Dado que o analista prorrogou a contestação "2026-0000000001"
    Quando o analista prorroga a contestação "2026-0000000001" com a justificativa "Mais uma vez"
    Então a operação é recusada com a mensagem "A prorrogação é admitida uma única vez"

  # RN006
  Cenário: A prorrogação exige justificativa
    Quando o analista prorroga a contestação "2026-0000000001" com a justificativa " "
    Então a operação é recusada com a mensagem "Justifique a prorrogação"

  # RN007
  Cenário: Só se decide depois de iniciar a análise
    Quando o analista decide procedente a contestação "2026-0000000001" devolvendo "600.00" pelo motivo "MD06"
    Então a operação é recusada com a mensagem "A contestação não pode passar de ABERTA para PROCEDENTE"

  # RN008, RN009, RN011, RN012
  Cenário: Procedente com devolução total: o crédito entra na fatura e a devolução é efetivada
    Dado que o analista iniciou a análise da contestação "2026-0000000001"
    Quando o analista decide procedente a contestação "2026-0000000001" devolvendo "600.00" pelo motivo "MD06"
    Então a contestação "2026-0000000001" está "PROCEDENTE"
    E a cobrança da compra "7" é resolvida como procedente com crédito de "600.00"
    E a devolução da contestação "2026-0000000001" deve ser iniciada até "05/12/2026 09:00" e efetivada até "05/12/2026 15:00"
    E a devolução da contestação "2026-0000000001" foi efetivada em "02/12/2026 09:00"
    E o cliente "u" recebe por último a notificação "Devolução de R$ 600,00 efetivada como crédito na fatura do cartão. Contestação 2026-0000000001."

  # RN008
  Cenário: A devolução pode ser parcial
    Dado que o analista iniciou a análise da contestação "2026-0000000001"
    Quando o analista decide procedente a contestação "2026-0000000001" devolvendo "250.00" pelo motivo "FR01"
    Então a cobrança da compra "7" é resolvida como procedente com crédito de "250.00"

  # RN008
  Cenário: A devolução não passa do valor contestado
    Dado que o analista iniciou a análise da contestação "2026-0000000001"
    Quando o analista decide procedente a contestação "2026-0000000001" devolvendo "600.01" pelo motivo "MD06"
    Então a operação é recusada com a mensagem "A devolução não pode passar do valor contestado, de R$ 600,00"

  # RN009
  Cenário: Na falha operacional, a devolução tem 48 horas para ser efetivada
    Dado que o analista iniciou a análise da contestação "2026-0000000001"
    Quando o analista decide procedente a contestação "2026-0000000001" devolvendo "600.00" pelo motivo "BE08"
    Então a devolução da contestação "2026-0000000001" deve ser iniciada até "04/12/2026 09:00" e efetivada até "04/12/2026 09:00"

  # RN007, RN011, RN012
  Cenário: Improcedente com justificativa: a compra volta à cobrança
    Dado que o analista iniciou a análise da contestação "2026-0000000001"
    Quando o analista decide improcedente a contestação "2026-0000000001" com a justificativa "Compra feita com o cartão e a senha do cliente"
    Então a contestação "2026-0000000001" está "IMPROCEDENTE"
    E a cobrança da compra "7" é resolvida como improcedente
    E o cliente "u" recebe por último a notificação "Contestação 2026-0000000001 improcedente: Compra feita com o cartão e a senha do cliente. A compra volta à cobrança na próxima fatura."

  # RN007
  Cenário: A decisão improcedente exige justificativa
    Dado que o analista iniciou a análise da contestação "2026-0000000001"
    Quando o analista decide improcedente a contestação "2026-0000000001" com a justificativa " "
    Então a operação é recusada com a mensagem "Justifique a decisão improcedente"

  # RN007, RN012
  Cenário: O analista encerra a ocorrência decidida
    Dado que o analista iniciou a análise da contestação "2026-0000000001"
    E que o analista decidiu procedente a contestação "2026-0000000001" devolvendo "600.00" pelo motivo "MD06"
    Quando o analista encerra a contestação "2026-0000000001"
    Então a contestação "2026-0000000001" está "ENCERRADA"
    E o cliente "u" recebe por último a notificação "Contestação 2026-0000000001 encerrada."

  # RN004, RN007
  Cenário: Depois de encerrada, a mesma compra pode ser contestada de novo
    Dado que o analista iniciou a análise da contestação "2026-0000000001"
    E que o analista decidiu improcedente a contestação "2026-0000000001"
    E que o analista encerrou a contestação "2026-0000000001"
    E que o cliente autenticado é "u"
    Quando eu contesto a compra "7" pelo motivo "Apareceu de novo"
    Então a contestação é aberta com o protocolo "2026-0000000002"

  Cenário: O cliente não analisa contestações
    Dado que o cliente autenticado é "u"
    Quando o analista inicia a análise da contestação "2026-0000000001"
    Então a contestação é recusada por falta de autorização
