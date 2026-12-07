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
