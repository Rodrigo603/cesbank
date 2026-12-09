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

### Template Method — débito de empréstimo em F9

A classe de aplicação `DebitoEmprestimoAbstrato` define o método template `executar(ContratoEmprestimo, Instant)`, marcado como `final`. A ordem é fixa: validar argumentos, preparar valor/referência, solicitar débito à SPI existente, registrar o resultado por meio da especialização e persistir o contrato. Se uma etapa lança exceção, a exceção original é propagada e as próximas etapas não são executadas.

| Participante | Responsabilidade |
|---|---|
| `DebitoEmprestimoAbstrato` | Define a sequência; não implementa conta, saldo, lançamento ou regras financeiras do domínio. `PedidoDebito` é um record técnico interno da aplicação. |
| `CobrancaParcelaEmprestimo` | Especializa `preparar` com valor de cobrança calculado pelo contrato e referência da parcela; `registrarResultado` delega ao domínio para pagamento, atraso ou pendência. |
| `QuitacaoContratoEmprestimo` | Prepara valor da cotação e referência do comando; exige débito efetivado antes de chamar `ContratoEmprestimo.quitar`. |
| `CobrancaParcelasServico` | Mantém a busca dos vencimentos, bloqueio, contagem e interrupção das parcelas do contrato após resultado não efetivado; delega o débito ao template. |
| `ContratoEmprestimoAplicacaoServico` | Mantém titularidade, bloqueios, idempotência e comparação da cotação aceita; delega somente a execução do débito de quitação. A contratação e o crédito não foram refatorados. |

As classes novas são internas ao pacote de F9 e não são beans Spring. Os construtores e métodos públicos dos serviços, a SPI financeira, valores, referências, mensagens e transações POST permanecem iguais. Não há opção de ligar/desligar o padrão: é uma reorganização interna do mesmo comportamento. O modelo CML de domínio e o DBML não precisam de alterações, pois não houve mudança em entidades, valores do domínio ou persistência.

Antes da refatoração, 25 casos de caracterização passaram sobre a implementação anterior: 11 em `SolicitacaoAberturaContaTest` de F5 e 14 nos dois testes dos serviços de F9. Os 8 casos de `DebitoEmprestimoAbstratoTest` foram executados com uma estrutura compilável sem a sequência implementada: houve 5 falhas e 1 erro por `UnsupportedOperationException`, sem contar falhas de compilação como evidência. Após implementar o template e conectar as duas subclasses, os mesmos 25 casos de caracterização e os 8 do template passaram.

As regressões verificam as três modalidades de quitação, referência idempotente, repetição do UUID em maiúsculas, débito anterior à alteração e persistência, mensagens originais para insuficiência/indisponibilidade e interrupção de cobranças após falha. Os testes do template verificam a ordem, propagação de exceções de cada etapa, argumentos nulos, dependências obrigatórias e impossibilidade de sobrescrever `executar`.

Verificação final da refatoração: compilação Java e 519 testes Java passaram sem falhas, erros ou testes ignorados; desse total, 36 são de F5 e 70 de F9. Os 70 testes frontend, a checagem TypeScript e o build Vite também passaram. A primeira tentativa offline parou porque `pdfbox:3.0.8`, já declarado na infraestrutura dos colegas, não estava no cache de apoio. A dependência foi baixada, sem atualizar snapshots nem alterar POMs/configurações, e a execução completa passou. Nenhuma correção em arquivos dos colegas foi necessária.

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

## Integrações: estado atual e contrato exigido dos provedores

| Interface | Responsabilidade de integração |
|---|---|
| `IOperacoesContaIntegracao` | Provedor `OperacoesContaAdaptador` já entregue por F2 e reutilizado. Deve participar da transação do chamador, verificar saldo atomicamente e deduplicar o efeito confirmado pela referência. Insuficiência não reserva permanentemente a referência; nova tentativa admite encargos atualizados. |
| `IClienteCreditoConsulta` | Ligada por `ClienteCreditoSessaoConsulta` ao contrato operacional existente `IClienteOperacoesConsulta`. O ID do cliente não é aceito como fonte de identidade no corpo HTTP. A identidade canônica entre login e cadastro continua pendente para contas abertas por F5. |
| `IDadosAnaliseCredito` | DadosAnaliseCreditoAdaptador liga F6 login→CPF→Cliente F5 e consulta lançamentos por interface JPA própria somente leitura. Renda e janela histórica seguem a política aprovada. A fonte de restrições continua ausente e bloqueia análise/liberação, sem retorno fictício. |
| `IParametrosCredito` | ParametrosCreditoAdaptador publica a política acadêmica aprovada explicitamente em 08/12/2026, versionada em recurso próprio. Os parâmetros tributários têm fonte indicada; não foram usados defaults fictícios para substituir integrações. |

Conta/saldo/lançamentos são entregas de operações bancárias; identidade é entrega do integrante 6. F9 acrescenta somente a ponte para o contrato de identidade existente, sem implementar autenticação. Fontes externas de restrições e parâmetros precisam ser definidas pelo grupo; não foram indevidamente atribuídas a outro integrante. Nenhum mecanismo bancário dessas dependências foi acrescentado a F9.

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

Resultado da entrega inicial: 55 testes Java de F9 aprovados (41 de domínio, incluindo 15 cenários BDD; 8 de aplicação; 3 de persistência; 3 HTTP). O teste HTTP de simulação confere dinheiro textual, datas e parcelas. Os 4 testes próprios de frontend de F9 passaram; a suíte conjunta inicial teve 17 testes aprovados, incluindo os preexistentes. TypeScript e build de produção passaram. Naquela execução, F5 e F9 somavam 88 testes Java, sem falhas ou erros.

Com JDK 25: `mvn -pl ui-backend -am test`. No ambiente desta entrega foram usados Maven e repositório de apoio, em modo offline, com agente Mockito 5.23.0 por argumento de execução. Não houve alteração de POM ou configuração para isso.

No diretório React: `node node_modules/vitest/vitest.mjs run`, `node node_modules/typescript/bin/tsc -b` e `node node_modules/vite/bin/vite.js build`.

O CML de cadastro, crédito e o arquivo raiz foram validados pela skill local, verificando a mensagem de validação. A revisão semântica conferiu tipos, propriedade das regras, referências e correspondência com os construtores/operações. A referência sintática adicional foi a [documentação oficial do Context Mapper](https://contextmapper.org/docs/tactic-ddd/).

O roteiro de navegador, mantido na pasta de apoio, intercepta as APIs apenas no teste e exercita simulação, oferta reduzida, novo aceite, contratação, contrato, quitação e situação liquidada. As capturas desktop/mobile foram inspecionadas; não houve erro de página nem overflow horizontal no celular. Esses testes de UI não comprovam os adaptadores financeiros reais.

Artefatos antigos de compilação foram removidos de diretórios `target` previamente conferidos dentro do repositório, para impedir que relatórios/classes de implementações anteriores fossem contabilizados como evidência desta entrega.

## Auditoria de escopo e histórico

Base da entrega inicial preservada: `042fd37`, checkout inicialmente limpo. A auditoria daquela entrega confrontou os caminhos novos/modificados/commitados com a lista aprovada: 144 arquivos na entrega conjunta, nenhum fora dela. Somente `rotas.tsx` era compartilhado. POMs, segurança, credenciais, App, estilos globais, modelos compartilhados e arquivos dos outros integrantes não foram alterados por aquela entrega.

Para Template Method, a base é `fb49e46d4464d442b09103ab83c6732ad49f0f0b`, com checkout inicialmente limpo. A autorização abrange exatamente 11 arquivos: sete existentes e quatro novos. Somente os nove Java aprovados foram passados ao formatador; não houve formatação do projeto inteiro. O diff inclui a lista de arquivos novos e é confrontado com esse manifesto, preservando todas as entregas dos colegas presentes na base.

Commits separados por F5/F9 e por artefato; roteamento compartilhado da entrega inicial em commit próprio. Os pushes anteriores foram solicitados pelo usuário. A refatoração Template Method não faz push nem reescreve o histórico existente. Implementação assistida por IA nesta conversa, com o desvio de método original declarado acima.

## Integração de 06/12/2026

F9: adaptador de identidade operacional e seleção paginada de conta pelo número, enviando ID de F2. Quatro testes unitários de identidade, um de composição, quatro cenários HTTP adicionais de conta inválida e sete cenários React. Preservados domínio, regras de contratação e Template Method. Política e dados completos da análise continuam sem provedor de produção.

Validação desta entrega: 574 testes Java em 84 suítes; 86 testes React em 21 arquivos; TypeScript e build aprovados. Testes não comprovam operação ponta a ponta com fontes reais ausentes. Relatório próprio: `../cadastro/integracao-integrante2.md`. Registro/PDF discriminam as pendências e paliativos não implementados. A declaração histórica de TDD parcial acima permanece válida.

## Entrega aprovada de 08/12/2026 — base b673423

Política e critérios reais do exercício foram publicados. A simulação e a leitura de proposta não exigem o verificador documental; a análise/liberação continuam dependendo da fonte real de restrições. Histórico usa três meses civis completos e créditos BRL do titular, excluindo empréstimos e transferências entre contas próprias. Consulta é somente leitura sobre entidades existentes de F2.

Contrato passa a registrar análise e decisão antes da liberação, incluindo recusa. Conta é Optional antes da ativação e obrigatória nos estados financeiros; o construtor anterior e getConta permanecem para os contratos existentes. Persistência, projeção e JSON foram adaptados, sem criar ID fictício. Proposta responde contratoAssociado/situacaoContrato; a tela permite acessar o cancelamento antes da liberação, e o servidor impede crédito de contrato cancelado/recusado. O crédito permanece atômico e idempotente. Template Method de débito não foi alterado.

Executor exclusivo F9 autorizado e implementado com SmartLifecycle/TaskScheduler privado e TransactionTemplate; não habilita scheduling global e não implementa F4. O teste usa relógio/scheduler controlados, verifica recuperação após falha, commit/rollback, fonte ausente e encerramento. As regras financeiras continuam no domínio/serviços existentes.

Validação conjunta: 632 testes Java em 97 suítes, zero falhas/erros/ignorados; 93 testes React em 23 arquivos; TypeScript e build aprovados. Ambos os CML alterados têm mensagem has been validated without errors. Sem validação desta nova entrega em PostgreSQL ou navegador real. Dados documentais/restrições ausentes impedem afirmar fluxo ponta a ponta.

Método: houve falhas esperadas antes do código novo para domínio, adaptadores, executor, HTTP e interface, registradas nos logs externos descritos no relatório. A cobertura complementar dos ramos de reutilização/cancelamento no serviço de contratação foi ampliada depois dessa refatoração; não se declara TDD integral de cada linha nova. O desvio original de TDD parcial também não foi apagado. A separação de commits não será usada como evidência de TDD.

Verificação HTTP real complementar: consulta da política e simulação com sessão/CSRF responderam 200, com persistência no H2 isolado; análise sem fonte respondeu 503. Não houve liberação financeira ou navegador real. Compilação da versão formatada aprovada; detalhes/log no relatório próprio.


## Estado atual — execução de 08–09/12/2026

Identidade/cadastro/restrições/histórico/conta conectados. Análise, liberação, cobrança/atraso/recuperação e quitação com HTTP/H2, concorrência e idempotência; contratação e quitação total observadas no navegador. Executor com scheduler controlado. Sem homologação PostgreSQL.

Resultado final: 643 testes Java/101 suítes, 99 testes React/26 arquivos, package/TypeScript/Vite aprovados. Comandos, critérios de fechamento, inventário e limitações estão na seção base 5bac93e do [relatório de integração](../cadastro/integracao-integrante2.md). Afirmações anteriores incompatíveis são históricas. Mantido o registro de TDD parcial; nenhum teste de colega removido ou enfraquecido.
