# language: pt
Funcionalidade: F9 — Contrato de empréstimo

  @F9 @RN010
  Cenário: Marcar atraso após saldo insuficiente
    Dado há parcela de "100.00" vencida em "2026-11-28"
    Quando o débito retorna saldo insuficiente em "2026-11-29"
    Então a parcela fica em atraso com multa única e mora de um dia

  @F9 @RN010
  Cenário: Não confundir falha técnica com saldo insuficiente
    Dado há uma parcela vencida ainda pendente
    Quando o serviço financeiro está indisponível
    Então a parcela permanece pendente para nova tentativa

  @F9 @RN011
  Cenário: Quitar sem juros futuros
    Dado o contrato tem saldo principal de "1000.00"
    Quando o cliente simula quitação total antes do próximo vencimento
    Então o valor da quitação exclui juros futuros

  @F9 @RN011
  Cenário: Reduzir parcela na amortização parcial
    Dado há contrato com 12 parcelas restantes
    Quando o cliente antecipa "200.00" escolhendo reduzir parcela
    Então o principal diminui e a quantidade de parcelas é preservada

  @F9 @RN011
  Cenário: Reduzir prazo na amortização parcial
    Dado há contrato com 12 parcelas restantes
    Quando o cliente antecipa "200.00" escolhendo reduzir prazo
    Então o principal diminui e o prazo restante é menor

  @F9 @RN012
  Cenário: Impedir reativação após liquidação
    Dado o contrato está liquidado
    Quando uma ativação é solicitada
    Então a transição é rejeitada e o histórico permanece preservado

Cenário: Cancelar crédito aprovado antes da liberação
    Dado um contrato em análise sem conta vinculada
    Quando o crédito é aprovado e eu cancelo antes da liberação
    Então o contrato está cancelado sem conta e não pode ser ativado

  Cenário: Preservar a recusa no histórico do contrato
    Dado um contrato em análise sem conta vinculada
    Quando a análise recusa por restrição cadastral
    Então o histórico registra análise e recusa com motivo e sem liberação
