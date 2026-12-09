# language: pt
Funcionalidade: F002 — Iniciação de transferência
  Contexto:
    Dado um cliente autenticado com conta de origem ativa e saldo de "5000.00"
    E uma conta de destino ativa de "Maria Souza de Oliveira" com CPF "12345678901"

  @RN001 @RN014
  Cenário: Transferência por chave Pix resolve o vínculo e gera comprovante
    Dado que a chave EMAIL "maria@exemplo.com" está vinculada à conta de destino
    Quando confirmo a transferência de "150.00" para a chave EMAIL "maria@exemplo.com" às "14:00"
    Então a transferência fica "EFETIVADA"
    E o comprovante registra a forma "CHAVE_PIX" e o documento do recebedor "***456789**"

  @RN001
  Cenário: Transferência por agência e número de conta
    Quando confirmo a transferência de "150.00" para a conta de destino às "14:00"
    Então a transferência fica "EFETIVADA"
    E o comprovante registra a forma "DADOS_BANCARIOS" e o documento do recebedor "***456789**"

  @RN001
  Cenário: Chave Pix sem vínculo é recusada
    Quando confirmo a transferência de "150.00" para a chave EMAIL "ninguem@exemplo.com" às "14:00"
    Então a requisição é recusada com "ChaveNaoEncontrada"
    E nenhuma transferência é registrada

  @RN001
  Cenário: Chave Pix fora do formato é recusada
    Quando confirmo a transferência de "150.00" para a chave PHONE "81999998888" às "14:00"
    Então a requisição é recusada com "ChaveInvalida"
    E nenhuma transferência é registrada

  @RN002
  Cenário: Conta de destino inexistente impede a transferência
    Quando confirmo a transferência de "150.00" para a agência "0001" e conta "999" às "14:00"
    Então a requisição é recusada com "ContaInexistenteOuInativa"
    E nenhuma transferência é registrada

  @RN002 @RN012
  Cenário: Conta de destino inativa gera transferência rejeitada
    Dado que a conta de destino está inativa
    Quando confirmo a transferência de "150.00" para a conta de destino às "14:00"
    Então a transferência fica "REJEITADA" com o código "ContaInexistenteOuInativa"
    E nenhuma conta é alterada

  @RN003
  Cenário: Origem e destino iguais são recusados
    Quando confirmo a transferência de "150.00" para a própria conta de origem às "14:00"
    Então a requisição é recusada com "mesma conta"
    E nenhuma transferência é registrada

  @RN004
  Cenário: Prévia exibe o recebedor mascarado
    Quando peço a prévia da transferência para a conta de destino
    Então a prévia exibe o nome "Maria S. de O.", o documento "***456789**", a instituição "12345678" e o tipo "CACC"

  @RN004
  Cenário: Transferência sem confirmação explícita é recusada
    Quando envio a transferência de "150.00" para a conta de destino sem confirmar
    Então a requisição é recusada com "Confirmação explícita"
    E nenhuma transferência é registrada

  @RN005
  Cenário: Saldo disponível considera os valores bloqueados
    Dado que a conta de origem tem "4900.00" bloqueados
    Quando confirmo a transferência de "150.00" para a conta de destino às "14:00"
    Então a transferência fica "REJEITADA" com o código "SaldoInsuficiente"
    E nenhuma conta é alterada

  @RN006
  Cenário: Soma do dia não ultrapassa o limite diário
    Dado que a conta de origem tem limites diário "1000.00", por transação "800.00" e noturno "500.00"
    E que a conta de origem já transferiu "900.00" hoje
    Quando confirmo a transferência de "150.00" para a conta de destino às "14:00"
    Então a transferência fica "REJEITADA" com o código "LimiteDiarioExcedido"

  @RN006 @F007
  Cenário: Limites vigentes da configuração de limites prevalecem sobre os da conta
    Dado que a configuração de limites define diário "300.00", por transação "200.00" e noturno "100.00"
    Quando confirmo a transferência de "250.00" para a conta de destino às "14:00"
    Então a transferência fica "REJEITADA" com o código "LimitePorTransacaoExcedido"

  @RN006 @F003
  Cenário: Pagamentos de boleto do dia contam no limite diário da transferência
    Dado que a conta de origem tem limites diário "1000.00", por transação "800.00" e noturno "500.00"
    E que a conta de origem já pagou "900.00" em boletos hoje
    Quando confirmo a transferência de "150.00" para a conta de destino às "14:00"
    Então a transferência fica "REJEITADA" com o código "LimiteDiarioExcedido"

  @RN006 @F003
  Cenário: Débito de boleto respeita o limite diário somado às transferências
    Dado que a conta de origem tem limites diário "1000.00", por transação "800.00" e noturno "500.00"
    E que a conta de origem já transferiu "600.00" hoje
    E que a conta de origem já pagou "300.00" em boletos hoje
    Então um débito de boleto de "150.00" às "14:00" é recusado com o código "LimiteDiarioExcedido"

  @RN007
  Cenário: Limite noturno restringe o valor entre 20h e 6h
    Quando confirmo a transferência de "1500.00" para a conta de destino às "22:30"
    Então a transferência fica "REJEITADA" com o código "LimiteNoturnoExcedido"

  @RN007
  Cenário: Fora do horário noturno vale o limite por transação
    Quando confirmo a transferência de "1500.00" para a conta de destino às "06:00"
    Então a transferência fica "EFETIVADA"

  @RN008
  Cenário: Valor acima do limite por transação é rejeitado
    Quando confirmo a transferência de "10000.01" para a conta de destino às "14:00"
    Então a transferência fica "REJEITADA" com o código "LimitePorTransacaoExcedido"

  @RN008 @RN013
  Cenário: Valor zero é recusado
    Quando confirmo a transferência de "0.00" para a conta de destino às "14:00"
    Então a requisição é recusada com "maior que zero"
    E nenhuma transferência é registrada

  @RN009
  Cenário: Débito e crédito ocorrem juntos com seus lançamentos
    Quando confirmo a transferência de "150.00" para a conta de destino às "14:00"
    Então a conta de origem fica com saldo "4850.00" e a de destino com "150.00"
    E são registrados um lançamento de débito e um de crédito de "150.00"

  @RN010
  Cenário: Reenvio da mesma requisição devolve o resultado original
    Dado uma transferência de "150.00" já confirmada para a conta de destino
    Quando reenvio a mesma requisição
    Então o resultado original é devolvido sem nova movimentação

  @RN010
  Cenário: Mesmo identificador de requisição com outros dados é recusado
    Dado uma transferência de "150.00" já confirmada para a conta de destino
    Quando reenvio a requisição com o valor "200.00"
    Então a requisição é recusada com "RequisicaoDuplicada"

  @RN011
  Cenário: Identificador de ponta a ponta segue o Anexo A.4 e não se repete
    Dado que o primeiro identificador gerado já existe
    Quando confirmo a transferência de "150.00" para a conta de destino às "14:00"
    Então o identificador da transferência tem 32 caracteres no formato do Anexo A.4
    E o identificador é diferente do já existente

  @RN012
  Cenário: Situação evolui apenas nas transições previstas
    Quando confirmo a transferência de "150.00" para a conta de destino às "14:00"
    Então o histórico registra "EM_PROCESSAMENTO" e "EFETIVADA"
    E a transferência não pode ser rejeitada depois de efetivada
    E a transferência pode ser devolvida com o motivo "MD06"

  @RN013
  Cenário: Valor com mais de duas casas decimais é recusado
    Quando confirmo a transferência de "10.001" para a conta de destino às "14:00"
    Então a requisição é recusada com "duas casas"
    E nenhuma transferência é registrada

  @RN015
  Cenário: Titular configura limites até os tetos do sistema
    Quando configuro os limites diário "5000.00", por transação "2000.00" e noturno "500.00"
    Então a conta passa a ter esses limites

  @RN016
  Cenário: Abertura pelo cadastro cria conta ativa com limites limitados aos tetos
    Quando o cadastro pede a abertura "a1" para o cliente "cliente9" com limites diário "50000.00", por transação "15000.00" e noturno "3000.00"
    Então é criada uma conta ativa na agência "0001" com saldo "0.00"
    E a conta tem limites diário "20000.00", por transação "10000.00" e noturno "1000.00"

  @RN016
  Cenário: Abertura repetida devolve a mesma conta
    Dado que a abertura "a1" já criou a conta "1" do cliente "cliente1"
    Quando o cadastro pede a abertura "a1" para o cliente "cliente1" com limites diário "500.00", por transação "500.00" e noturno "100.00"
    Então a conta devolvida é "1" e nenhuma conta é incluída

  @RN017
  Cenário: Débito por integração sem saldo não altera a conta
    Quando outro contexto debita "5000.01" da conta de origem com a referência "parcela:1"
    Então a movimentação responde "SALDO_INSUFICIENTE"
    E nenhuma conta é alterada

  @RN017
  Cenário: Mesma referência não duplica a movimentação
    Dado que outro contexto já creditou a conta de origem com a referência "emprestimo:7" no lançamento "L1"
    Quando outro contexto credita "1000.00" na conta de origem com a referência "emprestimo:7"
    Então a movimentação responde "EFETIVADO" com o lançamento "L1"
    E nenhuma conta é alterada

  @RN017
  Cenário: Crédito por integração gera lançamento de empréstimo
    Quando outro contexto credita "1000.00" na conta de origem com a referência "emprestimo:8"
    Então a movimentação responde "EFETIVADO"
    E a conta de origem fica com saldo "6000.00" e um lançamento de crédito do tipo "EMPRESTIMO"

  @RN015
  Cenário: Limite acima do teto do sistema é recusado
    Quando configuro os limites diário "20000.01", por transação "2000.00" e noturno "500.00"
    Então a configuração é recusada

  @RN020
  Cenário: Execução agendada transfere sem sessão para o cliente informado
    Quando a execução agendada do cliente "cliente1" transfere "150.00" para a conta de destino às "14:00"
    Então a transferência fica "EFETIVADA"
    E a conta de origem fica com saldo "4850.00" e a de destino com "150.00"

  @RN020 @RN010
  Cenário: Repetir a mesma ocorrência agendada não gera segundo débito
    Dado que a execução agendada do cliente "cliente1" já transferiu "150.00" para a conta de destino
    Quando a execução agendada tenta novamente a mesma ocorrência às "14:05"
    Então o resultado original é devolvido sem nova movimentação

  @RN020
  Cenário: Recusa da execução agendada não é registrada e a nova tentativa pode efetivar
    Dado que a conta de origem tem "4900.00" bloqueados
    Quando a execução agendada do cliente "cliente1" transfere "150.00" para a conta de destino às "14:00"
    Então a execução agendada é recusada com o código "SaldoInsuficiente" sem registro nem movimentação
    Quando os valores bloqueados são liberados e a execução agendada tenta novamente às "15:00"
    Então a transferência fica "EFETIVADA"

  @RN020
  Cenário: Execução agendada de outro cliente não usa a conta de origem
    Quando a execução agendada do cliente "cliente2" transfere "150.00" para a conta de destino às "14:00"
    Então a requisição é recusada com "Conta de origem inexistente"
    E nenhuma transferência é registrada
