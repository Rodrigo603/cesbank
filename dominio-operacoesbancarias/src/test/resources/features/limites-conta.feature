# language: pt
Funcionalidade: Configuração de limites da conta (F007)
  Como titular de uma conta bancária
  Quero consultar e alterar os limites de movimentação
  Para ajustar os limites da minha conta com confirmação e histórico

  Contexto:
    Dado uma conta própria ativa do cliente autenticado
    E a qualificação vigente possui tetos bancários definidos
    E o provedor de segundo fator está disponível

  Cenário: Consultar os quatro limites vigentes e seus tetos
    Dado a conta possui limites diário "3000.00", por transação "1000.00", noturno "500.00" e saque "400.00"
    Quando o cliente consulta os limites
    Então recebe os quatro valores vigentes independentes
    E recebe os tetos correspondentes à qualificação vigente
    E nenhuma alteração é registrada

  Cenário: Aplicar redução após confirmar segundo fator
    Dado os limites vigentes são diário "3000.00", por transação "1000.00", noturno "500.00" e saque "400.00"
    Quando o cliente solicita reduzir o limite por transação para "800.00"
    E confirma a solicitação com segundo fator válido
    Então o limite por transação "800.00" passa a valer imediatamente
    E os demais limites permanecem inalterados
    E o histórico registra valor anterior, valor solicitado, solicitação e vigência

  Cenário: Manter limite anterior durante carência de aumento
    Dado o limite diário vigente é "3000.00"
    E a política define carência de 48 horas
    Quando o cliente solicita aumentar o limite diário para "5000.00"
    E confirma a solicitação com segundo fator válido
    Então a solicitação fica pendente até completar a carência
    E o limite diário "3000.00" continua vigente antes da data efetiva
    Quando a carência termina
    Então o limite diário "5000.00" passa a valer
    E o histórico preserva os valores anterior e solicitado e os instantes de solicitação e vigência

  Cenário: Exigir segundo fator também para redução
    Dado os limites vigentes são válidos
    Quando o cliente solicita reduzir o limite de saque
    Então a solicitação não é aplicada antes da confirmação adicional
    E o limite anterior permanece vigente

  Cenário: Recusar código de segundo fator inválido ou expirado
    Dado o cliente solicitou uma alteração de limites válida
    Quando confirma com segundo fator inválido ou expirado
    Então a alteração não é aplicada nem agendada
    E os limites efetivos permanecem inalterados

  Cenário: Recusar valor negativo
    Dado os limites vigentes são válidos
    Quando o cliente solicita um limite diário de "-1.00"
    Então a solicitação é recusada por valor negativo
    E nenhum histórico de alteração é criado

  Esquema do Cenário: Recusar valor acima do teto da qualificação
    Dado o teto bancário do limite <limite> é "<teto>"
    Quando o cliente solicita para esse limite o valor "<solicitado>"
    Então a solicitação é recusada por exceder o teto bancário
    E nenhum limite vigente é alterado

    Exemplos:
      | limite       | teto     | solicitado |
      | diario       | 20000.00 | 20000.01   |
      | transacao    | 5000.00  | 5000.01    |
      | saque        | 3000.00  | 3000.01    |

  Cenário: Recusar limite noturno maior que limite diurno por transação
    Dado o limite por transação vigente é "1000.00"
    Quando o cliente solicita aumentar o limite noturno para "1200.00"
    Então a solicitação é recusada porque o noturno não pode exceder o limite diurno por transação
    E nenhum limite vigente é alterado

  Cenário: Aplicar limite noturno no intervalo definido independentemente do diário
    Dado o limite diário vigente é "3000.00"
    E o limite noturno vigente é "500.00"
    Quando uma operação ocorre às 22 horas em America/Sao_Paulo
    Então a consulta de limite efetivo retorna o limite noturno "500.00"
    E não usa o limite diário como limite noturno

  Cenário: Recusar solicitação que mistura aumento e redução
    Dado os limites vigentes são diário "3000.00", por transação "1000.00", noturno "500.00" e saque "400.00"
    Quando o cliente solicita limite diário "3500.00" e limite de saque "300.00"
    Então a solicitação inteira é recusada por misturar aumento e redução
    E nenhum segundo fator é solicitado
    E nenhum limite é alterado

  Cenário: Substituir aumento pendente por nova solicitação
    Dado existe aumento pendente do limite diário de "3000.00" para "5000.00"
    E o limite vigente continua "3000.00"
    Quando o cliente solicita novo aumento do limite diário para "4500.00"
    E confirma a nova solicitação com segundo fator válido
    Então a solicitação anterior fica substituída e preservada no histórico
    E a nova solicitação inicia uma nova carência
    E o limite vigente continua "3000.00" até a nova data efetiva

  Cenário: Impedir que cliente altere limites de outra conta
    Dado a conta informada pertence a outro cliente
    Quando o cliente autenticado consulta ou solicita alteração dos limites dessa conta
    Então a operação é recusada sem revelar os limites do terceiro

  Cenário: Consultar histórico somente da conta própria
    Dado a conta própria possui alterações anteriores e a conta de outro cliente possui outras alterações
    Quando o cliente consulta o histórico da própria conta
    Então recebe somente as alterações da conta própria
    E cada item informa anterior, solicitado, instante de solicitação e vigência
