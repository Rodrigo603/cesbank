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


## Conclusão da execução de 08–09/12/2026 — base 5bac93e

Esta seção é o estado atual; as anteriores são históricas. Árvore e stage inicialmente limpos em 5bac93e61f703e7a421ca8f315dbb5775f7a224a. A autorização atual permite ajustes essenciais compartilhados/de colegas e substitui as antigas restrições de autoria. Não houve add, commit, push, troca de branch, reset, restore, clean ou reescrita de histórico; nenhum banco compartilhado foi utilizado.

### Escopo e decisões

Integrante 2: F5 e F9, RN1–12 de cada. Fonte: C:/Users/andre/Downloads/Atividade_2026_02_-_Integrante_2_com_prints (1).pdf, 28 páginas: F5 p.1–10, F9 p.11–24, anexos p.24–28. Texto e 28 imagens extraídos; quatro montagens de protótipos observadas. Conferidos AGENTS.md, skills locais aplicáveis, especificações, modelos, política, validações, auditorias e passagens I1→I2 disponíveis. Houve inventário/busca transversal de docs/ e leitura dos documentos aplicáveis; não se declara revisão integral de cada linha das conversas históricas alheias. Protótipos auxiliares de encerramento/gestão não ampliam F5, conforme validacao-F005.md/contexto-cesbank.md.

O usuário delegou as decisões ausentes. Adotada revisão humana interna auditada como fonte documental/restrições do exercício: ausência mantém EM_ANALISE, nunca aprovação fictícia. Administrador examina anexos, registra compatibilidade, restrições e justificativa/fonte; persistem analista, instante e hashes do conteúdo/metadados. F9 usa a mesma fonte. Não equivale a Receita/Serasa ou verificador oficial contratado. Cliente aprovado cria credenciais no agregado F6, vinculado ao ID cadastral. Acompanhamento/ativação pertencem à sessão HTTP que enviou os dados.

Conjuntas permanecem indisponíveis: documentos/contratos não definem aceite de cotitular ou autorização da conjunta simples. A decisão conservadora foi anunciada ao usuário; RN11 é parcial. Não se inventou uma regra financeira para atingir uma métrica.

### Todos os requisitos e situação comprovada

Referências RN remetem ao PDF e às seções homônimas de funcionalidades/F005.md e ../credito/funcionalidades/F009.md. “Implementado e validado” significa nas camadas indicadas, com política acadêmica e H2; não significa homologação PostgreSQL ou bancária oficial.

| Requisito / PDF | Implementação e evidência | Situação |
|---|---|---|
| F5 RN1 CPF, p.1–2 | Cpf; dígitos/regex, domínio/BDD, HTTP/formulário | Implementado e validado |
| F5 RN2 unicidade, p.2 | ClienteServico/constraint CPF; regressões e replay HTTP sem segunda conta | Implementado e validado |
| F5 RN3 maioridade, p.2–3 | Cliente/solicitação com data explícita; domínio/BDD/rejeições | Implementado e validado |
| F5 RN4 nomes, p.3 | Cliente/nomeExibido; regressão e nome social observado na UI | Implementado e validado |
| F5 RN5 endereço, p.3–4 | ReferenciasCadastraisAdaptador→ViaCEP/IBGE no servidor; HTTP local e ViaCEP externo real na UI | Implementado e validado |
| F5 RN6 contatos, p.4 | Contato/principais; domínio/HTTP e reaproveitamento na credencial | Implementado e validado |
| F5 RN7 documentos, p.4–5 | DocumentoCadastral/ValidacaoCadastralInterna; anexo persistido, revisão e rejeição sem cliente/conta/acesso | Implementado e validado na fonte interna |
| F5 RN8 qualificação, p.5–6 | Qualificacao/RendaInformada.mensalizada; periodicidades/política/cadastro real em F9 | Implementado e validado |
| F5 RN9 consentimento, p.6–7 | Termos/versionamento/origem/horário servidor; testes e textos/aceites observados | Implementado e validado |
| F5 RN10 decisão, p.7–8 | Solicitação/aplicação; revisão+análise+abertura transacionais; pendente/aprovação/recusa/rollback HTTP | Implementado e validado |
| F5 RN11 criação, p.8 | IAberturaContaIntegracao→F2; individual real, saldo zero/idempotência | **Parcial: conjuntas indisponíveis** |
| F5 RN12 limites, p.8–9 | Pedido→LimitesContaIniciais.garantir/F7; quatro limites distintos no H2 | Implementação anterior, integração agora validada |
| F9 RN1 simulação, p.12 | PropostaCredito/política/validade; domínio, HTTP, React e custos na UI antes do aceite | Implementado e validado |
| F9 RN2 Price, p.12–13 | SistemaPrice/BigDecimal; regressões e cronograma real com última parcela ajustada | Implementado e validado |
| F9 RN3 CET, p.13 | CalculadoraCet/fluxos datados; testes numéricos e taxas mensal/anual observadas | Implementado e validado |
| F9 RN4 tributo, p.13–14 | CalculadoraTributo/ParametrosCreditoAdaptador; política aprovada, testes/líquido real | Implementado e validado no exercício |
| F9 RN5 análise, p.14 | DadosAnaliseCreditoAdaptador→cadastro/revisão/histórico JPA; recusa sem histórico, aprovação real; oferta reduzida nas regressões | Implementado e validado |
| F9 RN6 renda, p.14–15 | Renda mensalizada/contratos ativos/lock cliente; regressões e fonte canônica HTTP | Implementado e validado |
| F9 RN7 faixas, p.15 | PoliticaCredito/PropostaCredito; limites/prazos/rejeições na suíte | Implementado e validado |
| F9 RN8 liberação, p.15 | Identidade/seleção F2/IOperacoesContaIntegracao; titularidade/atividade/instituição, crédito idempotente/concorrência e UI real | Implementado e validado |
| F9 RN9 cronograma, p.15–16 | Parcela/calendário; centavos/datas nas regressões e cronograma visual, data UI em America/Sao_Paulo | Implementado e validado |
| F9 RN10 cobrança, p.16–19 | Executor/Servico/Template Method/F2; scheduler controlado e dinheiro H2 real: débito, atraso, multa única, repetição/recuperação | Implementado e validado; sem espera de vencimento natural na UI |
| F9 RN11 quitação, p.19–23 | Simular/quitar/UUID/valorEsperado; total e parciais nas regressões; HTTP/UI total idempotente e Liquidado após reload | Implementado e validado |
| F9 RN12 estados, p.23–24 | Contrato/histórico/locks; transições/terminais, reanálise rejeitada e cancelamento concorrente | Implementado e validado |
| Anexos, p.24–28 | Enums/formatos monetários/datas/CPF nos fluxos F5/F9 | Conferidos os aplicáveis; regras incidentais de outros domínios não ampliam escopo |

### Integrações e causas corrigidas

1. Abertura pública limitada às rotas necessárias; CSRF e autenticação restante preservados. Inclusão não concede consulta/alteração/exclusão anônima. Tratada a exceção de consulta de permissão anônima do D5.
2. Envio persiste EM_ANALISE e sessão autora. Revisão administrativa real e conclusão compartilham transação POST D5. Leitura carrega coleções necessárias, sem lazy failure/ResultSet fechado. Horário de envio em microssegundos mantém replay após persistência.
3. Acesso reutiliza DadosCliente/Credencial F6 e seu critério de senha, sem tabela paralela de senha. Vínculo único login→Cliente ID resolve conta, limites e F9. Autenticação usa a mesma credencial alterada por F6. Rotas legadas F6 receberam verificação de titularidade, essencial ao expor novos clientes. Senhas novas usam PBKDF2 com salt, preservando resumos/histórico legados e OTP.
4. Menu/rotas consomem permissões centrais já existentes. Acompanhamento por URL permite recarga na sessão autora sem reenviar documentos; polling/ativação e fila de revisão têm estados de carregamento, erro, vazio e sucesso. Conjuntas explicitamente indisponíveis.
5. F9 usa ID cadastral vinculado; legados sem vínculo mantêm tradução anterior. Contratação bloqueia e relê contrato, serializando com cancelamento/cobrança/quitação. Reanálise decidida é rejeitada antes de duplicar contrato.
6. Teste financeiro revelou refresh de conta descartando lançamento pendente ao bloquear novamente na mesma transação: flush antes de refresh em F2 preserva os efeitos. Contrato é atualizado depois de adquirir lock, evitando versão otimista obsoleta na concorrência. Nenhuma regra monetária foi alterada.
7. Data mínima da UI usa fuso de negócio; link terminal não promete cancelamento indisponível. Contratos públicos, construtores e JSON preservados; aguardaAnalise é default aditivo e vínculo F2 é opcional nas composições anteriores. Rotas e permissão revisar são aditivas. Nenhuma mudança incompatível.


### Comandos e evidências de validação

JDK25 disponível em ../tmp/jdk25/jdk-25.0.5.1+2; Maven já instalado no IntelliJ; Mockito/cache/node_modules reutilizados. Nenhuma dependência/POM alterada ou ferramenta baixada nesta execução.

```powershell
# Raiz cesbank, JAVA_HOME com JDK25
& 'C:/Program Files/JetBrains/IntelliJ IDEA Community Edition 2025.2/plugins/maven/lib/maven3/bin/mvn.cmd' -o -B '-DargLine=-javaagent:C:/Users/andre/.m2/repository/org/mockito/mockito-core/5.23.0/mockito-core-5.23.0.jar' package -pl '!ui-frontend'
# ui-frontend/src/main/react
node node_modules/vitest/vitest.mjs run
node node_modules/typescript/bin/tsc -b
node node_modules/vite/bin/vite.js build
# Raiz, cache existente do validador
mvn -o -q '-Dmaven.repo.local=C:/Users/andre/Documents/REQUISITOS/tmp/m2' exec:java -f .agents/skills/validar-modelo/scripts/pom.xml '-Dexec.args=validate --input docs/cadastro/projeto.cml'
git diff --check
git diff --cached --stat
git status --short
```

**Resultado: 643 testes Java em 101 suítes, zero falhas/erros/ignorados; package aprovado nos 17 projetos do reactor** (ui-frontend compilado separadamente). **99 testes React em 26 arquivos**, TypeScript e Vite aprovados. Totais Java calculados dos XML Surefire, sem somar execuções iterativas. CML cadastro: mensagem has been validated without errors; CLI imprimiu interrupção de thread EMF no encerramento, sem erro de validação. DBML conferido contra ORM, sem alegação de validação automática. Modelo de crédito não mudou nesta execução.

Logs locais fora do checkout, em ../tmp/: entrega-i2-package-verificado.log, entrega-i2-front-verificado.log, entrega-i2-types-verificado.log, entrega-i2-build-verificado.log e entrega-i2-cml2.log. Os logs são evidência local desta sessão, não arquivos versionados. Não foram apagados artefatos ou relatórios alheios.

Níveis de evidência:

- Unidade/BDD/React: regras, rejeições e estados com mocks quando apropriado. Novos cenários de anonimato/permissões, PBKDF2/legado, acompanhamento/revisão/ativação, menu e virada UTC. Testes existentes de colegas preservados.
- AberturaContaIntegracaoHttpTest: HTTP/segurança/H2 reais; CEP/documentos/restrições simulados explicitamente. Confirma CSRF, conta única, quatro limites, rejeições/rollback; não prova autenticidade documental.
- CadastroCreditoPontaAPontaTest: HTTP localhost, sessões/CSRF, Spring completo, revisão interna, identidade, conta, limites, lançamentos e crédito H2 reais. Somente ViaCEP é mock externo. Spy financeiro pausa concorrência e chama o método real. Cobre recusa terminal, terceiro, credenciais e troca de senha, liberação/quitação idempotentes, cancelamento concorrente, cobrança/atraso/recuperação.
- Regressão completa inclui F2/operações, F6/identidade/limites, investimentos, cartões, agendamentos e demais módulos. F6: senha antiga recusada após troca, nova autenticando, histórico legado preservado; endpoints legados negam terceiro. F2: efeitos preservados/não duplicados; composições anteriores sem vínculo passam. Não se alterou teste de colega.
- Navegador real 4200→8080, sem interceptar respostas: cinco etapas F5, ViaCEP externo real, anexo explicitamente QA, revisão administrativa, polling, criação de acesso, login e conta própria; F9 recusou corretamente por histórico insuficiente. Segunda rodada com histórico preparado pelos serviços reais em H2: simulação1000/12, 12×88,85 (última88,84), CET1,31% a.m./17,22% a.a., líquido979,79; aprovação, seleção da própria conta, liberação, cronograma, quitação1000 excluindo66,19 de juros futuros, Liquidado/saldo0 preservados após recarregar. Fixture explícita de teste, sem pessoa/dinheiro real ou fallback no produto.
- Telas desktop observadas e comparadas à estrutura dos protótipos/estilo existente, sem alegação pixel a pixel. Mobile390×844 observado sem overflow da página (clientWidth375=scrollWidth375; tabela com rolagem própria). Console consultado sem erros na rodada F5/recusa. Recarga da nova rota F5 tem teste React; recarga visual final foi do contrato. Executor foi testado com scheduler controlado, sem esperar um vencimento natural no navegador.

Falhas investigadas: loopback negado no sandbox era limitação ambiental, reexecutada com permissão local; sem enfraquecer testes. Falhas reais de anonimato, lazy loading, precisão temporal, lock concorrente e perda de lançamento no refresh foram corrigidas e reexecutadas. Corrigido payload de teste próprio para enviar comando de quitação exigido pelo contrato. Acrescentados stubs de releitura ao teste próprio, sem remover asserções. Não houve alteração de testes de colegas.

### Pendências anteriores e limites restantes

| ID | Situação atual |
|---|---|
| P01 | Atendida e validada: abertura anônima limitada, revisão/ativação reais, HTTP/UI. |
| P02 / I1-INT-009 | **Parcial**: individual entregue; conjunta simples/solidária continuam indisponíveis. |
| P03 | Quatro limites já implementados pelos colegas; integração agora comprovada em H2, sem reivindicar autoria. |
| P04 | Atendida: menu condicional, React e navegador. |
| P05 / I1-INT-008 | Atendida para novos cadastros: vínculo único, provisionamento, autenticação, conta própria e F9 reais. Legados preservados; nenhuma migração presumida. |
| P06 | Já atendida pelo responsável na base, consumida/verificada nesta execução. Revisar é adição própria. |
| P07 | Atendida no escopo acadêmico delegado: fonte interna auditada; não equivale a fonte oficial externa. |
| I1-INT-005 | Consulta de qualificação previamente entregue preservada; limites iniciais comprovados. Não se reimplementou nem declarou completo o consumidor de tetos/carência de alteração F7. |

Pendências com causa, ação e critério:

- **RN11/P02, parcial:** faltam regras de aceite de cotitular/identificação e autorização da conjunta simples. Decisão do grupo necessária; depois ampliar modelo/contratos operacionais e consumidores. Fechamento: abrir simples/solidária com titulares reais aceitos, persistir subtipo, validar permissões de movimentação/UI/API/concorrência. Habilitar seletor sozinho não entrega o requisito.
- **Perda/expiração da sessão antes da ativação:** recarga na sessão autora funciona; retomada em outra sessão não é permitida. Falta canal de confirmação de identidade/entrega vinculado aos contatos. Ação: definir/integrar esse canal para recuperação segura, sem usar UUID/CPF públicos como prova de titularidade. Fechamento: titular retoma, terceiro com apenas UUID/CPF é negado. Recuperação entre sessões não foi comprovada nem declarada pronta.
- **PostgreSQL não homologado:** sem servidor disponível no ambiente. Grupo deve fornecer banco descartável; executar os mesmos fluxos/regressões, conferir DDL RCA/RCD/RCR/ACS, locks e rollback. H2 prova persistência relacional, sem garantir todas as particularidades do PostgreSQL. Nenhum banco compartilhado foi modificado.
- **Verificador oficial externo:** necessário somente se o grupo substituir a fonte interna escolhida. Fornecer serviço autorizado/contrato/evidências e implementar adaptador da SPI; validar sandbox e falha explícita. Não se alegou aprovação em Receita/Serasa.

### Como executar e testar

Com dependências disponíveis, comando do AGENTS.md: mvn spring-boot:test-run -pl ui-backend. Usar banco de teste isolado; profile local recebe CESBANK_DB_URL/USER/PASSWORD para PostgreSQL e não deve apontar a dados compartilhados em testes destrutivos. Para reprodução determinística integrada, executar CadastroCreditoPontaAPontaTest, que já configura Spring/H2/create-drop próprios. Frontend: npm start em ui-frontend/src/main/react; Vite4200/proxy8080. A validação visual desta sessão usou runner temporário fora do checkout/H2, demonstração e agendamentos de colegas desativados. Serviços temporários encerrados ao final, sem novo fixture de produção.

Interface: login → Abra sua conta → dados pessoais → endereço/contatos → qualificação/individual → documentos → termos/revisão. Guardar a sessão e URL de acompanhamento. Em sessão separada, administrador → Revisar cadastros → examinar anexo/fonte, registrar compatibilidade/restrições/justificativa → confirmar. Na sessão autora, aguardar CONTA_CONFIRMADA e escolher login/senha conforme F6. Entrar, conferir Contas. Empréstimo → simular → analisar → selecionar conta própria/aceitar → contratar → Meus contratos → simular e confirmar quitação. Novo cliente sem três meses elegíveis recebe recusa correta; positivo exige histórico real de QA, nunca renda/histórico inventados pelo navegador. Cobrança automática enquanto backend ativo; POST administrativo também disponível.

API: conservar cookie jar e token CSRF obtidos pelo cliente D5, renovando após login; não improvisar Basic nem desativar CSRF. Rotas abaixo relativas a /backend:

| Método/rota | Corpo/autoridade |
|---|---|
| GET cadastro/solicitacao-abertura-conta/inclusao e /informacoes | Público, referências e textos. |
| POST cadastro/solicitacao-abertura-conta/incluir | Envio completo de SolicitacaoAberturaContaRecurso.Envio, UUID, documentos Base64/aceites; exemplo executável envio() nos testes HTTP. |
| GET cadastro/solicitacao-abertura-conta/{UUID}/acompanhamento | Apenas sessão autora; UUID requisicao, não ID numérico. |
| GET cadastro/solicitacao-abertura-conta/revisao | ADMINISTRADOR, fila/anexos. |
| POST cadastro/solicitacao-abertura-conta/{ID}/revisar | ADMINISTRADOR; {"documentosCompativeis":true,"restricoes":[],"justificativa":"fonte e evidências examinadas"}; não aprovar sem revisão efetiva. |
| POST cadastro/solicitacao-abertura-conta/{UUID}/ativar-acesso | Sessão autora/conta confirmada; {"login":"cliente.exemplo","senha":"conforme política F6"}. Login3–50, minúsculo/início letra. |
| GET credito/proposta-credito/inclusao; POST /simular | Autenticado; {"valor":"1000.00","meses":12,"primeiroVencimento":"AAAA-MM-DD"}, respeitando carência. |
| POST credito/proposta-credito/{ID}/analisar; /contratar | Dados reais; contratação {"conta":"ID próprio","valorAceito":"1000.00"}. |
| GET credito/contrato-emprestimo/pesquisa; /{ID}/visualizacao | Contratos próprios, cronograma/histórico. |
| POST credito/contrato-emprestimo/{ID}/simular-quitacao; /quitar | Modalidade/valor conforme enum e recurso existentes. Quitar acrescenta comando UUID e valorEsperado retornado. Payloads completos nos testes HTTP. |
| POST credito/contrato-emprestimo/{ID}/cancelar | Proprietário, somente antes da ativação. |
| POST credito/contrato-emprestimo/processar-vencimentos | ADMINISTRADOR, serviço transacional real. |

Os novos testes HTTP contêm autenticação, renovação CSRF, payloads completos e asserções de banco; referência executável para reproduzir chamadas fora do navegador.

### Conformidade e simplicidade

D5/DDD/CQRS/SPI preservados, domínio sem Spring/JPA, ORM separado, componentes/estilos existentes, nenhuma biblioteca nova, mecanismo financeiro paralelo ou refatoração global. Template Method preservado. Ajustes F6/F2 essenciais ao fluxo do cliente novo, cobertos pela regressão completa e testes integrados. Não houve mudança de política financeira alheia.

A conformidade funcional é parcial pelas ressalvas acima; não se declara100%. Não foi refeita retroativamente toda a sequência formal para código existente: TDD parcial, testes/modelos complementados durante correção, sem inventar cronologia. Formatação restrita, sem formatador global ou cosmética em colegas. Históricos/relatórios alheios e stage preservados. Este relatório foi reutilizado, com ponte nas validações/pendências próprias, evitando conclusão duplicada.

### Inventário completo desta execução

Caminhos relativos à raiz cesbank. M=alterado; A=criado. Classificação funcional, sem inferir autoria apenas pelo Git. Base inicial limpa.

| Grupo | Estado | Arquivo | Motivo/relação com F5/F9 |
|---|---|---|---|
| Próprio (I2) | M | `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/cadastro/solicitacaoaberturaconta/SolicitacaoAberturaContaAplicacaoServico.java` | Persistir espera/concluir revisão, preservando fontes síncronas. |
| Próprio (I2) | A | `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/cadastro/solicitacaoaberturaconta/spi/IAcessoCadastro.java` | Porta para provisionar acesso na fonte F6. |
| Próprio (I2) | A | `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/cadastro/solicitacaoaberturaconta/spi/IRevisaoCadastro.java` | Porta de fila/evidências, sem JPA no domínio. |
| Próprio (I2) | M | `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/credito/contratoemprestimo/ContratoEmprestimoAplicacaoServico.java` | Bloquear/reler contrato antes da liberação. |
| Próprio (I2) | M | `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/credito/propostacredito/PropostaCreditoAplicacaoServico.java` | Rejeitar reanálise antes de duplicar contrato. |
| Próprio (I2) | M | `aplicacao/src/test/java/br/com/cesbank/cesbank/aplicacao/credito/contratoemprestimo/ContratoEmprestimoAplicacaoServicoTest.java` | Stubs da releitura sem remover asserções. |
| Próprio (I2) | M | `docs/cadastro/funcionalidades/F005.md` | Especificar abertura pública, revisão e ativação. |
| Próprio (I2) | M | `docs/cadastro/integracao-integrante2.md` | Conclusão atual, evidências/inventário sem apagar histórico. |
| Próprio (I2) | M | `docs/cadastro/pendencias-integracao-integrante2.md` | P01–P07/I1-INT atualizados com comprovação. |
| Próprio (I2) | M | `docs/cadastro/projeto.cml` | Modelar espera e fronteira de acesso; validado. |
| Próprio (I2) | M | `docs/cadastro/projeto.dbml` | Mapear novas tabelas de evidência/vínculo. |
| Próprio (I2) | M | `docs/cadastro/validacao-F005.md` | Ponte para evidências atuais/RN11 parcial. |
| Próprio (I2) | M | `docs/credito/funcionalidades/F009.md` | Documentar fonte, identidade, lock e data. |
| Próprio (I2) | M | `docs/credito/politica-academica-proposta.md` | Registrar decisões delegadas/limite de conjuntas. |
| Próprio (I2) | M | `docs/credito/validacao-F009.md` | Ponte para fluxo real/limites ambientais. |
| Próprio (I2) | M | `dominio-cadastro/src/main/java/br/com/cesbank/cesbank/dominio/cadastro/cliente/ClienteServico.java` | Inclusão pública sem leitura/alteração anônima. |
| Próprio (I2) | A | `dominio-cadastro/src/main/java/br/com/cesbank/cesbank/dominio/cadastro/cliente/spi/IVinculoAcessoCadastro.java` | Consulta canônica para operações/crédito. |
| Próprio (I2) | A | `dominio-cadastro/src/main/java/br/com/cesbank/cesbank/dominio/cadastro/solicitacaoaberturaconta/AutorizacoesAberturaConta.java` | Revisar exclusivo de administrador, aditivo. |
| Próprio (I2) | M | `dominio-cadastro/src/main/java/br/com/cesbank/cesbank/dominio/cadastro/solicitacaoaberturaconta/SolicitacaoAberturaContaServico.java` | Permissões de envio/revisão e anonimato D5. |
| Próprio (I2) | M | `dominio-cadastro/src/main/java/br/com/cesbank/cesbank/dominio/cadastro/solicitacaoaberturaconta/spi/IValidacaoCadastral.java` | Default aditivo para aguardar revisão. |
| Próprio (I2) | A | `dominio-cadastro/src/test/java/br/com/cesbank/cesbank/dominio/cadastro/solicitacaoaberturaconta/AcessoAberturaStepDefinitions.java` | Automatizar BDD de anonimato/permissões. |
| Próprio (I2) | M | `dominio-cadastro/src/test/resources/features/solicitacao-abertura-conta.feature` | BDD de envio público sem acesso a terceiros. |
| Colega (I6) | M | `dominio-identidadeacesso/src/main/java/br/com/cesbank/cesbank/dominio/identidadeacesso/dadoscliente/Credencial.java` | PBKDF2/salt, mantendo resumos/histórico legados e OTP. |
| Colega (I6) | M | `dominio-identidadeacesso/src/main/java/br/com/cesbank/cesbank/dominio/identidadeacesso/dadoscliente/DadosCliente.java` | Reutilizar política de senha F6 no provisionamento. |
| Colega (I6) | A | `dominio-identidadeacesso/src/test/java/br/com/cesbank/cesbank/dominio/identidadeacesso/dadoscliente/CredencialCompatibilidadeTest.java` | PBKDF2/salt e histórico legado. |
| Próprio (I2) | A | `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cadastro/cliente/AcessoCadastroAdaptador.java` | Criar agregado F6/vínculo único atomicamente. |
| Próprio (I2) | A | `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cadastro/cliente/AcessoCadastroJpa.java` | Mapear login→cadastro único, sem segunda senha. |
| Próprio (I2) | M | `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cadastro/solicitacaoaberturaconta/ISolicitacaoAberturaContaRepositorioJpa.java` | Carregar coleções para acompanhamento GET. |
| Próprio (I2) | A | `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cadastro/solicitacaoaberturaconta/RevisaoCadastroJpa.java` | Persistir evidência/hashes/restrições por solicitação. |
| Próprio (I2) | A | `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cadastro/solicitacaoaberturaconta/ValidacaoCadastralInterna.java` | Fonte interna real, espera/fila/evidência. |
| Próprio (I2) | M | `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/credito/contratoemprestimo/ContratoEmprestimoRepositorio.java` | Refresh após lock, sem versão concorrente obsoleta. |
| Próprio (I2) | M | `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/credito/propostacredito/DadosAnaliseCreditoAdaptador.java` | Cadastro por vínculo confiável, legado preservado. |
| Colega (I6) | M | `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/identidadeacesso/dadoscliente/DadosClienteJpa.java` | Histórico/auditoria carregados para autenticação/consulta reais. |
| Colega (I1/F2) | M | `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/contabancaria/ClienteOperacoesSessaoConsulta.java` | ID cadastral para novo acesso; legado/composições preservados. |
| Colega (I1/F2) | M | `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/contabancaria/ContaBancariaRepositorio.java` | Flush antes de refresh preserva lançamentos da mesma transação; essencial à cobrança/quitação. |
| Próprio (I2) | M | `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/cadastro/solicitacaoaberturaconta/CadastroErroManipulador.java` | Abranger revisão e registrar erro interno. |
| Próprio (I2) | A | `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/cadastro/solicitacaoaberturaconta/RevisaoCadastroControlador.java` | Revisar/analisar/acompanhar/ativar com permissões. |
| Próprio (I2) | M | `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/cadastro/solicitacaoaberturaconta/SolicitacaoAberturaContaControlador.java` | Autoria de sessão/precisão temporal no replay. |
| Próprio (I2) | M | `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/credito/contratoemprestimo/ContratoEmprestimoErroManipulador.java` | Log da causa técnica para diagnóstico financeiro. |
| Colega (I6) | M | `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/identidadeacesso/dadoscliente/DadosClienteControlador.java` | Titularidade nas rotas legadas ao habilitar clientes novos. |
| Compartilhado | A | `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/seguranca/AutenticacaoCadastroProvedor.java` | Autenticar pela credencial F6 e delegar usuários anteriores. |
| Compartilhado | M | `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/seguranca/SegurancaConfiguracao.java` | Apenas rotas públicas exatas F5; autenticação/CSRF preservados. |
| Próprio (I2) | A | `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/cadastro/solicitacaoaberturaconta/AberturaContaIntegracaoHttpTest.java` | HTTP/CSRF/H2, limites, replay e rollback. |
| Próprio (I2) | A | `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/cadastro/solicitacaoaberturaconta/CadastroCreditoPontaAPontaTest.java` | Fonte→acesso→conta→crédito→cobrança/quitação, rejeições e concorrência reais. |
| Compartilhado | M | `ui-frontend/src/main/react/src/app/App.test.tsx` | Cobertura do menu condicionado por permissões. |
| Compartilhado | M | `ui-frontend/src/main/react/src/app/App.tsx` | Menu conecta F5/revisão/F9. |
| Próprio (I2) | M | `ui-frontend/src/main/react/src/app/cadastro/aberturaconta/AberturaConta.tsx` | Navegar ao acompanhamento sem repetir envio. |
| Próprio (I2) | A | `ui-frontend/src/main/react/src/app/cadastro/aberturaconta/AcompanhamentoAberturaConta.test.tsx` | Leitura da URL sem reenviar documentos. |
| Próprio (I2) | A | `ui-frontend/src/main/react/src/app/cadastro/aberturaconta/AcompanhamentoAberturaConta.tsx` | Carregar resultado na recarga da rota. |
| Próprio (I2) | A | `ui-frontend/src/main/react/src/app/cadastro/aberturaconta/ResultadoAberturaConta.test.tsx` | Pendência/polling/ativação condicionada. |
| Próprio (I2) | M | `ui-frontend/src/main/react/src/app/cadastro/aberturaconta/ResultadoAberturaConta.tsx` | Polling/ativação reais, estados e senha limpa. |
| Próprio (I2) | A | `ui-frontend/src/main/react/src/app/cadastro/aberturaconta/RevisaoCadastro.test.tsx` | Fila/revisão com justificativa/compatibilidade explícitas. |
| Próprio (I2) | A | `ui-frontend/src/main/react/src/app/cadastro/aberturaconta/RevisaoCadastro.tsx` | Tela real de anexos/restrições/revisão. |
| Próprio (I2) | M | `ui-frontend/src/main/react/src/app/cadastro/aberturaconta/abertura-conta.module.css` | Textarea e pendência neutra no estilo existente. |
| Próprio (I2) | M | `ui-frontend/src/main/react/src/app/credito/emprestimo/ResultadoAnaliseCredito.tsx` | Texto terminal sem cancelamento indisponível. |
| Próprio (I2) | M | `ui-frontend/src/main/react/src/app/credito/emprestimo/SimulacaoEmprestimo.test.tsx` | Virada UTC/carência em fuso de negócio. |
| Próprio (I2) | M | `ui-frontend/src/main/react/src/app/credito/emprestimo/SimulacaoEmprestimo.tsx` | Usar data mínima no fuso de negócio. |
| Próprio (I2) | M | `ui-frontend/src/main/react/src/app/credito/emprestimo/emprestimo.api.ts` | Calcular data mínima America/Sao_Paulo. |
| Compartilhado | M | `ui-frontend/src/main/react/src/app/rotas.tsx` | Revisão protegida e acompanhamento da sessão autora. |

Total: 59 caminhos. Regressões/impactos de arquivos alheios descritos acima. Relatórios alheios intactos; nenhuma mudança preexistente atribuída a esta execução.

Auditoria final: git diff --check aprovado após adequar apenas as quebras de linha das regras CSS alteradas; git diff --cached --exit-code confirmou stage vazio; HEAD permanece 5bac93e. Conferidos status, diff/numstat e inventário de 59 caminhos (40 existentes alterados, 19 novos). Conteúdo histórico dos relatórios próprios preservado por acréscimo (conferência normalizando CRLF/LF do Git); relatórios de colegas não estão no diff. Serviços temporários Vite/backend encerrados.


## Publicação solicitada em 09/12/2026

Após solicitação explícita de push, a entrega de 59 caminhos foi registrada em 11a4f69. O remoto avançara 11 commits até 9b2c51b; incorporado por merge 1d8295b, sem conflitos e sem reescrita de histórico. Preservadas as novas integrações de cartões, boletos, limites/segundo fator e demais alterações do grupo. Inspecionadas as combinações em segurança/menu/rotas e o novo provedor de abertura F2. Esta publicação não atribui os commits recebidos ao integrante 2.

Regressão repetida sobre a versão combinada: **699 testes Java em 109 suítes, zero falhas/erros/ignorados**, package dos 17 projetos aprovado; **102 testes React em 27 arquivos**, TypeScript e Vite aprovados. Mesmos comandos da seção anterior, logs externos entrega-i2-pos-merge-java.log, entrega-i2-pos-merge-front.log e entrega-i2-pos-merge-build.log em ../tmp/. Sem nova rodada visual ou PostgreSQL nesta publicação; as evidências visuais anteriores permanecem limitadas à base indicada. As ressalvas de RN11 e recuperação entre sessões continuam válidas. O fluxo F5/F9 de HTTP/H2 passou também com a nova inicialização de limites F7 recebida.

A anotação anterior de “nenhum commit” descreve o estado antes do pedido de publicação e foi substituída pela autorização explícita atual. Este adendo altera somente este relatório próprio; não modifica os relatórios dos colegas.


## Conclusão da cotitularidade F005 — 09/12/2026, base ee7994e

Esta seção substitui a situação anterior de RN11/P02/I1-INT-009. A árvore estava limpa na base ee7994e. O usuário autorizou implementar a pendência da F005 preservando os fluxos, aprovou expressamente a política abaixo e autorizou commit, push e merge após comprovar o funcionamento. As alterações se limitam à abertura conjunta e às integrações necessárias de titularidade e débito; os relatórios anteriores foram preservados.

### Política aprovada e resultado

Todos os titulares têm cadastro aprovado e aceitam a abertura autenticados. O solicitante indica os CPFs dos demais titulares; não pode repetir CPF nem incluir a si próprio como cotitular adicional. O solicitante novo passa pelas mesmas cinco etapas, anexos, revisão administrativa, decisão e ativação de acesso. Para a conjunta, APROVADA significa aguardar os aceites; permite ativar o acesso pela sessão autora, mas não representa uma conta criada. O último aceite, sob bloqueio da solicitação, cria uma única conta com saldo zero e os quatro limites da qualificação do solicitante. Os aceites persistem CPF, cliente canônico, login, instante e versões dos termos. As demais regras RN001–RN010/RN012 e o caminho individual são preservados.

Conta conjunta solidária: qualquer titular pode movimentar. Conta conjunta simples: cada débito exige aprovação autenticada de todos os titulares para aquela operação e aquele valor. A titularidade é um conjunto canônico, persistido junto do subtipo; consultas, seleção de conta, Pix, transferências, boletos, extratos, crédito, cartões e investimentos consomem esse vínculo, preservando as regras dos respectivos domínios. O retrato histórico de comprovantes continua independente do nome atual do titular.

O guardião de débito é aplicado no próprio agregado ContaBancaria: a assinatura antiga debitar(valor) não permite débito de conta simples. Os caminhos financeiros fornecem referências de negócio e recebem o guardião pelo repositório. Para comandos HTTP, uma UUID v4, o hash do método/caminho/corpo exatos, o solicitante e o valor impedem reaproveitar aprovações em outra operação. Alteração de corpo ou valor é recusada. O consumo é único e pertence à mesma transação do saldo e dos lançamentos; rollback desfaz também o consumo. Idempotência financeira preexistente continua evitando efeitos repetidos.

A intenção de débito é registrada em transação independente, sem confirmar dinheiro, para continuar consultável após o rollback causado pela falta de aceites. ADC_CONTA é referência histórica textual, validada a partir da conta carregada, sem FK física: uma FK nesse registro independente poderia bloquear sob o lock da transação de saldo suspensa. A conta não oferece exclusão pública. Assinaturas e titulares da aprovação têm tabelas filhas com FK. Rotinas usam referência estável e geram nova aprovação se o valor devido mudar; nenhuma autorização de valor antigo permite cobrar valor diferente. A F004 não consome tentativa técnica por falta de aceites; a cobrança F009 não deixa uma conjunta pendente interromper as outras contas.

### Interface e API

- Na etapa Qualificação e conta, escolher individual, conjunta simples ou conjunta solidária. Para conjunta, informar os CPFs distintos dos outros clientes já aprovados.
- Após revisão e aprovação, criar o acesso, entrar e abrir Conta → Contas conjuntas. Cada titular lê os termos e confirma seu próprio aceite. Um terceiro não vê nem assina a solicitação. O último aceite cria conta/limites automaticamente.
- Todos os titulares encontram a mesma conta em Contas e nas seleções dos fluxos consumidores. A tela de cotitularidade mostra agência/número e valores monetários formatados.
- Na simples, um débito retorna HTTP 428 sem efeito financeiro até todos aprovarem em Contas conjuntas. O solicitante retoma o pedido exato pela ação Retomar operação aprovada. O corpo e o identificador ficam em sessionStorage da sessão solicitante, sem armazenar credenciais ou cabeçalhos de autenticação; são removidos após sucesso ou saída. Isso não oferece retomada do comando em outro dispositivo ou após sair; nesse caso é necessária uma nova operação e novos aceites. Na solidária, os fluxos financeiros habituais funcionam diretamente.
- GET /backend/cadastro/conta-conjunta/pesquisa: convites e aprovações apenas do titular autenticado. POST /backend/cadastro/conta-conjunta/{id}/aceitar: dois consentimentos e versões, identidade determinada pelo servidor. POST /backend/cadastro/conta-conjunta/debito/{id}/aprovar: aprovação pelo titular autenticado. CSRF e autenticação existentes foram mantidos. Usuários legados sem cadastro não recebem convites alheios.
- A fila de aprovação das rotinas é durável. Uma nova execução usa a mesma referência e consome a aprovação quando completa; sem aceites não confirma débito nem pagamento. Prazos e regras de negócio das funcionalidades consumidoras continuam válidos; não se promete executar agendamento depois de seu prazo original.

### Evidências funcionais

ContaConjuntaPontaAPontaTest usa servidor HTTP, sessões/cookies/CSRF separados, revisão interna, credenciais, conta, limites e banco H2 reais. Só a geografia externa é simulada. Comprova individual, simples e solidária; nenhuma conta antes dos aceites; repetição e concorrência no último aceite; os dois titulares consultando a mesma conta; terceiro negado; débito sem aprovações e com apenas uma sem efeito; pedido alterado recusado; execução após todos aprovarem; reenvio sem duplicação; consulta de transferência pelo cotitular; débito automático; rollback após consumir aceites; consumo financeiro concorrente; movimentação da solidária pelo outro titular.

No navegador, sem interceptar respostas, foram observados login como ana.qa, primeiro aceite mantendo espera, login como bia.qa, segundo aceite criando a conta, consulta da mesma conta pelos dois e débito automático de QA de R$ 10,00. O saldo fictício permaneceu R$ 100,00 com um aceite e só passou a R$ 90,00 depois do segundo; persistiu após recarregar. Console sem erros nessa rodada. O servidor e a carga de QA ficam fora do checkout, com H2 descartável e dados explicitamente fictícios; não são recursos de produção. A apresentação final da conta usa agência/número, não o identificador do banco.

CotitularidadeTest e AprovacaoDebitoConjuntoTest cobrem pertencimento, bloqueio de débito simples pelo método legado, isolamento de terceiro, consentimento de todos e uso único. Cucumber acrescenta a RN011 de aceites. Os testes React cobrem consentimento obrigatório e retomada com corpo/UUID preservados, negada após trocar a identidade. O teste de cobrança primeiro falhou por interromper as outras contas e, após a correção, integra a regressão final.

Os testes antigos que tratavam conjunta como integração ausente foram atualizados para a política aprovada: agora verificam persistência de ambos os subtipos e dos dois titulares, mantendo a rejeição de pedido sem cotitulares e a verificação de rollback. A falha HTTP de abertura é induzida explicitamente no provedor financeiro, preservando suas asserções de rollback; não usa mais a indisponibilidade removida como fixture. Os mocks de titularidade de agendamentos/crédito foram adaptados ao novo contrato de conjunto de titulares, mantendo suas asserções de isolamento, atividade e saldo. Nenhum teste foi removido ou ignorado.

### Limites da conclusão

RN11/P02 está implementada conforme a política acadêmica aprovada e validada nos níveis indicados. Isso não afirma homologação bancária nem certificação de ausência de defeitos. PostgreSQL não estava instalado/disponível neste ambiente: a validação relacional desta execução é H2, incluindo locks, concorrência e rollback. A validação documental permanece a revisão interna auditada já aprovada, sem alegar serviço oficial externo. A recuperação do cadastro inicial após perder a sessão autora permanece fora desta correção; seu limite anterior continua válido. Não se refez retroativamente toda a sequência TDD do código existente. Foram seguidas as skills locais aplicáveis, com novos testes de domínio escritos antes das classes e teste vermelho da cobrança; não se declara TDD integral.


### Resultado final das verificações automatizadas

Regressão completa: **722 testes Java em 112 suítes, zero falhas, erros ou ignorados**, e package dos 17 projetos aprovado. **106 testes React em 29 arquivos**, TypeScript e Vite aprovados. CML de cadastro e operações bancárias: `has been validated without errors`. DBML conferido contra os mapeamentos JPA; sem alegação de validador automático de DBML. `git diff --check` aprovado. A regressão completa final inclui os campos de erro HTTP 428 do Anexo A e a consulta GET dos limites pelos dois titulares.

Comandos na raiz: JDK25, `mvn -o -B -pl '!ui-frontend' package '-DargLine=-javaagent:C:/Users/andre/.m2/repository/org/mockito/mockito-core/5.23.0/mockito-core-5.23.0.jar'`. No frontend: `node node_modules/vitest/vitest.mjs run`, `node node_modules/typescript/bin/tsc -b`, `node node_modules/vite/bin/vite.js build`. Para a integração isolada, acrescentar `-Dtest=ContaConjuntaPontaAPontaTest -Dsurefire.failIfNoSpecifiedTests=false`. Validação CML conforme a skill local.

Evidências locais fora do checkout: `../tmp/f005-regressao-entrega.log`, `f005-final-front.log`, `f005-final-build.log`, `f005-cml-cadastro2.log`, `f005-final-cml.log` e `f005-payload-final.log`. A consulta GET de limites do segundo titular também foi acrescentada ao teste integrado; sua falha lazy foi corrigida por consulta de pertencimento escalar, sem depender de coleção fora da transação. A tentativa de package com o cache alternativo tmp/m2 não encontrou o plugin de jar em modo offline; reutilizado o cache padrão já completo, sem baixar dependências. As falhas reais de carregamento lazy, compatibilidade dos mocks e consistência do nome do titular foram corrigidas e suas suítes passaram. A UI foi conferida contra backend e H2, sem mocks de resposta: abertura com dois aceites, débito simples aguardando ambos, saldo de 100 para 90 após autorização e consulta dos quatro limites pelo segundo titular. A consulta visual final dos limites passou após a correção escalar, sem erros no console. Não houve homologação PostgreSQL nem teste visual de cada tela de todos os colegas.

### Inventário desta correção

Todos os arquivos abaixo pertencem à correção autorizada. Arquivos de colegas foram ajustados somente para usar a titularidade compartilhada ou o guardião de débito, com regressão integral; handlers apenas dão prioridade à resposta 428 específica. Não houve refatoração global, exclusão de testes ou alteração dos cálculos de juros/limites.

| Arquivo | Responsabilidade e motivo |
|---|---|
| `README.md` | Compartilhado: roteiro da abertura conjunta. |
| `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/cadastro/solicitacaoaberturaconta/SolicitacaoAberturaContaAplicacaoServico.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/cadastro/solicitacaoaberturaconta/spi/IAberturaContaIntegracao.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/cadastro/solicitacaoaberturaconta/spi/IAprovacoesConjuntas.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/credito/contratoemprestimo/CobrancaParcelasServico.java` | I2/F009: espera por aceites sem interromper outras cobranças. |
| `aplicacao/src/test/java/br/com/cesbank/cesbank/aplicacao/credito/contratoemprestimo/CobrancaParcelasServicoTest.java` | I2/F009: espera por aceites sem interromper outras cobranças. |
| `docs/cadastro/funcionalidades/F005.md` | Documentação: política, modelos, estado de RN11/P02 e evidências. |
| `docs/cadastro/integracao-integrante2.md` | Documentação: política, modelos, estado de RN11/P02 e evidências. |
| `docs/cadastro/pendencias-integracao-integrante2.md` | Documentação: política, modelos, estado de RN11/P02 e evidências. |
| `docs/cadastro/projeto.cml` | Documentação: política, modelos, estado de RN11/P02 e evidências. |
| `docs/cadastro/projeto.dbml` | Documentação: política, modelos, estado de RN11/P02 e evidências. |
| `docs/cadastro/validacao-F005.md` | Documentação: política, modelos, estado de RN11/P02 e evidências. |
| `docs/operacoesbancarias/projeto.cml` | Documentação: política, modelos, estado de RN11/P02 e evidências. |
| `docs/operacoesbancarias/projeto.dbml` | Documentação: política, modelos, estado de RN11/P02 e evidências. |
| `docs/pendencias-integracao-grupo.md` | Documentação: política, modelos, estado de RN11/P02 e evidências. |
| `dominio-cadastro/src/main/java/br/com/cesbank/cesbank/dominio/cadastro/solicitacaoaberturaconta/AceiteCotitular.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `dominio-cadastro/src/main/java/br/com/cesbank/cesbank/dominio/cadastro/solicitacaoaberturaconta/SolicitacaoAberturaConta.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `dominio-cadastro/src/main/java/br/com/cesbank/cesbank/dominio/cadastro/solicitacaoaberturaconta/spi/ISolicitacaoAberturaContaRepositorio.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `dominio-cadastro/src/test/java/br/com/cesbank/cesbank/dominio/cadastro/solicitacaoaberturaconta/SolicitacaoAberturaContaStepDefinitions.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `dominio-cadastro/src/test/resources/features/solicitacao-abertura-conta.feature` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `dominio-investimentos/src/main/java/br/com/cesbank/cesbank/dominio/investimentos/aplicacao/AplicacaoServico.java` | Integração F013: titularidade e referência de débito protegido. |
| `dominio-investimentos/src/main/java/br/com/cesbank/cesbank/dominio/investimentos/caixinha/CaixinhaServico.java` | Integração F013: titularidade e referência de débito protegido. |
| `dominio-operacoesbancarias/src/main/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/contabancaria/AprovacaoDebitoConjunto.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `dominio-operacoesbancarias/src/main/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/contabancaria/AprovacaoDebitoIdentificador.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `dominio-operacoesbancarias/src/main/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/contabancaria/ContaBancaria.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `dominio-operacoesbancarias/src/main/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/contabancaria/ContaBancariaServico.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `dominio-operacoesbancarias/src/main/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/contabancaria/DebitoConjuntoPendenteExcecao.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `dominio-operacoesbancarias/src/main/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/contabancaria/SubtipoConta.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `dominio-operacoesbancarias/src/main/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/contabancaria/TitularConta.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `dominio-operacoesbancarias/src/main/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/contabancaria/spi/IAutorizacaoDebitoConjunto.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `dominio-operacoesbancarias/src/main/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/contabancaria/spi/IContextoDebitoConjunto.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `dominio-operacoesbancarias/src/main/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/lancamentoconta/LancamentoContaServico.java` | Integração F002/F003/F009: titularidade, referência de débito e histórico. |
| `dominio-operacoesbancarias/src/main/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/limitesconta/LimitesContaServico.java` | Integração F007: consulta/autorização pelos cotitulares, tetos preservados. |
| `dominio-operacoesbancarias/src/main/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/limitesconta/spi/ILimitesContaRepositorio.java` | Integração F007: consulta/autorização pelos cotitulares, tetos preservados. |
| `dominio-operacoesbancarias/src/main/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/transferencia/TransferenciaServico.java` | Integração F002/F003/F009: titularidade, referência de débito e histórico. |
| `dominio-operacoesbancarias/src/test/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/contabancaria/AprovacaoDebitoConjuntoTest.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `dominio-operacoesbancarias/src/test/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/contabancaria/CotitularidadeTest.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/agendamento/AgendamentoIntegracaoConfiguracao.java` | Integração F004: conta própria por conjunto de titulares; espera não consome tentativa técnica. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cadastro/solicitacaoaberturaconta/ISolicitacaoAberturaContaRepositorioJpa.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cadastro/solicitacaoaberturaconta/ReferenciasCadastraisAdaptador.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cadastro/solicitacaoaberturaconta/SolicitacaoAberturaContaJpa.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cadastro/solicitacaoaberturaconta/SolicitacaoAberturaContaRepositorio.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/cartaocredito/ICartaoCreditoRepositorioJpa.java` | Integração F010/F011: seleção de conta e perfil do titular que solicitou. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/cartaocredito/PerfilCartaoConsulta.java` | Integração F010/F011: seleção de conta e perfil do titular que solicitou. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/contestacoes/contestacao/ContaContestadaAdaptador.java` | Integração F012: preservar cotitularidade/guardião ao copiar saldo bloqueado. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/credito/propostacredito/IHistoricoMovimentacaoCreditoJpa.java` | Integração F009: titularidade compartilhada nos dados da análise. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/DocumentoIntegracaoConfiguracao.java` | Integração F014: consulta do extrato e comprovante pelos titulares. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/IDocumentoLancamentoLeituraJpa.java` | Integração F014: consulta do extrato e comprovante pelos titulares. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/contabancaria/AberturaContaAdaptador.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/contabancaria/AprovacaoDebitoConjuntoJpa.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/contabancaria/AutorizacaoDebitoConjuntoAdaptador.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/contabancaria/ContaBancariaJpa.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/contabancaria/ContaBancariaRepositorio.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/contabancaria/ContaChavesPixAdaptador.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/contabancaria/IAprovacaoDebitoConjuntoRepositorioJpa.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/contabancaria/IContaBancariaRepositorioJpa.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/lancamentoconta/OperacoesContaAdaptador.java` | Integração F002/F003/F009: titularidade, referência de débito e histórico. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/lancamentoconta/OperacoesContaBoletoAdaptador.java` | Integração F002/F003/F009: titularidade, referência de débito e histórico. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/limitesconta/LimitesContaRepositorio.java` | Integração F007: consulta/autorização pelos cotitulares, tetos preservados. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/transferencia/ITransferenciaRepositorioJpa.java` | Integração F002/F003/F009: titularidade, referência de débito e histórico. |
| `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/agendamento/AgendamentoIntegracaoTest.java` | Integração F004: conta própria por conjunto de titulares; espera não consome tentativa técnica. |
| `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/cadastro/solicitacaoaberturaconta/ReferenciasCadastraisAdaptadorTest.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/credito/contratoemprestimo/CreditoIntegracaoTest.java` | Integração F009: titularidade compartilhada nos dados da análise. |
| `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/contabancaria/AberturaContaAdaptadorTest.java` | F002/compartilhado: subtipo, titulares, aprovações e consistência do débito. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/AgendamentoErroManipulador.java` | Compartilhado: preservar erro específico da aprovação conjunta. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/ExecutorAgendamentos.java` | Integração F004: conta própria por conjunto de titulares; espera não consome tentativa técnica. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/cadastro/solicitacaoaberturaconta/CadastroErroManipulador.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/cadastro/solicitacaoaberturaconta/CotitularidadeControlador.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/cadastro/solicitacaoaberturaconta/DebitoConjuntoErroManipulador.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/cadastro/solicitacaoaberturaconta/RevisaoCadastroControlador.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/cadastro/solicitacaoaberturaconta/SolicitacaoAberturaContaRecurso.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/chavespix/vinculochavepix/VinculoChavePixErroManipulador.java` | Compartilhado: preservar erro específico da aprovação conjunta. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/credito/contratoemprestimo/ContratoEmprestimoErroManipulador.java` | Compartilhado: preservar erro específico da aprovação conjunta. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/credito/propostacredito/PropostaCreditoErroManipulador.java` | Compartilhado: preservar erro específico da aprovação conjunta. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/documentacaobancaria/solicitacaoemissao/DocumentoErroManipulador.java` | Compartilhado: preservar erro específico da aprovação conjunta. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/favoritos/favorito/FavoritoErroManipulador.java` | Compartilhado: preservar erro específico da aprovação conjunta. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/investimentos/aplicacao/InvestimentoErroManipulador.java` | Compartilhado: preservar erro específico da aprovação conjunta. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/operacoesbancarias/transferencia/TransferenciaErroManipulador.java` | Compartilhado: preservar erro específico da aprovação conjunta. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/seguranca/ContextoDebitoConjunto.java` | Compartilhado: contexto da operação, navegação ou retomada segura; testes correspondentes. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/seguranca/CorpoOperacaoConjuntaFiltro.java` | Compartilhado: contexto da operação, navegação ou retomada segura; testes correspondentes. |
| `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/cadastro/solicitacaoaberturaconta/AberturaContaIntegracaoHttpTest.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/cadastro/solicitacaoaberturaconta/ContaConjuntaPontaAPontaTest.java` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `ui-frontend/src/main/react/src/app/App.tsx` | Compartilhado: contexto da operação, navegação ou retomada segura; testes correspondentes. |
| `ui-frontend/src/main/react/src/app/cadastro/aberturaconta/AberturaConta.tsx` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `ui-frontend/src/main/react/src/app/cadastro/aberturaconta/ContasConjuntas.test.tsx` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `ui-frontend/src/main/react/src/app/cadastro/aberturaconta/ContasConjuntas.tsx` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `ui-frontend/src/main/react/src/app/cadastro/aberturaconta/ResultadoAberturaConta.tsx` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `ui-frontend/src/main/react/src/app/cadastro/aberturaconta/abertura-conta.api.ts` | I2/F005: dados, aceites, persistência, API, interface ou testes da abertura. |
| `ui-frontend/src/main/react/src/app/rotas.tsx` | Compartilhado: contexto da operação, navegação ou retomada segura; testes correspondentes. |
| `ui-frontend/src/main/react/src/d5/api.ts` | Compartilhado: contexto da operação, navegação ou retomada segura; testes correspondentes. |
| `ui-frontend/src/main/react/src/d5/operacao-conjunta.test.ts` | Compartilhado: contexto da operação, navegação ou retomada segura; testes correspondentes. |
| `dominio-operacoesbancarias/src/main/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/pagamentoboleto/PagamentoBoletoServico.java` | Integração F003: pertencimento por cotitularidade também no provedor padrão de domínio. |

### Integração final com o remoto

Após o commit da F005 `e5149d5`, origin/main avançou para `8402492` (modelos de caixinhas e provedores Pix). Merge `3cb2a28` realizado sem conflitos, preservando os dois trabalhos. Regressão completa repetida sobre o resultado combinado: **726 testes Java em 114 suítes, sem falhas, erros ou ignorados**, package dos 17 projetos aprovado (`../tmp/f005-pos-merge.log`). O frontend não mudou com esse merge; permanecem válidos os 106 testes e build da mesma versão.
