# language: pt
Funcionalidade: F010 Emissão e gestão de cartão de crédito

  Cenário: RN001 Recusar cliente sem tempo de relacionamento
    Dado um perfil com 29 dias de relacionamento e movimentação elegível
    Quando a elegibilidade é analisada
    Então a análise é recusada

  Cenário: RN002 Aplicar o teto da faixa
    Dado um perfil com 30 dias de relacionamento e movimentação elegível
    Quando a elegibilidade é analisada
    Então o limite aprovado é "2000.00" e o critério é registrado

  Cenário: RN003 Recusar outra emissão para a mesma conta
    Dado um titular elegível com um cartão físico emitido
    Quando o titular solicita outro cartão para a mesma conta
    Então o segundo cartão é recusado

  Cenário: RN004 Ativar cartão emitido
    Dado um cartão físico recém-emitido
    Quando o titular ativa com uma senha válida
    Então o cartão fica ativo

  Cenário: RN005 Recusar senha inválida
    Dado um cartão físico recém-emitido
    Quando o titular tenta ativar com a senha "1234"
    Então a senha é recusada e o cartão continua inativo

  Cenário: RN006 Usar cartão virtual apenas sem presença
    Dado um cartão ativo e um cartão virtual
    Quando o titular tenta autorizar uma compra presencial com o virtual
    Então a compra é recusada

  Cenário: RN007 Impedir limite de canal superior ao total
    Dado um cartão ativo com limite de "500.00"
    Quando o titular configura um limite de canal de "501.00"
    Então o limite de canal é recusado

  Cenário: RN008 Exigir senha acima do teto de aproximação
    Dado um cartão ativo com limite de "500.00"
    Quando o titular tenta autorizar "201.00" por aproximação sem senha
    Então a compra é recusada

  Cenário: RN009 Liberar o valor de reserva vencida
    Dado um cartão ativo com limite de "500.00"
    Quando uma compra de "300.00" é reservada
    Então ficam disponíveis "200.00" durante a reserva e "500.00" após o vencimento

  Cenário: RN010 Manter a confirmação após cancelamento
    Dado um cartão ativo com limite de "500.00"
    Quando uma compra de "300.00" é reservada
    E o cartão é cancelado
    Então a compra existente ainda pode ser confirmada e novas compras são recusadas

  Cenário: RN011 Recusar redução abaixo do comprometimento
    Dado um cartão ativo com limite de "500.00"
    Quando uma compra de "300.00" é reservada
    Então uma redução para "299.00" é recusada

  Cenário: RN012 Impedir renovação com fatura em atraso
    Dado um cartão ativo perto do vencimento
    Quando há fatura em atraso
    Então a validade permanece igual

  Cenário: Preservar bloqueio registrado pela fatura
    Dado um cartão ativo com limite de "500.00"
    E a fatura bloqueou o cartão
    Quando o titular tenta desbloquear manualmente o cartão
    Então o cartão continua bloqueado pela fatura
