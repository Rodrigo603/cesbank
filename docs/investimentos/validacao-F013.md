# Validação — F013 Investimentos

Requisitos da disciplina, mapa de histórias, padrão de projeto e roteiro de demonstração do Integrante 1 estão em [../operacoesbancarias/validacao-F002.md](../operacoesbancarias/validacao-F002.md).

## Rastreabilidade

| Regra | Implementação | Cenário |
|---|---|---|
| RN001 Aplicação mínima e produto disponível | `ProdutoInvestimento.validarAplicacao`, débito por `ContaBancaria.debitar` | aplicação, abaixo do mínimo, indisponível, saldo insuficiente |
| RN002 Tipos de rentabilidade | `Rentabilidade`, `TipoRentabilidade` e as estratégias `RentabilidadePrefixada`, `RentabilidadePosFixadaCdi`, `RentabilidadeHibridaIpca` (Strategy) | taxa mantida após alteração do produto |
| RN003 Apuração diária | `Aplicacao.apurar`, `AplicacaoServico.apurarRendimentos`, `InvestimentoConfiguracao` | pós-fixado só em dia útil, híbrido |
| RN004 Liquidez e carência | `ProdutoInvestimento.carenciaAte`, `Aplicacao.simularResgate` | antes e no fim da carência |
| RN005 IR regressivo | `TabelaRegressiva.aliquotaIr` | tabela de IR, resgate acima de 720 dias |
| RN006 IOF regressivo | `TabelaRegressiva.aliquotaIof` | tabela de IOF, resgate com IOF |
| RN007 Resgate total ou parcial | `Aplicacao.resgatar`, `RegistroResgate` | parcial, maior que o saldo, total |
| RN008 Negociação de ações | `Aplicacao.acao/comprar`, `ICotacaoConsulta`, `CotacoesBrapiConsulta` | compra, nova compra, venda, venda acima da quantidade; `CotacoesBrapiConsultaTest` |
| RN009 Sem rentabilidade garantida | `SimulacaoResgate.resultado` (pode ser negativo) | venda com resultado negativo |
| RN010 Posição consolidada | `AplicacaoAplicacaoServico.posicao`, `LinhaPosicao`, `PosicaoInvestimento` | tela Investimentos |
| RN011 Simulação prévia | `AplicacaoServico.simularResgate`, `SimulacaoResgate` | simulações com bruto, IR, IOF e líquido |
| RN012 Cadastro de produtos | `ProdutoInvestimento`, `ProdutoInvestimentoServico` | ação sem código, exclusão com aplicações |

## Fontes de mercado

- CDI e IPCA: `IndicadoresBancoCentralConsulta` (API SGS do Banco Central, séries 4389 e 13522); testado em `IndicadoresBancoCentralConsultaTest`.
- Cotações: `CotacoesBrapiConsulta` (brapi.dev, token em `BRAPI_TOKEN`).
- Painel ao vivo: `GET /aplicacao/mercado` (`AplicacaoAplicacaoServico.mercado`, projeção `PainelMercado`) alimenta o componente `PainelMercado.tsx`, que atualiza a cada 30 s, mostra a hora da última consulta, a contagem até a próxima, a origem de cada valor e pisca verde ou vermelho quando um preço muda.
- Reserva quando as APIs falham: `IndicadoresFixosConsulta` (CDI 13,65%, IPCA 4,63%) e `CotacoesFixasConsulta` (PETR4, VALE3, ITUB4, BBAS3, WEGE3).
- Feriados no pós-fixado: decisão do Integrante 1 em 01/12 de considerar dias úteis de segunda a sexta, sem feriados (`Rentabilidade.isDiaUtil`). Se o grupo adotar um calendário comum (G28 em [../pendencias-integracao-grupo.md](../pendencias-integracao-grupo.md)), a F013 passa a usá-lo.
- Pendente por decisão (I1-INT-011): com a brapi indisponível ou sem `BRAPI_TOKEN`, compra e venda de ações são executadas com a última cotação guardada, sem limite de idade, ou com o valor fixo de `CotacoesFixasConsulta`. A RN008 pede a cotação de mercado vigente no momento da ordem. Falta decidir se a ordem deve ser recusada nesses casos; o painel continua mostrando a origem de cada valor.
