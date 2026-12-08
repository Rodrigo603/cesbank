# Integração do integrante 2 - F5/F9 (06/12/2026)

Base: `72c3b9e9e41ed7aa0866b31448fb511d84b60dc8`. Lista aprovada antes da implementação; única exceção para arquivo alheio: acrescentar uma seção ao relatório do integrante 5, preservando seus bytes anteriores. Este relatório descreve a parte executável do plano, não integração completa do banco.

## Conexões e contratos

| Fluxo | Contrato e cuidados |
|---|---|
| F5: referências e inclusão | GET `/backend/cadastro/solicitacao-abertura-conta/inclusao`; POST `/backend/cadastro/solicitacao-abertura-conta/incluir`. O frontend continua com Rua, sem pedir código IBGE e sem repetir o CPF. As fontes de referências e validação documental continuam pendentes. |
| F5: criação operacional | `IAberturaContaIntegracao.abrir(Pedido)` já é implementada pelo `AberturaContaAdaptador` de F2. Pedido leva UUID da solicitação, Cliente ID, tipo, subtipo, qualificação, quatro limites e saldo inicial zero. A referência deve deduplicar efeitos e participar da transação do chamador. Não criar conta/saldo/lançamentos em cadastro. |
| F9: identidade | Novo `ClienteCreditoSessaoConsulta` implementa `IClienteCreditoConsulta` e delega a `IClienteOperacoesConsulta.exigir`. Não guarda o usuário entre chamadas, não converte login em número e não cria credenciais. |
| F9: contas para liberação | GET `/backend/operacoesbancarias/conta-bancaria/pesquisa?indicePagina=0&tamanhoPagina=100`, continuando as páginas conforme `resultado.total`. Resposta: `resultado.projecoes`, com `identificador`, `instituicao`, `agencia`, `numero`, `ativa`. Código Cesbank `12345678`, conforme `DadosBancarios`. A UI mostra agência/número, envia ID e não substitui a verificação no servidor. |
| F9: simulação e análise | GET `/backend/credito/proposta-credito/inclusao`; POST `/simular` e `/{identificador}/analisar`. Política, qualificação, restrições e movimentação são obtidas no servidor por SPIs; o navegador não fornece renda nem histórico como prova. |
| F9: contratação | POST `/backend/credito/proposta-credito/{identificador}/contratar`, corpo `{"conta":"42","valorAceito":"1000.00"}`. Servidor mantém validade, elegibilidade, titularidade, instituição, atividade e igualdade do ID consultado. |
| F9: financeiro | Reutiliza `OperacoesContaAdaptador` existente para `IOperacoesContaIntegracao.consultarConta/creditar/debitar`. Valores BRL exatos; referências idempotentes; sem nova implementação de conta, saldo ou lançamento. Sucesso de contratação invalida consultas próprias e `F002`. |
| F9: acompanhamento e quitação | GET `/backend/credito/contrato-emprestimo/pesquisa` e `/{identificador}/visualizacao`; POST `/{identificador}/simular-quitacao`, `/quitar` e `/cancelar`. Quitação mantém comando UUID e valorEsperado. Template Method permanece intacto. |
| Eventos/executor | Nenhum evento ou executor novo. POST administrativo `/backend/credito/contrato-emprestimo/processar-vencimentos` e serviço existentes; disparo automático segue pendente por decisão do usuário. |

Rotas de tela existentes: `/cadastro/solicitacao-abertura-conta/inclusao`, `/credito/proposta-credito/inclusao`, `/credito/contrato-emprestimo/pesquisa` e `/credito/contrato-emprestimo/:identificador/visualizacao`. Menu global e registro compartilhado de rotas não foram alterados.

## Requisitos, modelos, código e testes

| Método/requisito | Correspondência e evidência |
|---|---|
| Cenários compreensíveis para o negócio | Três cenários Gherkin em F009.md: escolha pelo número, consulta indisponível e ausência de conta ativa. Automatizados em ResultadoAnaliseCredito.test.tsx; demais cenários de domínio permanecem na suíte Cucumber existente. |
| Testes antes do código novo | `tmp/integracao-f9-java-red.log`: compilação de teste falha pela ausência de ClienteCreditoSessaoConsulta. `tmp/integracao-f9-ui-red.log`: ausência do seletor/estados (4 falhas, 1 sucesso). Logs ficam fora do repositório. Corrigido erro inicial de chamada Maven antes de registrar a falha Java esperada. A ordem posterior dos commits não é evidência de TDD. |
| MDE e separação de camadas | CML de cadastro mantém SubtipoContaSolicitada, quatro limites e integração por interface (comentários RN011-012). CML de crédito mantém PropostaCredito.validarConta e dados de análise. O novo código é adaptador de infraestrutura e consumidor de apresentação; nenhuma entidade, operação ou invariante do domínio mudou. Não houve migração, tabela, alteração de modelo ou de domínio, nem nova prova de validade CML. |
| Invariantes no domínio | ValidarConta continua em PropostaCredito; quatro novos casos HTTP usam proposta real e confirmam rejeição antes de persistência/liberação. A UI seleciona dados; não decide titularidade bancária. |
| Identidade e SPI | Quatro testes unitários cobrem delegação, sessão atual, falha preservada, identidade em branco e dependência nula. Composição Spring resolve exatamente uma SPI de identidade e uma financeira; esta continua sendo a implementação de F2. |
| F5 RN011/RN012 | Teste HTTP existente ganhou asserções sobre referência, cliente, tipo/subtipo e limites distintos, preservando verificações de Rua, CPF e resolução IBGE. Colaboradores são mocks: não comprova suporte de F2 a conta conjunta/saque. |
| F9 UI e segurança | Sete testes cobrem envio do ID/valor aceito, filtro ativa/Cesbank, lista vazia, carregamento, erro/nova tentativa, paginação, ausência de consulta antes da aprovação e campos obrigatórios. Dois casos são verificados conjuntamente no mesmo cenário. HTTP mantém regras de conta contra envio adulterado. |
| Convenções locais | Skills de infraestrutura D5, backend D5, frontend, testes e programação defensiva consultadas. Somente os seis Java e três arquivos React aprovados foram passados a formatadores. Nenhum formatador global. |

A suíte HTTP ampliada é caracterização/reforço de comportamento existente e não exigiu mudança de backend. O teste de proposta usa login não numérico para impedir regressão à suposição de Cliente ID. Não foram removidas ou enfraquecidas asserções de colegas. O histórico anterior de TDD parcial permanece declarado nas validações originais; esta integração não corrige retroativamente esse desvio.

## Verificação executada

- Maven offline com Java 25 e agente Mockito: **574 testes em 84 suítes, zero falhas, erros ou ignorados**; compilação dos módulos até ui-backend aprovada.
- A primeira execução completa foi bloqueada em cinco testes de investimentos por conexão loopback negada no sandbox. Reexecução com permissão passou sem alterar testes/código desses integrantes.
- Frontend: **86 testes em 21 arquivos**, TypeScript `tsc -b` e build Vite aprovados (544 módulos). Após formatação restrita, repetidos os testes Java afetados e os sete testes do componente.
- Nenhum teste manual de navegador, PostgreSQL ou fluxo ponta a ponta com as fontes reais ausentes foi realizado nesta entrega. Composição de adaptadores usa segurança, repositório de contas e serviço de lançamentos simulados; não é teste financeiro real.
- PDF externo: `output/pdf/Pendencias_integracao_F5_F9_2026-12-06_atualizado.pdf`, na pasta de trabalho acima do checkout. Cinco páginas renderizadas e inspecionadas; seis pendências verificadas por extração de texto. Arquivo anterior preservado.

## Pendências e limites

O registro `pendencias-integracao-integrante2.md` detalha seis pendências: P01 acesso de novo cliente (6), P02 subtipo/titularidade (1), P03 saque inicial (1/6), P04 navegação compartilhada (responsável não presumido), P05 identidade canônica (1/6), P06 permissões centrais (6/mantenedor). Paliativos apenas propostos estão marcados como não implementados.

Continuam sem fonte definida os provedores IReferenciasCadastrais, IValidacaoCadastral, IParametrosCredito e IDadosAnaliseCredito. Há uma tradução consultável F6 login -> CPF -> Cliente F5, mas não foi implementado um agregador de análise incompleto nem inventada média/normalização de renda. Esses itens exigem fonte/critério e complemento ao plano antes de implementação. Ausência de provedor continua explícita por HTTP 503.

Portanto F5/F9 **não foram declaradas integradas ponta a ponta**. F5 pode continuar sofrendo perda de subtipo/saque no provedor já existente; esta entrega registra o defeito sem alterar o arquivo alheio. Não foram implantados bloqueios novos no serviço de aplicação fora da lista aprovada. A análise real e simulação dependem da política/dados pendentes. Esta limitação é anterior e permanece visível.

## Arquivos efetivamente alterados/criados

Paths relativos à raiz de cesbank. `SimulacaoEmprestimo.test.tsx` estava aprovado, mas não precisou mudar e foi preservado.

| Arquivo | Motivo |
|---|---|
| `docs/cadastro/funcionalidades/F005.md` | Atualizar o contrato de integração já fornecido por F2 e suas limitações. |
| `docs/cadastro/validacao-F005.md` | Registrar evidências atuais de F5, sem apagar o histórico de validação. |
| `docs/credito/funcionalidades/F009.md` | Especificar identidade, seleção de conta e cenários de aceitação da integração. |
| `docs/credito/validacao-F009.md` | Relacionar testes, correspondência com modelo e limites da integração. |
| `docs/cadastro/pendencias-integracao-integrante2.md` | Registro autorizado de necessidades externas e fontes ainda indefinidas. |
| `docs/cadastro/integracao-integrante2.md` | Este relatório próprio, com contratos e inventário da entrega. |
| `docs/agendamentos/integracao-integrante5.md` | Exceção documental aprovada: somente acrescentar seção do integrante 2. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/credito/contratoemprestimo/ClienteCreditoSessaoConsulta.java` | Provedor de IClienteCreditoConsulta que delega à identidade operacional existente. |
| `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/credito/contratoemprestimo/ClienteCreditoSessaoConsultaTest.java` | Quatro testes de identidade atual, falha, nulidade e ausência de cliente padrão. |
| `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/credito/contratoemprestimo/CreditoIntegracaoTest.java` | Composição Spring dos adaptadores reais com colaboradores externos simulados. |
| `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/cadastro/solicitacaoaberturaconta/SolicitacaoAberturaContaControladorTest.java` | Fortalecer asserções do pedido: referência, cliente, tipo, subtipo e quatro limites distintos. |
| `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/credito/propostacredito/PropostaCreditoControladorTest.java` | Usar login não numérico e conferir sua propagação para política e proposta. |
| `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/credito/contratoemprestimo/ContratoEmprestimoControladorTest.java` | Quatro cenários HTTP: conta de terceiro, inativa, de outra instituição ou ID divergente; sem crédito ou contrato persistido. |
| `ui-frontend/src/main/react/src/app/credito/emprestimo/emprestimo.api.ts` | Consulta paginada de contas próprias em F2; seleção de contas ativas Cesbank. |
| `ui-frontend/src/main/react/src/app/credito/emprestimo/ResultadoAnaliseCredito.tsx` | Substituir ID digitado por seleção agência/número; tratar carregamento, vazio, erro e nova tentativa; invalidar consultas F9/F002 após sucesso. |
| `ui-frontend/src/main/react/src/app/credito/emprestimo/ResultadoAnaliseCredito.test.tsx` | Sete cenários de seleção, conta elegível, estados de consulta, paginação e aceite obrigatório. |

## Auditoria e publicação

Comparação contra a base acima inclui arquivos novos e diff completo. Todos os 16 caminhos pertencem à lista aprovada; zero caminhos fora dela. O relatório do integrante 5 mantém integralmente o prefixo original, byte a byte. Nenhum código, teste, modelo, configuração, estilo global, menu ou rota de colega foi modificado. Não havia alterações preexistentes no checkout além do registro de pendências criado nesta tarefa.

Commits separados por funcionalidade e artefato existente; documentação transversal de integração tem commit próprio, incluindo a seção compartilhada expressamente autorizada. Não há commits vazios de domínio, modelagem, persistência ou backend de produção, pois essas camadas não foram alteradas. Datas naturais; nenhum histórico anterior reescrito. Commit e push solicitados pelo usuário após verificações aprovadas.

## Atualização de 08/12/2026 — conclusão da lista de arquivos aprovada

Base `b673423`; política e manifesto de 58 caminhos aprovados pelo usuário antes da implementação. A tabela e os resultados desta seção descrevem a nova entrega; os registros anteriores permanecem históricos. O relatório do integrante 5 não foi alterado nesta etapa.

### Requisitos e correspondência entre modelo e código

| Requisito | Modelo / código / verificação |
|---|---|
| F5 RN5 — endereço | IReferenciasCadastrais existente → ReferenciasCadastraisAdaptador/ConsultaCepViaCep. Consulta real ViaCEP; teste com HTTP local cobre resposta válida, CEP inexistente, formato inválido e falha técnica. Não cria tabela IBGE. |
| F5 RN8/RN12 — qualificação e limites | RendaInformada.mensalizada no CML e domínio; testes das nove periodicidades/precisão e OUTROS indisponível para crédito. Fonte própria aplica as três faixas aprovadas e faixa zero para OUTROS. F2/F7 inicializam os quatro limites sem nova conta ou lançamento em F5. |
| F5 RN9 — consentimento | Recursos próprios de termos/privacidade e versões idênticas ao GET informacoes. Textos disponíveis antes do aceite; teste React verifica ambos e preserva Rua, CPF único e contatos. Divergência de versões impede envio. |
| F5 RN11 — capacidade do provedor | Consome exigirSubtipoSuportado de F2; só individual é ofertada como disponível. Conjuntas seguem requisito pendente; nunca há confirmação fictícia. |
| F9 RN1–4/RN7 — simulação | ParametrosCreditoAdaptador lê política explicitamente aprovada e validada pelo objeto PoliticaCredito. Simulação foi desacoplada da fonte de análise; teste HTTP simula sem IDadosAnaliseCredito e preserva o contrato existente. |
| F9 RN5/RN6 — análise | Renda vem de F6 CPF→Cliente F5; CriteriosAnaliseCredito define período civil e média. Consulta JPA somente leitura testa cliente, natureza, datas, empréstimos e transferências próprias. Ausência de restrições reais impede aprovação, sem mock de produção. |
| F9 RN8/RN12 — decisão/liberação | CML/DBML próprios: conta opcional somente antes dos estados financeiros. Contrato em análise é persistido, recebe decisão/motivo, pode ser cancelado aprovado e não pode mais ser creditado. Contrato ativo anterior mantém construtor/getConta/JSON. Testes de domínio, aplicação, persistência e HTTP preservam idempotência e titularidade. |
| F9 RN9/RN11 — cronograma/quitação | Operações existentes de Price/quitação e Template Method preservadas. A regressão completa mantém cobertura de saldo, encargos, amortização parcial, valor esperado e UUID. |
| F9 RN10 — cobrança | CobrancaParcelasExecutor privado agenda F9 a cada minuto e cria a transação do chamador. Reutiliza CobrancaParcelasServico e seus débitos idempotentes. Teste sem esperas reais cobre início único, fonte ausente, falha/recuperação, rollback/commit e parada. Não registra scheduling global/F4. |

### Método e verificações

Foram consultadas as skills locais de requisitos/BDD/modelagem/domínio D5/infraestrutura/backend/frontend/testes/programação defensiva. Requisitos e cenários concretos foram especificados, modelos atualizados e ambos os CML validados individualmente; a revisão semântica conferiu campos/estados/portas sem inferir conformidade apenas pela sintaxe.

Logs externos em `../tmp/`: conclusao2-dominio-red.log (mensalizada ausente), conclusao2-credito-red.log (classe/operações ausentes), conclusao2-integracao-red.log (persistência da recusa ainda não implementada), conclusao2-adaptadores-red.log, conclusao2-dados-executor-red.log, conclusao2-front-red.log (8 falhas/8 sucessos) e conclusao2-backend-red.log (informacoes/simulação/conta opcional). Esses registros antecedem os respectivos comportamentos novos. A cobertura complementar de reutilização/cancelamento no serviço de contratação foi acrescentada após sua refatoração; portanto não se declara TDD integral de cada ramo. Não se reescreve o histórico para simular ordem de desenvolvimento.

Regressão completa: **632 testes Java em 97 suítes**, sem falhas, erros ou ignorados; **93 testes React em 23 arquivos**; TypeScript e build Vite aprovados. Os testes Java usaram JDK25/agente Mockito, HTTP local e H2. Os novos testes de infraestrutura usam mocks de segurança/fontes quando declarados; a consulta JPA usa entidades bancárias reais existentes com fixtures. Não houve validação desta etapa em PostgreSQL nem navegador real, nem teste ponta a ponta com verificação documental real ausente.

Nenhum POM, application.properties/yml, autenticação, credencial, menu, estilo global, modelo compartilhado ou arquivo de outro integrante foi modificado. Dados e textos acadêmicos ficam somente nos quatro recursos próprios aprovados. Interfaces financeiras e caminhos existentes foram preservados; o GET informacoes e os campos contratoAssociado/situacaoContrato são aditivos. JSON pré-liberação pode omitir conta; nos contratos ativos o campo continua textual.

### Limites atuais

A lista aprovada foi implementada até as fronteiras disponíveis. F5/F9 ainda não podem ser declaradas completas ponta a ponta: P01/P02/P04/P05/P07 permanecem no registro próprio. A ausência de verificador documental/restrições não foi substituída por sucesso fictício. O novo executor está ligado, mas não cria contratos ou crédito fictícios para demonstrar execução.

### Inventário desta atualização

| Arquivo | Finalidade |
|---|---|
| `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/cadastro/solicitacaoaberturaconta/spi/IInformacoesAberturaContaConsulta.java` | Expor textos/versionamento dos termos e subtipos suportados à apresentação, sem alterar o contrato de criação operacional de conta. |
| `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/credito/contratoemprestimo/ContratoEmprestimoAplicacaoServico.java` | Liberar contrato aprovado existente, impedir contratação cancelada/recusada e preservar idempotência. Projetar estados sem conta sem inventar identificador. |
| `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/credito/contratoemprestimo/ContratoEmprestimoProjecao.java` | Liberar contrato aprovado existente, impedir contratação cancelada/recusada e preservar idempotência. Projetar estados sem conta sem inventar identificador. |
| `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/credito/propostacredito/PropostaCreditoAplicacaoServico.java` | Criar o registro de contrato em análise e registrar a decisão correspondente à proposta, na mesma transação do chamador. |
| `aplicacao/src/test/java/br/com/cesbank/cesbank/aplicacao/credito/contratoemprestimo/ContratoEmprestimoAplicacaoServicoTest.java` | Verificar cancelamento antes de crédito, retomada de contrato aprovado, repetição idempotente e preservação de cobrança/quitação existentes. |
| `aplicacao/src/test/java/br/com/cesbank/cesbank/aplicacao/credito/propostacredito/PropostaCreditoAplicacaoServicoTest.java` | Verificar contrato e histórico correspondentes à análise com colaboradores externos simulados. |
| `docs/cadastro/funcionalidades/F005.md` | Especificar referências acadêmicas, renda mensal equivalente, limites do provedor F2 e cenários/evidências da integração. |
| `docs/cadastro/integracao-integrante2.md` | Atualizar somente o relatório do integrante 2 e as pendências externas, preservando registros históricos. |
| `docs/cadastro/pendencias-integracao-integrante2.md` | Atualizar somente o relatório do integrante 2 e as pendências externas, preservando registros históricos. |
| `docs/cadastro/projeto.cml` | Especificar referências acadêmicas, renda mensal equivalente, limites do provedor F2 e cenários/evidências da integração. |
| `docs/cadastro/validacao-F005.md` | Especificar referências acadêmicas, renda mensal equivalente, limites do provedor F2 e cenários/evidências da integração. |
| `docs/credito/funcionalidades/F009.md` | Especificar a política aprovada, os critérios, o ciclo auditável do contrato e a conta ainda não vinculada antes da liberação; manter modelos e código correspondentes. |
| `docs/credito/politica-academica-proposta.md` | Especificar a política aprovada, os critérios, o ciclo auditável do contrato e a conta ainda não vinculada antes da liberação; manter modelos e código correspondentes. |
| `docs/credito/projeto.cml` | Especificar a política aprovada, os critérios, o ciclo auditável do contrato e a conta ainda não vinculada antes da liberação; manter modelos e código correspondentes. |
| `docs/credito/projeto.dbml` | Especificar a política aprovada, os critérios, o ciclo auditável do contrato e a conta ainda não vinculada antes da liberação; manter modelos e código correspondentes. |
| `docs/credito/validacao-F009.md` | Especificar a política aprovada, os critérios, o ciclo auditável do contrato e a conta ainda não vinculada antes da liberação; manter modelos e código correspondentes. |
| `dominio-cadastro/src/main/java/br/com/cesbank/cesbank/dominio/cadastro/cliente/RendaInformada.java` | Acrescentar conversão mensal segundo a política aprovada, preservando construtor e campos existentes; OUTROS sem frequência não vira renda inventada. |
| `dominio-cadastro/src/test/java/br/com/cesbank/cesbank/dominio/cadastro/cliente/RendaInformadaTest.java` | Testar periodicidades, precisão, arredondamento e ausência de conversão para OUTROS antes do código novo. |
| `dominio-credito/src/main/java/br/com/cesbank/cesbank/dominio/credito/contratoemprestimo/ContratoEmprestimo.java` | Registrar análise, aprovação/recusa e cancelamento como estados reais; permitir ausência de conta somente antes da ativação e exigir vínculo para liberação. Preservar uso existente de conta em contratos ativos. |
| `dominio-credito/src/main/java/br/com/cesbank/cesbank/dominio/credito/propostacredito/CriteriosAnaliseCredito.java` | Encapsular janela e cálculo da média de movimentação, mantendo regras fora dos adaptadores de persistência. |
| `dominio-credito/src/test/java/br/com/cesbank/cesbank/dominio/credito/contratoemprestimo/ContratoEmprestimoStepDefinitions.java` | Testar estados pré-liberação, conta opcional antes da ativação, recusa terminal e cancelamento que impede crédito posterior. |
| `dominio-credito/src/test/java/br/com/cesbank/cesbank/dominio/credito/contratoemprestimo/ContratoEmprestimoTest.java` | Testar estados pré-liberação, conta opcional antes da ativação, recusa terminal e cancelamento que impede crédito posterior. |
| `dominio-credito/src/test/java/br/com/cesbank/cesbank/dominio/credito/propostacredito/CriteriosAnaliseCreditoTest.java` | Testar período civil, média com meses sem movimento e precisão antes da implementação. |
| `dominio-credito/src/test/resources/features/contrato-emprestimo.feature` | Descrever cenários concretos da análise, decisão, cancelamento e liberação sem modificar a suíte compartilhada. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cadastro/solicitacaoaberturaconta/ConsultaCepViaCep.java` | Implementar referências próprias e consulta real CEP/IBGE; consumir o limite de subtipos publicado por F2 e falhar explicitamente em indisponibilidade. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cadastro/solicitacaoaberturaconta/ReferenciasCadastraisAdaptador.java` | Implementar referências próprias e consulta real CEP/IBGE; consumir o limite de subtipos publicado por F2 e falhar explicitamente em indisponibilidade. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/credito/contratoemprestimo/CobrancaParcelasExecutor.java` | Acionar somente CobrancaParcelasServico a cada minuto, com transações, parada junto à aplicação e tratamento de falhas. Não usar EnableScheduling/configuração global nem implementar F4. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/credito/contratoemprestimo/ContratoEmprestimoJpa.java` | Persistir conta ausente apenas no registro pré-liberação, mantendo a estrutura de contrato existente e compatibilidade dos registros ativos. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/credito/propostacredito/DadosAnaliseCreditoAdaptador.java` | Publicar a política aprovada; ler qualificação por vínculo confiável existente e movimentação por consultas somente leitura sobre entidades de F2. Não criar tabela/entidade bancária nem retornar restrições vazias quando a fonte está ausente. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/credito/propostacredito/IHistoricoMovimentacaoCreditoJpa.java` | Publicar a política aprovada; ler qualificação por vínculo confiável existente e movimentação por consultas somente leitura sobre entidades de F2. Não criar tabela/entidade bancária nem retornar restrições vazias quando a fonte está ausente. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/credito/propostacredito/ParametrosCreditoAdaptador.java` | Publicar a política aprovada; ler qualificação por vínculo confiável existente e movimentação por consultas somente leitura sobre entidades de F2. Não criar tabela/entidade bancária nem retornar restrições vazias quando a fonte está ausente. |
| `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/cadastro/solicitacaoaberturaconta/ConsultaCepViaCepTest.java` | Verificar catálogo/versões/faixas e respostas HTTP do CEP com servidor de teste, sem dados geográficos fixos em produção. |
| `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/cadastro/solicitacaoaberturaconta/ReferenciasCadastraisAdaptadorTest.java` | Verificar catálogo/versões/faixas e respostas HTTP do CEP com servidor de teste, sem dados geográficos fixos em produção. |
| `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/credito/contratoemprestimo/CobrancaParcelasExecutorTest.java` | Verificar ciclo de vida, execução transacional, recuperação após falha, ausência de provedor e cancelamento do agendamento sem esperas reais. |
| `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/credito/contratoemprestimo/ContratoEmprestimoRepositorioTest.java` | Verificar persistência de análise, recusa e cancelamento sem conta, além da regressão dos contratos ativos. |
| `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/credito/propostacredito/DadosAnaliseCreditoAdaptadorTest.java` | Cobrir política, renda, vínculo ausente, fonte de restrições ausente e consulta de histórico com isolamento por cliente e exclusões aprovadas. |
| `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/credito/propostacredito/HistoricoMovimentacaoCreditoJpaTest.java` | Cobrir política, renda, vínculo ausente, fonte de restrições ausente e consulta de histórico com isolamento por cliente e exclusões aprovadas. |
| `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/credito/propostacredito/ParametrosCreditoAdaptadorTest.java` | Cobrir política, renda, vínculo ausente, fonte de restrições ausente e consulta de histórico com isolamento por cliente e exclusões aprovadas. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/cadastro/solicitacaoaberturaconta/SolicitacaoAberturaContaControlador.java` | Acrescentar consulta própria de informações para termos/capacidades, preservando os caminhos e JSON existentes de referências e inclusão. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/credito/contratoemprestimo/ContratoEmprestimoRecurso.java` | Expor estados reais e conta ainda não vinculada, preservando ações de contratação/quitação/cancelamento e verificação de propriedade. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/credito/propostacredito/PropostaCreditoControlador.java` | Responder vínculo com contrato analisado por campo adicional e separar leituras/simulação das dependências exclusivas da análise, sem remover campos existentes. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/credito/propostacredito/PropostaCreditoRecurso.java` | Responder vínculo com contrato analisado por campo adicional e separar leituras/simulação das dependências exclusivas da análise, sem remover campos existentes. |
| `ui-backend/src/main/resources/cadastro/privacidade-academica.md` | Guardar a política acadêmica aprovada e os textos exibidos ao cliente; não alterar application.properties/yml ou configurações globais. |
| `ui-backend/src/main/resources/cadastro/referencias-academicas.json` | Guardar a política acadêmica aprovada e os textos exibidos ao cliente; não alterar application.properties/yml ou configurações globais. |
| `ui-backend/src/main/resources/cadastro/termos-uso-academicos.md` | Guardar a política acadêmica aprovada e os textos exibidos ao cliente; não alterar application.properties/yml ou configurações globais. |
| `ui-backend/src/main/resources/credito/politica-academica.json` | Guardar os parâmetros e critérios aprovados com versão e origem; não alterar configurações globais. |
| `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/cadastro/solicitacaoaberturaconta/SolicitacaoAberturaContaControladorTest.java` | Verificar informações novas, ausência de fontes, preservação do pedido e rejeição explícita de integração não disponível. |
| `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/credito/contratoemprestimo/ContratoEmprestimoControladorTest.java` | Verificar estados sem conta, cancelamento anterior à ativação, proibição de crédito de contrato terminal e compatibilidade dos contratos ativos. |
| `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/credito/propostacredito/PropostaCreditoControladorTest.java` | Verificar dependências por operação e associação da decisão ao contrato, sem aprovar análise sem restrições verificáveis. |
| `ui-frontend/src/main/react/src/app/cadastro/aberturaconta/AberturaConta.test.tsx` | Apresentar os textos antes do aceite e a disponibilidade real dos subtipos. Preservar Rua, ausência de IBGE digitado, CPF único e numeração separada dos contatos. |
| `ui-frontend/src/main/react/src/app/cadastro/aberturaconta/AberturaConta.tsx` | Apresentar os textos antes do aceite e a disponibilidade real dos subtipos. Preservar Rua, ausência de IBGE digitado, CPF único e numeração separada dos contatos. |
| `ui-frontend/src/main/react/src/app/cadastro/aberturaconta/abertura-conta.api.ts` | Apresentar os textos antes do aceite e a disponibilidade real dos subtipos. Preservar Rua, ausência de IBGE digitado, CPF único e numeração separada dos contatos. |
| `ui-frontend/src/main/react/src/app/credito/emprestimo/DetalheContratoEmprestimo.test.tsx` | Exibir o contrato da análise, permitir cancelamento aprovado antes da liberação e tratar ausência de conta/recusa. Preservar seleção por agência/número, aceite e validações do servidor. |
| `ui-frontend/src/main/react/src/app/credito/emprestimo/DetalheContratoEmprestimo.tsx` | Exibir o contrato da análise, permitir cancelamento aprovado antes da liberação e tratar ausência de conta/recusa. Preservar seleção por agência/número, aceite e validações do servidor. |
| `ui-frontend/src/main/react/src/app/credito/emprestimo/ResultadoAnaliseCredito.test.tsx` | Exibir o contrato da análise, permitir cancelamento aprovado antes da liberação e tratar ausência de conta/recusa. Preservar seleção por agência/número, aceite e validações do servidor. |
| `ui-frontend/src/main/react/src/app/credito/emprestimo/ResultadoAnaliseCredito.tsx` | Exibir o contrato da análise, permitir cancelamento aprovado antes da liberação e tratar ausência de conta/recusa. Preservar seleção por agência/número, aceite e validações do servidor. |
| `ui-frontend/src/main/react/src/app/credito/emprestimo/emprestimo.api.ts` | Exibir o contrato da análise, permitir cancelamento aprovado antes da liberação e tratar ausência de conta/recusa. Preservar seleção por agência/número, aceite e validações do servidor. |

Auditoria: 57 caminhos alterados/criados, todos aprovados. 1365 arquivos versionados fora da lista preservados por SHA-256 contra a fotografia anterior. `ContratoEmprestimoControlador.java` estava aprovado, mas não precisou de alteração; foi preservado.

### Verificação HTTP real e artefato de pendências

Após a formatação restrita aos 34 Java e oito arquivos React aprovados, a versão final foi compilada novamente. Um programa temporário externo ao checkout iniciou o backend real somente em 127.0.0.1, porta efêmera, com H2 em memória e demonstração/agendamentos F4 desativados por argumentos dessa execução. Nenhuma configuração do projeto foi alterada. O processo e o banco foram encerrados ao final.

Resultados no log externo `../tmp/conclusao2-http-real.log`:

- Sem sessão: GET de referências F5 respondeu **401**, confirmando P01.
- Autenticado: GET de referências F5, GET informacoes F5 e GET de política F9 responderam **200**, carregando os recursos reais aprovados.
- POST de simulação F9, com sessão/CSRF reais, respondeu **200**, preservando R$ 1.000,00 e juros de 1% a.m.; houve persistência real da proposta no H2 isolado.
- POST de análise sem fonte/vínculo disponível respondeu **503 IntegracaoPendente**, sem sucesso fictício. Isso não é demonstração de uma liberação financeira completa.
- A chamada pelo próprio adaptador ao ViaCEP público retornou **IBGE 3550308 / SP** para CEP 01001000. Testes de falhas/inexistência usam HTTP local controlado.

PDF atualizado fora do checkout: `../output/pdf/Pendencias_integracao_F5_F9_2026-12-08.pdf`, quatro páginas renderizadas e inspecionadas. Agrupa P01/P02/P04/P05/P07 por integrante/responsável; P03 aparece como avanço resolvido, não como perda de saque pendente. Nenhuma mensagem ou arquivo foi enviado aos colegas.

### Atualização remota final — b69e319

Antes dos commits próprios, origin/main recebeu `b69e319` (integrante 6), com três arquivos fora da lista: LimitesContaServico, AutenticacaoControlador e AutenticacaoRecurso. Foi incorporado por fast-forward sem conflito ou edição local desses arquivos. As permissões centrais de F5/F9 foram entregues pelo responsável, resolvendo P06. Os registros anteriores sobre essa ausência são históricos; PDF e estado final foram atualizados. P01/P02/P04/P05/P07 permanecem.

A auditoria final compara alterações próprias contra b69e319 e confere os arquivos externos com a fotografia original, atualizada somente pelos três blobs recebidos do remoto e registrados em conclusao2-pull-adicional.json, fora do checkout. O escopo próprio permanece em 57 caminhos aprovados. A regressão foi repetida sobre o conjunto atualizado: 632 testes Java/97 suítes, zero falhas/erros/ignorados. A verificação HTTP real foi repetida e confirmou os três campos centrais de autorização, os GETs de referências/informações/política, a simulação 200 e o bloqueio 503 da análise sem fonte/vínculo. ViaCEP real também respondeu corretamente. Frontend permanece com 93 testes/23 arquivos, TypeScript e build aprovados.

Os commits desta etapa são separados por F5/F9 e artefatos, sem commits vazios. Política acadêmica comum e relatórios de integração próprios, ambos previamente aprovados, têm commits transversais com finalidade explícita. A ordem dos commits não é usada como evidência de TDD. Nenhum histórico anterior é reescrito; publicação solicitada pelo usuário após as verificações.
