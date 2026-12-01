# language: pt
Funcionalidade: F013 — Investimentos: aplicação e resgate em renda fixa e variável
  Contexto:
    Dado um cliente autenticado com conta ativa e saldo de "10000.00"
    E os indicadores CDI de "10.65" e IPCA de "4.50" ao ano
    E a ação "PETR4" cotada a "38.50" com corretagem de "4.90"

  @RN001
  Cenário: Aplicação em produto disponível debita a conta
    Dado um CDB prefixado de "12.00" ao ano com liquidez diária e mínimo de "100.00"
    Quando aplico "1000.00" no produto em "2026-01-05"
    Então a aplicação fica "ATIVA" com principal de "1000.00"
    E a conta fica com saldo de "9000.00" e um lançamento de débito de "1000.00"

  @RN001
  Cenário: Valor abaixo do mínimo é recusado
    Dado um CDB prefixado de "12.00" ao ano com liquidez diária e mínimo de "100.00"
    Quando aplico "99.99" no produto em "2026-01-05"
    Então a operação é recusada com "ValorAbaixoDoMinimo"
    E a conta não é alterada

  @RN001
  Cenário: Produto indisponível é recusado
    Dado um CDB prefixado de "12.00" ao ano com liquidez diária e mínimo de "100.00"
    E que o produto está indisponível
    Quando aplico "1000.00" no produto em "2026-01-05"
    Então a operação é recusada com "ProdutoIndisponivel"
    E a conta não é alterada

  @RN001
  Cenário: Saldo da conta insuficiente impede a aplicação
    Dado um CDB prefixado de "12.00" ao ano com liquidez diária e mínimo de "100.00"
    Quando aplico "10000.01" no produto em "2026-01-05"
    Então a operação é recusada com "SaldoInsuficiente"

  @RN002 @RN003
  Cenário: Rentabilidade contratada é mantida mesmo com alteração do produto
    Dado um CDB prefixado de "12.00" ao ano com liquidez diária e mínimo de "100.00"
    E uma aplicação de "1000.00" no produto em "2025-01-05"
    Quando o produto passa a render "5.00" ao ano
    E o rendimento é apurado até "2026-01-05"
    Então o saldo da aplicação é "1120.00"

  @RN003
  Cenário: Pós-fixado rende apenas em dias úteis
    Dado um CDB pós-fixado de "100.00" por cento do CDI com liquidez diária e mínimo de "100.00"
    E uma aplicação de "10000.00" no produto em "2026-01-09"
    Quando o rendimento é apurado até "2026-01-11"
    Então o saldo da aplicação é "10000.00"
    Quando o rendimento é apurado até "2026-01-12"
    Então o saldo da aplicação é "10004.02"

  @RN003
  Cenário: Híbrido combina IPCA e taxa fixa
    Dado um CDB híbrido de IPCA mais "6.00" ao ano com liquidez diária e mínimo de "100.00"
    E uma aplicação de "1000.00" no produto em "2025-01-05"
    Quando o rendimento é apurado até "2026-01-05"
    Então o saldo da aplicação é "1107.70"

  @RN004
  Cenário: Resgate antes da carência é recusado
    Dado um CDB prefixado de "12.00" ao ano com carência de 90 dias e mínimo de "100.00"
    E uma aplicação de "1000.00" no produto em "2026-01-05"
    Quando simulo o resgate total em "2026-04-04"
    Então a operação é recusada com "CarenciaNaoCumprida"

  @RN004
  Cenário: Resgate liberado ao fim da carência
    Dado um CDB prefixado de "12.00" ao ano com carência de 90 dias e mínimo de "100.00"
    E uma aplicação de "1000.00" no produto em "2026-01-05"
    Quando simulo o resgate total em "2026-04-05"
    Então a simulação não tem erro

  @RN005
  Cenário: Imposto de renda segue a tabela regressiva
    Então a alíquota de IR é "22.5" com 180 dias, "20.0" com 181, "20.0" com 360, "17.5" com 361, "17.5" com 720 e "15.0" com 721

  @RN005 @RN011
  Cenário: Simulação mostra bruto, IR e líquido acima de 720 dias
    Dado um CDB prefixado de "12.00" ao ano com liquidez diária e mínimo de "100.00"
    E uma aplicação de "1000.00" no produto em "2024-01-05"
    Quando simulo o resgate total em "2026-01-05"
    Então a simulação mostra bruto "1254.79", IR "38.22", IOF "0.00" e líquido "1216.57"

  @RN006
  Cenário: IOF regressivo nos primeiros 30 dias
    Então a alíquota de IOF é "96" com 1 dia, "93" com 2, "50" com 15, "3" com 29 e "0" com 30

  @RN006 @RN011
  Cenário: Resgate com IOF desconta IOF antes do IR
    Dado um CDB prefixado de "12.00" ao ano com liquidez diária e mínimo de "100.00"
    E uma aplicação de "10000.00" no produto em "2026-01-05"
    Quando simulo o resgate total em "2026-01-20"
    Então a simulação mostra bruto "10046.68", IR "5.25", IOF "23.34" e líquido "10018.09"

  @RN007
  Cenário: Resgate parcial preserva a data original e o restante aplicado
    Dado um CDB prefixado de "12.00" ao ano com liquidez diária e mínimo de "100.00"
    E uma aplicação de "1000.00" no produto em "2025-01-05"
    Quando resgato "560.00" em "2026-01-05"
    Então a aplicação fica "RESGATADA_PARCIALMENTE" com saldo de "560.00"
    E a data da aplicação continua "2025-01-05"
    E a conta recebe o valor líquido do resgate

  @RN007
  Cenário: Resgate maior que o saldo é recusado
    Dado um CDB prefixado de "12.00" ao ano com liquidez diária e mínimo de "100.00"
    E uma aplicação de "1000.00" no produto em "2026-01-05"
    Quando resgato "1000.01" em "2026-01-05"
    Então a operação é recusada com "SaldoInsuficienteParaResgate"

  @RN007
  Cenário: Resgate total encerra a aplicação
    Dado um CDB prefixado de "12.00" ao ano com liquidez diária e mínimo de "100.00"
    E uma aplicação de "1000.00" no produto em "2025-01-05"
    Quando resgato o total em "2026-01-05"
    Então a aplicação fica "RESGATADA" com saldo de "0.00"

  @RN008
  Cenário: Compra de ações debita cotação, quantidade e corretagem
    Dado uma ação "PETR4" com mínimo de "10.00"
    Quando compro 10 ações em "2026-01-05"
    Então a posição tem 10 ações com preço médio de "38.99"
    E a conta fica com saldo de "9610.10" e um lançamento de débito de "389.90"

  @RN008
  Cenário: Nova compra recalcula o preço médio
    Dado uma ação "PETR4" com mínimo de "10.00"
    E que comprei 10 ações em "2026-01-05"
    E que a ação "PETR4" passa a valer "42.00"
    Quando compro 10 ações em "2026-01-06"
    Então a posição tem 20 ações com preço médio de "40.74"

  @RN008 @RN009
  Cenário: Venda credita o valor descontada a corretagem e mostra o resultado
    Dado uma ação "PETR4" com mínimo de "10.00"
    E que comprei 10 ações em "2026-01-05"
    E que a ação "PETR4" passa a valer "35.00"
    Quando vendo 4 ações em "2026-01-06"
    Então a venda credita "135.10" com resultado de "-20.86"
    E a posição fica "RESGATADA_PARCIALMENTE" com 6 ações

  @RN008
  Cenário: Venda acima da quantidade é recusada
    Dado uma ação "PETR4" com mínimo de "10.00"
    E que comprei 10 ações em "2026-01-05"
    Quando vendo 11 ações em "2026-01-06"
    Então a operação é recusada com "SaldoInsuficienteParaResgate"

  @RN012
  Cenário: Ação exige código de negociação e liquidez diária
    Quando cadastro uma ação sem código de negociação
    Então o cadastro do produto é recusado

  @RN012
  Cenário: Produto com aplicações não pode ser excluído
    Dado um CDB prefixado de "12.00" ao ano com liquidez diária e mínimo de "100.00"
    E uma aplicação de "1000.00" no produto em "2026-01-05"
    Quando o administrador exclui o produto
    Então a exclusão é recusada
