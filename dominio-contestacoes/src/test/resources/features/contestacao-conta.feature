# language: pt
Funcionalidade: Contestar uma transação da conta (F012)
  Para recuperar um valor transferido por fraude ou engano
  Como cliente do Cesbank
  Quero contestar a transferência, ter o valor retido na conta que recebeu e recebê-lo de volta se a contestação for procedente

  Contexto:
    Dado que as transações da conta contestáveis são:
      | referencia                       | cliente | descricao                                     | valor  | data       |
      | E12345678202611251000Abc12345678 | u       | Transferência para Loja Central em 25/11/2026 | 300.00 | 25/11/2026 |
    E que o cliente autenticado é "u"
    E que agora é "01/12/2026 10:00"

  # RN005, RN012
  Cenário: Com indício de fraude, o valor é bloqueado na conta que o recebeu
    Quando eu contesto a transação "E12345678202611251000Abc12345678" com indício de fraude
    Então "300.00" ficam bloqueados na conta que recebeu a transação "E12345678202611251000Abc12345678"
    E o cliente "u" recebe por último a notificação "Contestação 2026-0000000001 aberta: Transferência para Loja Central em 25/11/2026, R$ 300,00. Resposta até 15/12/2026. O valor foi bloqueado cautelarmente na conta que o recebeu."

  # RN005
  Cenário: Sem indício de fraude não há bloqueio
    Quando eu contesto a transação "E12345678202611251000Abc12345678" sem indício de fraude
    Então nenhum valor é bloqueado na conta que recebeu a transação "E12345678202611251000Abc12345678"

  # RN005, RN007
  Cenário: A decisão improcedente libera o valor bloqueado
    Dado que contestei a transação "E12345678202611251000Abc12345678" com indício de fraude
    E que o usuário autenticado é o analista "a"
    E que o analista iniciou a análise da contestação "2026-0000000001"
    Quando o analista decide improcedente a contestação "2026-0000000001" com a justificativa "Transferência autorizada pelo cliente"
    Então "300.00" são liberados na conta que recebeu a transação "E12345678202611251000Abc12345678"
    E o bloqueio da contestação "2026-0000000001" está liberado

  # RN008, RN009
  Cenário: Procedente: a devolução fica pendente até a rotina, que a efetiva dentro do prazo
    Dado que contestei a transação "E12345678202611251000Abc12345678" com indício de fraude
    E que o usuário autenticado é o analista "a"
    E que agora é "02/12/2026 09:00"
    E que o analista iniciou a análise da contestação "2026-0000000001"
    E que o analista decidiu procedente a contestação "2026-0000000001" devolvendo "300.00" pelo motivo "MD06"
    E que a devolução da contestação "2026-0000000001" ainda não foi efetivada
    Quando agora é "03/12/2026 09:00" e a rotina de devoluções roda
    Então a transação "E12345678202611251000Abc12345678" é devolvida com "300.00" pelo motivo "MD06", liberando "300.00" bloqueados
    E a devolução da contestação "2026-0000000001" foi efetivada em "03/12/2026 09:00"
    E o bloqueio da contestação "2026-0000000001" está liberado
    E o cliente "u" recebe por último a notificação "Devolução de R$ 300,00 efetivada na sua conta. Contestação 2026-0000000001."

  # RN009
  Cenário: Depois do prazo do motivo, a rotina não efetiva a devolução
    Dado que contestei a transação "E12345678202611251000Abc12345678" sem indício de fraude
    E que o usuário autenticado é o analista "a"
    E que agora é "02/12/2026 09:00"
    E que o analista iniciou a análise da contestação "2026-0000000001"
    E que o analista decidiu procedente a contestação "2026-0000000001" devolvendo "300.00" pelo motivo "MD06"
    Quando agora é "06/12/2026 09:00" e a rotina de devoluções roda
    Então a devolução da contestação "2026-0000000001" ainda não foi efetivada

  # RN008
  Cenário: Se a conta que recebeu não tem saldo, a devolução continua pendente
    Dado que contestei a transação "E12345678202611251000Abc12345678" sem indício de fraude
    E que o usuário autenticado é o analista "a"
    E que agora é "02/12/2026 09:00"
    E que o analista iniciou a análise da contestação "2026-0000000001"
    E que o analista decidiu procedente a contestação "2026-0000000001" devolvendo "300.00" pelo motivo "MD06"
    E que a conta que recebeu não tem saldo para a devolução
    Quando agora é "03/12/2026 09:00" e a rotina de devoluções roda
    Então a devolução da contestação "2026-0000000001" ainda não foi efetivada
