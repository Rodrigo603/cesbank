# language: pt
@F003
Funcionalidade: Pagamento e agendamento de boleto

  @RN001
  Esquema do Cenário: Recusar código com dígito verificador incorreto
    Dado um boleto com erro no verificador <verificador>
    Quando o cliente informar o código do boleto
    Então a operação deve ser recusada com o código "BoletoInvalido"

    Exemplos:
      | verificador              |
      | do primeiro campo        |
      | do segundo campo         |
      | do terceiro campo        |
      | geral do código de barras |

  @RN002
  Cenário: Apresentar os dados codificados no boleto
    Dado um boleto válido com vencimento e valor nominal no código
    Quando o cliente informar a linha digitável
    Então a confirmação deve mostrar o vencimento e o valor nominal do código
    E esses dois campos devem permanecer somente para leitura

  @RN003
  Cenário: Recusar o segundo pagamento do mesmo título
    Dado um boleto já liquidado a partir de sua linha digitável
    Quando o cliente tentar pagar pelo código de barras equivalente
    Então a operação deve ser recusada com o código "BoletoJaLiquidado"
    E nenhum novo débito deve ser registrado

  @RN004
  Cenário: Recalcular os encargos para a data efetiva
    Dado um boleto com condições de multa, juros e desconto
    Quando a data efetiva de liquidação for diferente da data da consulta
    Então a confirmação deve mostrar o valor calculado para a data efetiva

  @RN005
  Cenário: Recusar pagamento de vencido fora do prazo
    Dado um boleto cujo prazo aceito para pagamento de vencido expirou
    Quando o cliente tentar iniciar o pagamento
    Então a operação deve ser recusada com o código "BoletoVencidoForaDoPrazo"
    E o cliente deve ser orientado a obter segunda via

  @RN006
  Cenário: Informar liquidação no próximo dia útil
    Dado um boleto pagável e o horário limite de liquidação já encerrado
    Quando o cliente abrir a confirmação de pagamento
    Então a confirmação deve mostrar o próximo dia útil como data de liquidação

  @RN007
  Esquema do Cenário: Recusar a execução sem saldo ou limite diário
    Dado um boleto elegível para pagamento na data de execução
    E a conta pagadora está com <restrição>
    Quando o pagamento for executado
    Então a operação deve ser recusada com o código "<código>"
    E nenhum novo débito deve ser registrado

    Exemplos:
      | restrição                  | código                |
      | saldo disponível insuficiente | SaldoInsuficiente |
      | limite diário insuficiente    | LimiteDiarioExcedido |

  @RN008
  Cenário: Agendar para o vencimento com saldo insuficiente no cadastro
    Dado um boleto válido cujo vencimento ainda é futuro
    E a conta pagadora ainda não tem saldo para o pagamento
    Quando o cliente solicitar o agendamento para o vencimento
    Então o pagamento deve ficar agendado para o vencimento
    E nenhum débito deve ser efetuado no ato do agendamento

  @RN009
  Cenário: Informar ao executor que deve tratar saldo insuficiente
    Dado um boleto elegível para pagamento na data de execução
    E a conta pagadora está com saldo disponível insuficiente
    Quando a F4 solicitar a execução do pagamento agendado
    Então a operação deve ser recusada com o código "SaldoInsuficiente"
    E nenhum novo débito deve ser registrado

  @RN009
  Cenário: Cancelar o pagamento até a véspera da execução
    Dado um pagamento agendado para amanhã
    Quando o cliente solicitar seu cancelamento hoje
    Então o cancelamento deve ser encaminhado à F4 com o cliente solicitante

  @RN003 @RN009
  Cenário: Repetir a mesma ocorrência sem duplicar o débito
    Dado um boleto elegível para pagamento na data de execução
    Quando a F4 repetir a mesma ocorrência após a liquidação
    Então nenhum novo débito deve ser registrado

  @RN010
  Cenário: Registrar lançamento e emitir comprovante
    Dado um boleto pagável e uma conta com saldo e limite suficientes
    Quando o pagamento for efetivado
    Então a integração deve receber o pagamento para lançamento do tipo boleto
    E o comprovante deve conter código de autenticação, linha digitável, valor nominal, encargos, valor pago e data de liquidação

  @RN011
  Cenário: Usar a mesma confirmação nas duas entradas
    Dado um boleto em aberto vinculado ao CPF do cliente
    Quando o cliente consultar a confirmação pela lista e pelo código do boleto
    Então as duas confirmações devem mostrar os mesmos dados e condições de pagamento

  @RN012
  Cenário: Rejeitar um boleto ainda não pago
    Dado um boleto em aberto na lista vinculada ao CPF do cliente
    Quando o cliente rejeitar o boleto e informar o motivo
    Então o boleto deve permanecer visível na lista como rejeitado
    E o boleto deve ficar impedido de ser pago
    E o beneficiário deve ser notificado

  @RN013
  Cenário: Recorrer dentro do prazo sem alterar o vencimento
    Dado um boleto rejeitado com prazo para recurso em aberto
    Quando o beneficiário do boleto enviar justificativa e anexos dentro do prazo
    Então o boleto deve ficar como rejeitado recorrido
    E o boleto deve ficar impedido de ser pago até a decisão do cliente
    E o vencimento original deve ser preservado

  @RN014
  Cenário: Pagar um boleto depois de consultar as evidências
    Dado um boleto rejeitado recorrido, ainda dentro do prazo aceito para pagamento
    Quando o cliente consultar as evidências e confirmar o pagamento
    E o pagamento for efetivado
    Então o boleto deve ficar liquidado
    E a rejeição deve ser encerrada

  @RN014
  Cenário: Manter a rejeição depois de consultar as evidências
    Dado um boleto rejeitado recorrido
    Quando o cliente consultar as evidências e decidir manter a rejeição
    Então o boleto deve continuar impedido de ser pago
