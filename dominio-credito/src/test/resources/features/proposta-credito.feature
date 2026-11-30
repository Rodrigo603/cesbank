# language: pt
Funcionalidade: F9 — Proposta de crédito

  @F9 @RN001
  Cenário: Impedir contratação de simulação expirada
    Dado a simulação de "1000.00" em 12 meses expirou
    Quando o cliente solicita contratação
    Então a contratação é rejeitada por "PropostaExpirada"

  @F9 @RN002
  Cenário: Calcular Price sem perder principal
    Dado a proposta é de "1000.00" em 3 meses com juros de "0.01"
    Quando o cronograma é calculado
    Então a soma das amortizações é "1000.00" e o saldo final é zero

  @F9 @RN003
  Cenário: Incorporar custos no CET
    Dado a proposta tem tarifa de "20.00" e tributo positivo
    Quando o CET é calculado
    Então o CET supera a taxa nominal mensal

  @F9 @RN004
  Cenário: Limitar dias do tributo
    Dado a política limita tributo diário a 365 dias
    Quando o tributo de uma proposta de 24 meses é calculado
    Então nenhuma amortização é tributada por mais de 365 dias

  @F9 @RN005
  Cenário: Reduzir oferta respeitando renda
    Dado a parcela solicitada supera a margem e há valor menor elegível
    Quando a análise automática é executada
    Então a proposta oferece valor reduzido com motivo e exige novo aceite

  @F9 @RN006
  Cenário: Recusar sem margem de renda
    Dado a renda mensal é "1000.00" e parcelas ativas somam "300.00" com limite de "0.30"
    Quando a análise automática é executada
    Então a proposta é recusada por comprometimento de renda

  @F9 @RN007
  Cenário: Recusar prazo fora da faixa
    Dado a faixa permite de 3 a 48 meses
    Quando o cliente simula 2 meses
    Então o prazo é rejeitado

  @F9 @RN008
  Cenário: Impedir crédito em conta de terceiro
    Dado a conta escolhida pertence a outro cliente
    Quando o cliente solicita contratação
    Então nenhuma liberação é solicitada

  @F9 @RN009
  Cenário: Respeitar carência e calendário
    Dado a contratação ocorre em "2026-01-31" com carência de 30 dias
    Quando o cronograma é calculado
    Então o primeiro vencimento respeita a carência e as datas são crescentes
