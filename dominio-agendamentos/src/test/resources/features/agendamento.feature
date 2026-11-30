# language: pt
@F004
Funcionalidade: Agendamento e recorrência de pagamentos

  @RN001
  Cenário: Ajustar sábado para segunda-feira
    Dado que hoje é "2026-11-30"
    Quando agendo "2026-12-05" com ajuste "SEGUINTE"
    Então a execução será em "2026-12-07"

  @RN001
  Cenário: Ajuste anterior não pode retornar ao presente
    Dado que hoje é "2026-12-04"
    Quando tento agendar "2026-12-05" com ajuste anterior
    Então o agendamento é recusado

  @RN002
  Cenário: Recorrência mensal preserva dia original
    Dado que hoje é "2026-11-30"
    Quando programo três ocorrências mensais desde "2027-01-31"
    Então as datas nominais serão "2027-01-31,2027-02-28,2027-03-31"

  @RN002
  Cenário: Recorrência exige término
    Dado que hoje é "2026-11-30"
    Quando tento programar recorrência sem término
    Então o agendamento é recusado

  @RN003 @RN004 @RN008
  Cenário: Confirmar uma única execução mesmo após reenvio
    Dado uma ocorrência pendente para "2026-12-01" sem consulta de saldo prévia
    Quando a operação é confirmada pela transação "transacao1"
    Então a ocorrência fica "EXECUTADA"
    E uma nova execução é impedida

  @RN005
  Cenário: Esgotar tentativas sem interromper a série
    Dado uma ocorrência pendente para "2026-12-01" sem consulta de saldo prévia
    Quando três tentativas falham por saldo insuficiente
    Então a ocorrência fica "FALHADA"
    E existe aviso pendente

  @RN006
  Cenário: Ocorrência executada não pode ser editada
    Dado uma ocorrência pendente para "2026-12-01" sem consulta de saldo prévia
    Quando a operação é confirmada pela transação "transacao1"
    Então editar a ocorrência é impedido

  @RN006
  Cenário: Tentativa sem confirmação não impede alteração
    Dado uma ocorrência pendente para "2026-12-01" sem consulta de saldo prévia
    Quando uma tentativa falha e altero valor e destino no mesmo dia
    Então a ocorrência fica "PENDENTE"
    E a alteração preserva a tentativa e usa nova referência financeira

  @RN006
  Cenário: Alterar dados cancelados não reabre a ocorrência
    Dado uma ocorrência pendente para "2026-12-01" sem consulta de saldo prévia
    Quando cancelo em "2026-11-30"
    E altero os dados da ocorrência cancelada
    Então a ocorrência fica "CANCELADA"

  @RN007
  Cenário: Cancelar até a véspera
    Dado uma ocorrência pendente para "2026-12-01" sem consulta de saldo prévia
    Quando cancelo em "2026-11-30"
    Então a ocorrência fica "CANCELADA"

  @RN007
  Cenário: Não cancelar no dia da execução
    Dado uma ocorrência pendente para "2026-12-01" sem consulta de saldo prévia
    Quando tento cancelar em "2026-12-01"
    Então o cancelamento é impedido

  @RN008
  Cenário: Falha definitiva gera aviso sem transação
    Dado uma ocorrência pendente para "2026-12-01" sem consulta de saldo prévia
    Quando o destino é recusado definitivamente
    Então a ocorrência fica "FALHADA"
    E existe aviso pendente
