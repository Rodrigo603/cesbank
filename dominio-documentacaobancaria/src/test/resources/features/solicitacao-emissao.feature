# language: pt
Funcionalidade: F014 — Extratos e segunda via
  Contexto:
    Dado um cliente autenticado com conta própria e operações consultáveis

  @RN001
  Cenário: Exigir as duas datas
    Quando informo somente a data inicial
    Então o pedido é recusado antes de registrar solicitação

  @RN001
  Cenário: Rejeitar intervalo invertido
    Quando informo um período invertido
    Então o pedido é recusado antes de registrar solicitação

  @RN002
  Cenário: Não exportar transações além dos últimos doze meses
    Quando informo início anterior à janela permitida
    Então o pedido é recusado antes de registrar solicitação

  @RN002
  Cenário: Datas ausentes usam a janela completa permitida
    Quando visualizo o extrato sem datas
    Então os filtros efetivos abrangem os últimos doze meses

  @RN003
  Cenário: Visualização e exportação preservam os mesmos filtros
    Quando visualizo e exporto apenas débitos Pix do período
    Então os lançamentos e filtros enviados à geração são os mesmos da visualização

  @RN004 @RN005
  Cenário: Registrar emissão com protocolo e arquivo
    Quando exporto o extrato em CSV
    Então há solicitação com protocolo formato e arquivo disponível

  @RN006
  Cenário: Mascarar dados de terceiros
    Quando visualizo e exporto apenas débitos Pix do período
    Então documento e conta de terceiros não aparecem completos

  @RN007
  Cenário: Segunda via preserva a operação original
    Quando solicito a segunda via de uma operação
    Então a geração indica segunda via e preserva os dados originais

  @RN008
  Cenário: Arquivo expirado exige nova emissão
    Quando exporto o extrato em CSV
    E o prazo de disponibilidade termina
    Então o download é impedido e o descarte preserva o histórico
