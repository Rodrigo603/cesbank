# F009 — Implementação, validação e limites

## Escopo entregue

Simulação e análise de empréstimo, oferta reduzida com novo aceite, contratação, cronograma Price, tributação parametrizada, CET, cobrança das parcelas, atraso, quitação total/parcial e histórico de situação. Não há implementação de conta, saldo, lançamento, autenticação, investimentos, cartão ou agendamento genérico F4.

## Requisitos e testes

| Regra | Implementação | Evidência automatizada |
|---|---|---|
| RN001 — Simulação prévia e validade | `PropostaCredito.validarContratacao` e expiração | `PropostaCreditoTest.exigeAprovacaoEValidade`; BDD de expiração; UI desabilita contratação expirada |
| RN002 — Price | `CalculoPrice`, `ParcelaEmprestimo` | `CalculoPriceTest`, `cronogramaConservaPrincipalECarencia`, `usaUltimoDiaDoMes`; BDD com 1000,00, três meses e taxa de 0,01 |
| RN003 — CET mensal/anual | `CustoEfetivoTotal` sobre fluxos datados | `CustoEfetivoTotalTest`: custos elevam CET e custo/taxa zero produz CET zero; BDD; UI mostra custos antes do aceite |
| RN004 — Tributo fixo/diário | `TributoCredito` e parâmetros da política | Teste e BDD de teto por amortização; valores de política são fictícios nos testes, não taxas de produção |
| RN005 — Análise | `PropostaCredito.analisar` registra decisão e motivo | Testes/BDD de restrição, recusa e redução; teste de redução recalcula os tributos do valor ofertado |
| RN006 — Comprometimento de renda | `ContratoEmprestimo.comprometimentoMensal` e validação da proposta | `consideraContratosAtivos`, `contrataçãoRevalidaMargemAposOutroContrato`, BDD e `PropostaCreditoAplicacaoServicoTest` verificam dados consultados e contratos persistidos |
| RN007 — Faixas de valor/prazo | `PoliticaCredito.validar` | Testes/BDD de valor e prazo fora da faixa; React exige prazo inteiro |
| RN008 — Conta própria | Validação de titularidade, instituição e atividade antes do crédito | BDD e `ContratoEmprestimoAplicacaoServicoTest.contaDeTerceiroNaoRecebeCredito`; proposta de outro cliente é recusada antes de acessar operações financeiras |
| RN009 — Cronograma e carência | `CalculoPrice.cronograma` e política | Testes de composição, principal, carência e fim do mês; BDD de 31/01/2026 com carência de 30 dias |
| RN010 — Débito e atraso | `CobrancaParcelasServico` coordena; `ContratoEmprestimo` decide situação e encargos | BDD e testes de débito confirmado, insuficiência, indisponibilidade técnica, não duplicação e multa única. **Disparo automático pendente por decisão do usuário.** |
| RN011 — Quitação | `simularQuitacao`, `quitar`, recálculo das parcelas e novo saldo | BDD total/parcial nas duas modalidades; testes de juros futuros, desconto efetivo, novo principal/data e comando repetido; aplicação impede débito quando o valor aceito ficou desatualizado |
| RN012 — Situação e auditoria | `SituacaoContrato`, `HistoricoContrato`, operações da raiz | BDD de contrato liquidado; testes impedem reativação e cancelamento de ativo; persistência conserva histórico, comandos e cronograma |

Testes estão nos pacotes correspondentes de `dominio-credito`, `aplicacao`, `infraestrutura` e `ui-backend`. O domínio possui 15 cenários Gherkin e os testes `CalculoPriceTest`, `CustoEfetivoTotalTest`, `PropostaCreditoTest` e `ContratoEmprestimoTest`. No frontend: `SimulacaoEmprestimo.test.tsx`, `DetalheContratoEmprestimo.test.tsx` e `QuitacaoEmprestimo.test.tsx`.

## Decisões de domínio e correspondência com as aulas

| Referência | Modelo e código |
|---|---|
| 03 — DDD tático, pp. 13–14 e 39–40 | `projeto.cml` distingue proposta e contrato. Parcela e histórico são valores controlados pela raiz do contrato, respeitando a convenção local de uma entidade por agregado. |
| 05 — Domínio, pp. 5, 8, 12 e 15 | Valores e entidades validam construção; operações validam parâmetros e estado. O domínio calcula parcelas, tributo, CET, líquido, comprometimento e quitação. A aplicação coordena as chamadas. |
| 10 — Infraestrutura, pp. 11–13 | Classes JPA separadas, objetos embutidos, coleções ordenadas, referências internas por associação JPA e conversões explícitas. A conta externa é somente uma referência; não existe `ContaJpa` de F9. |
| 11 — Aplicação, p. 3 | A pesquisa usa projeções e JPQL `select new`. O teste de repositório confere saldo projetado e isolamento por cliente. Comandos usam o domínio e SPIs, sem regras financeiras no REST/React. |
| 12 — Apresentação | REST adapta DTOs e formata dinheiro como texto; React usa loaders, TanStack Query, React Hook Form, `chamarApi` e CSS restrito às telas. |
| 04 — TDD/BDD, p. 2; 14, pp. 40–50 | Requisitos, Gherkin, CML e testes têm rastreabilidade. O desenvolvimento teve TDD parcial, conforme a seção de desvios; compilação, sintaxe e commits não substituem essa evidência. |

- Dinheiro é `BigDecimal`, com arredondamento `HALF_EVEN` e duas casas. Taxas são normalizadas para manter igualdade após recuperar do banco. Price ajusta centavos na última parcela para zerar o principal.
- A política é recebida por interface e preservada na proposta. Não há taxa, percentual, faixa, multa ou carência fictícia como configuração de produção.
- O tributo é parcela fixa mais componente diário sobre amortizações, limitado pelos dias da política. Tarifa e tributo são descontados do bruto para obter o líquido liberado; essa escolha é explícita na simulação e no CET.
- CET é a taxa interna dos fluxos datados: líquido inicial e pagamentos futuros. A equivalência mensal usa 30 dias; a anual, 365. Instantes são UTC e datas de negócio usam `America/Sao_Paulo`.
- A análise/recusa anterior à contratação pertence à proposta. O contrato nasce aprovado, é ativado somente com crédito confirmado e registra suas transições. Aprovação não significa liberação financeira.
- O comprometimento é reconsultado sob bloqueio do cliente no contexto de crédito antes da contratação. Há unicidade de contrato por proposta e bloqueio do contrato para alterações financeiras concorrentes.
- Quitação parcial considera juros já incorridos, registra principal antecipado e data da amortização e recalcula os valores pendentes. O desconto informado corresponde aos juros efetivamente eliminados.
- O servidor compara o valor de quitação aceito com a simulação atual antes de solicitar o débito. O comando UUID impede repetir a alteração do contrato.
- UUIDs são normalizados para impedir que a mesma chave em maiúsculas repita efeitos. O teste de regressão reproduziu a rejeição indevida antes da correção. A titularidade admite contas conjuntas quando o cliente está entre os titulares, com teste de contratação correspondente.
- O frontend preserva centavos na exibição de valores grandes usando `BigInt` e texto, sem converter dinheiro para ponto flutuante.

## Integrações pendentes e contrato exigido dos provedores

| Interface | Responsabilidade de integração |
|---|---|
| `IOperacoesContaIntegracao` | Operações bancárias consulta conta/titularidade e efetiva crédito/débito. Deve participar da transação do chamador, verificar saldo atomicamente e deduplicar o efeito confirmado pela referência. Insuficiência não reserva permanentemente a referência; nova tentativa admite encargos atualizados. |
| `IClienteCreditoConsulta` | Identidade/acesso associa usuário autenticado ao cliente. O ID do cliente não é aceito como fonte de identidade no corpo HTTP. |
| `IDadosAnaliseCredito` | Consultar qualificação/renda mensal normalizada, histórico de movimentação e restrições, usando as fontes responsáveis. Crédito consulta seus próprios contratos ativos. |
| `IParametrosCredito` | Conectar a política vigente adotada: faixas, taxa, validade, carência, encargos, alíquotas e teto. Os valores não foram definidos no PDF e não foram presumidos. |

Conta/saldo/lançamentos são entregas de operações bancárias; identidade é entrega do integrante 6. Fontes externas de restrições e parâmetros precisam ser definidas pelo grupo; não foram indevidamente atribuídas a outro integrante. Nenhuma implementação real dessas dependências foi acrescentada a F9.

O contrato de integração exige participação na mesma transação da aplicação. Um adaptador remoto que confirme dinheiro independentemente dela precisa de outra solução de consistência e não atende automaticamente a esta SPI. Não foi implementada infraestrutura financeira distribuída.

Ausência de adaptador retorna 503 `IntegracaoPendente`. Testes usam mocks; não há aprovação, saldo ou crédito fictício em produção. A integração bancária real permanece não validada.

## Disparo de cobrança: decisão explícita

O usuário escolheu **“Manter apenas o serviço, com disparo pendente”**. Foi entregue o caso de uso `CobrancaParcelasServico.processar(Instant)` e o acionamento POST restrito ao papel já existente `ADMINISTRADOR` em `/backend/credito/contrato-emprestimo/processar-vencimentos`.

Não há thread, agendador, configuração global ou implementação de F4. Portanto, **RN010 não está completa quanto ao disparo automático em produção**. O futuro executor deve fornecer uma transação, como já ocorre no POST pelo D5.

## Evidências e desvios de método

O desenvolvimento teve **TDD parcial**. CPF/Price tiveram testes executados contra comportamento ausente/incorreto antes das correções; a suíte completa do domínio foi ampliada após parte da implementação. Testes de algumas camadas foram escritos antes dos arquivos novos, mas a primeira falha foi de compilação/importação, insuficiente para provar TDD comportamental. A organização posterior dos commits não altera essa constatação.

Falhas comportamentais registradas antes de correções posteriores:

- Price: métodos ainda não implementados lançavam `UnsupportedOperationException` onde os testes esperavam parcelas concretas e validação do prazo.
- Quitação parcial: o desconto esperado era `13.25`, mas saía `66.19`; juros após nova amortização eram esperados em `4.00`, mas saíam `8.00`.
- Oferta reduzida: uma proposta elegível a redução era indevidamente recusada por usar o tributo do valor anterior.
- Persistência: atualização após inclusão produzia `UnsupportedOperationException` nas coleções JPA. Coleções do domínio continuaram imutáveis.
- Exibição monetária: `999999999999999.99` era exibido como `1.000.000.000.000.000,00`; o teste passou após retirar a conversão para `Number`.

Os controladores são específicos de comandos, para não expor CRUDs sem requisito. Serviços de comando da aplicação são classes Java puras compostas na apresentação; os repositórios/projeções e serviços de agregado reutilizam o D5. O tratamento de erro foi limitado a F9, preservando `mensagem` para o cliente existente. Essas adaptações não alteram autenticação, menu ou framework compartilhado.

## Verificação e reprodução

Resultado final: 55 testes Java de F9 aprovados (41 de domínio, incluindo 15 cenários BDD; 8 de aplicação; 3 de persistência; 3 HTTP). O teste HTTP de simulação confere dinheiro textual, datas e parcelas. Os 4 testes próprios de frontend de F9 passaram; a suíte conjunta teve 17 testes aprovados, incluindo os preexistentes. TypeScript e build de produção passaram. Somando F5 e F9, são 88 testes Java, sem falhas ou erros.

Com JDK 25: `mvn -pl ui-backend -am test`. No ambiente desta entrega foram usados Maven e repositório de apoio, em modo offline, com agente Mockito 5.23.0 por argumento de execução. Não houve alteração de POM ou configuração para isso.

No diretório React: `node node_modules/vitest/vitest.mjs run`, `node node_modules/typescript/bin/tsc -b` e `node node_modules/vite/bin/vite.js build`.

O CML de cadastro, crédito e o arquivo raiz foram validados pela skill local, verificando a mensagem de validação. A revisão semântica conferiu tipos, propriedade das regras, referências e correspondência com os construtores/operações. A referência sintática adicional foi a [documentação oficial do Context Mapper](https://contextmapper.org/docs/tactic-ddd/).

O roteiro de navegador, mantido na pasta de apoio, intercepta as APIs apenas no teste e exercita simulação, oferta reduzida, novo aceite, contratação, contrato, quitação e situação liquidada. As capturas desktop/mobile foram inspecionadas; não houve erro de página nem overflow horizontal no celular. Esses testes de UI não comprovam os adaptadores financeiros reais.

Artefatos antigos de compilação foram removidos de diretórios `target` previamente conferidos dentro do repositório, para impedir que relatórios/classes de implementações anteriores fossem contabilizados como evidência desta entrega.

## Auditoria de escopo e histórico

Base preservada: `042fd37`, checkout inicialmente limpo. A auditoria confronta todos os caminhos novos/modificados/commitados com a lista aprovada: 144 arquivos na entrega conjunta, nenhum fora dela. Somente `rotas.tsx` é compartilhado. POMs, segurança, credenciais, App, estilos globais, modelos compartilhados e arquivos dos outros integrantes não foram alterados.

Commits separados por F5/F9 e por requisitos, BDD, modelagem, testes, domínio, persistência, backend e frontend; roteamento compartilhado em commit próprio. Sem commits vazios, push ou reescrita do histórico existente. Implementação assistida por IA nesta conversa, com o desvio de método declarado acima.
