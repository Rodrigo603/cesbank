# F005 — Implementação, validação e limites

## Escopo entregue

Cadastro inicial, validação dos dados e anexos, consentimentos, decisão auditável e pedido de criação de conta com limites iniciais. A aplicação chama uma interface; não implementa conta bancária, saldo, lançamentos, manutenção cadastral F6 ou alteração de limites F7.

O PDF do integrante 2 é a fonte dos requisitos. O mapa `docs/contexto-cesbank.md` identifica os responsáveis: integrante 1 (F2/F13), integrante 2 (F5/F9), integrante 3 (F3/F10), integrante 4 (F11/F12), integrante 5 (F4/F8/F14) e integrante 6 (F1/F6/F7). Prints de encerramento de conta e administração geral não ampliam F5.

## Requisitos e testes

Os nomes abaixo correspondem a testes executáveis, não a testes de documentação.

| Regra | Implementação | Evidência automatizada |
|---|---|---|
| RN001 — CPF obrigatório e verificadores | `cliente/Cpf` | `ClienteTest`: CPF válido, verificador incorreto e sequência repetida; BDD “Recusar CPF com dígitos incorretos” |
| RN002 — CPF único | `ClienteServico`, `IClienteRepositorio` e restrição única `CLI_CPF` | `SolicitacaoAberturaContaTest.cpfUnicoAntesDePersistir`; BDD de cliente duplicado; `ClienteRepositorioTest` verifica a restrição real do banco |
| RN003 — 18 anos completos | Construtor de `Cliente`, com data do cadastro explícita | `SolicitacaoAberturaContaTest.exigeDezoitoAnosCompletos`, incluindo a véspera e o aniversário; BDD correspondente |
| RN004 — Nome civil/social | Construtor e `Cliente.nomeExibido` | `preservaNomeCivilEExibeSocial`; BDD com Maria Silva/Lua Silva |
| RN005 — Endereço | `Endereco` valida formato/UF; análise consulta correspondência CEP/IBGE | `rejeitaUfECodigosMalformados`; BDD de endereço incompatível; frontend avança com Rua sem IBGE; HTTP confere código vindo da referência e rua preservada |
| RN006 — Contatos | `Contato` e construtor de `Cliente` | `rejeitaDoisPrincipais`, `copiaContatosProtegeInvariantes`; BDD de dois telefones principais; frontend confere contagens independentes e preservação dos valores após remoção e nova inclusão |
| RN007 — Documentos | `DocumentoCadastral` e `SolicitacaoAberturaContaServico.analisar` | Teste de anexo vazio; BDD de documento vencido e incompatível, verificando chamada externa com anexo e CPF cadastral; frontend envia RG e CNH com o CPF inicial ou corrigido; persistência recupera anexos após limpar o contexto JPA |
| RN008 — Qualificação | `RendaInformada`, `QualificacaoCliente`, consulta à tabela de ocupações | BDD de ocupação inválida e renda de 3000,00; a SPI fornece código e descrição da ocupação |
| RN009 — Consentimentos | `AceiteTermos`, DTO de envio e análise das versões vigentes | BDD de versão desatualizada; formulário exige os dois aceites; servidor determina horário e origem |
| RN010 — Decisão e recusa terminal | `DecisaoCadastro`, `SolicitacaoAberturaConta.decidir` | `rejeicaoImpedeReabrir`, `naoPermiteForjarSolicitacaoAprovadaSemDecisao`; BDD de restrição/recusa; aplicação não chama abertura quando recusada |
| RN011 — Solicitar criação após aprovação | `SolicitacaoAberturaContaAplicacaoServico` → `IAberturaContaIntegracao` | Teste de aplicação captura cliente, referência idempotente, tipo/subtipo e saldo inicial zero; confirmação depende do retorno da SPI |
| RN012 — Limites iniciais | Consulta da faixa pela qualificação e envio no `Pedido` | Teste de aplicação captura os quatro limites; BDD preserva a qualificação na solicitação aprovada |

Arquivos de testes:

- `dominio-cadastro/src/test/resources/features/solicitacao-abertura-conta.feature` — 13 cenários.
- `dominio-cadastro/src/test/java/.../cliente/ClienteTest.java`.
- `dominio-cadastro/src/test/java/.../solicitacaoaberturaconta/SolicitacaoAberturaContaTest.java` e `SolicitacaoAberturaContaStepDefinitions.java`.
- `aplicacao/src/test/java/.../cadastro/solicitacaoaberturaconta/SolicitacaoAberturaContaAplicacaoServicoTest.java`.
- `infraestrutura/src/test/java/.../cadastro/cliente/ClienteRepositorioTest.java` e `.../solicitacaoaberturaconta/SolicitacaoAberturaContaRepositorioTest.java`.
- `ui-backend/src/test/java/.../cadastro/solicitacaoaberturaconta/SolicitacaoAberturaContaControladorTest.java`.
- `ui-frontend/src/main/react/src/app/cadastro/aberturaconta/AberturaConta.test.tsx`.

## Correspondência entre aulas, modelo e código

### Template Method — uso existente em F5

F5 já utiliza `AgregadoServicoAbstrato.incluir()` do D5: o método da classe base coordena autorização, validação e persistência; `SolicitacaoAberturaContaServico.validarInclusao()` especializa a validação de F5, impedindo identificador informado pelo chamador. O framework e o código de produção de F5 não foram alterados na refatoração aprovada.

Os testes `templateD5AutorizaEValidaSolicitacaoAntesDePersistir` e `etapaEspecializadaDeF5RecusaIdentificadorInformadoAntesDaPersistencia`, em `SolicitacaoAberturaContaTest`, caracterizam esse uso: a inclusão autorizada chega ao repositório e a rejeição pelo passo especializado não executa persistência. Não foi criada outra hierarquia artificial de cadastro.

Nesta refatoração, F5 recebeu somente esses dois testes e esta documentação. O escopo aprovado consiste em 11 arquivos de F5/F9; a base é `fb49e46d4464d442b09103ab83c6732ad49f0f0b`, com checkout inicialmente limpo. O uso do padrão foi aprovado sem alteração do D5, da segurança ou das integrações. O resultado atualizado de F5 é de 36 testes Java: os 34 da revisão anterior e os dois testes de caracterização acrescentados.

Os testes de caracterização passaram antes e depois da refatoração. A verificação final do projeto passou nos 519 testes Java e 70 testes frontend, além de TypeScript e build de produção, sem modificar código de produção de F5.

| Referência da aula | Artefato e aplicação concreta |
|---|---|
| 03 — DDD tático, pp. 13–14 e 39–40 | `projeto.cml` distingue Cliente, solicitação e valores. A solicitação guarda `Cliente.DadosCadastrais`, um retrato imutável sem identidade; não associa diretamente dois agregados persistentes. |
| 03, pp. 49–55 — BDD e domínio rico | Gherkin usa CPF, datas, nomes e recusas concretas. O construtor do cliente e as operações da solicitação impedem estados inválidos. |
| 05 — Domínio, pp. 5, 8, 12 e 15 | Construtores validam argumentos; listas do domínio são copiadas; a recusa é terminal; repositórios são interfaces. Não há Spring ou JPA no domínio. |
| 10 — Infraestrutura, pp. 11–13 | Modelo de persistência separado: `ClienteJpa` e `SolicitacaoAberturaContaJpa`, com valores embutidos e listas ordenadas em tabelas próprias. Conversões reconstituem objetos pelos construtores. |
| 11 — Aplicação, p. 3 | Aplicação coordena validação, persistência e solicitação de conta. A projeção de resultado não expõe o conteúdo dos anexos. |
| 12 — Apresentação | REST adapta o pedido; React usa React Hook Form, TanStack Query e `chamarApi`. Estilos são módulos CSS locais. |
| 14 — Processo, pp. 40–50 | Requisitos → BDD → CML → automação/comportamento → persistência → apresentação. A ressalva de TDD parcial está explicitada abaixo. |

`Date` no CML corresponde a `LocalDate`; `DateTime`, a `Instant`. Datas de negócio usam `America/Sao_Paulo`; instantes de auditoria são UTC. Os nomes dos repositórios usam `Repository` no CML e `I...Repositorio` no Java, conforme a skill local.

As tabelas `CLI_CLIENTE`, `CLC_CONTATO`, `SAC_SOLICITACAO`, `SCC_CONTATO` e `SCD_DOCUMENTO` correspondem ao DBML. Coleções JPA são mutáveis por exigência do ORM; isso não permite modificar as coleções do domínio.

## Integrações: estado atual e pendências

| Contrato consumidor | Entrega necessária |
|---|---|
| `IAberturaContaIntegracao` | Provedor `AberturaContaAdaptador` já entregue por F2. F5 preserva referência, cliente, tipo/subtipo e quatro limites no pedido; aplicação operacional de subtipo/saque e identidade canônica seguem pendentes. Participação na transação e deduplicação continuam exigidas; a interface não autoriza criar mecanismo bancário em F5. |
| `IReferenciasCadastrais` | Implementada em ReferenciasCadastraisAdaptador, com consulta ViaCEP, catálogo institucional, textos/versionamento e faixas acadêmicas aprovadas em 08/12/2026. Não cria base geográfica nem mecanismo bancário. |
| `IValidacaoCadastral` | Conectar evidência de documentos/número/CPF e restrições. A resposta é consultada no servidor; não é um campo de confiança enviado pelo navegador. Não há verificador fictício em produção. |
| Identidade/acesso — integrante 6 | A segurança existente exige autenticação em `/backend/**`. Abertura anônima permanece indisponível até autorização/entrega dessa integração. Nenhuma configuração ou credencial foi alterada. |

Ausência de adaptador é respondida com 503 e `IntegracaoPendente`. O frontend tem estado de indisponibilidade. A criação operacional real da conta ainda não foi validada; os testes de integração financeira usam mocks.

## Conflitos e desvios de método

- O AGENTS.md e a skill `desenvolver-testes` colocam a automação depois do domínio; as aulas 04 (p. 2) e 14 (pp. 47–50) colocam testes primeiro. A instrução do usuário foi priorizada, mas **o desenvolvimento teve TDD parcial**: a suíte completa do domínio foi ampliada depois de parte do código correspondente. Isso não atende integralmente à exigência de TDD desde o primeiro comportamento.
- CPF teve execução vermelha comportamental antes da correção: dois testes esperavam `IllegalArgumentException`, mas nada era lançado. A correção acrescentou verificadores e rejeição de dígitos repetidos.
- A atualização JPA teve falha real `UnsupportedOperationException` antes da correção das coleções de persistência. O navegador também reproduziu tentativa prematura de envio na entrada da revisão; o botão passou a cancelar a ação padrão. O teste JSDOM, isoladamente, não reproduzia essa falha de navegador.
- Falhas iniciais de compilação/importação não são consideradas evidência suficiente de TDD. A separação dos commits não demonstra a ordem de desenvolvimento.
- A aula 14 coloca frontend antes do backend; a ordem local backend → frontend foi seguida após definir o contrato da API.
- Controladores específicos expõem somente comandos/consultas de F5, em vez de herdar o controlador CRUD genérico. Serviços de comando de aplicação são classes Java puras, compostas pelo controlador; o D5 continua fornecendo serviços de agregado, repositórios, conversão e transações POST. Essa adaptação evita expor manutenção cadastral F6.
- O formato de erro do anexo é acrescentado somente no advice de F5; `mensagem` preserva compatibilidade com o cliente D5. O tratamento global não foi alterado.
- Menu e autenticação sugeridos pelas skills não foram alterados. Apenas `rotas.tsx` foi autorizado como arquivo compartilhado.

## Verificação e reprodução

Na revisão da tela solicitada pelo usuário, “Logradouro” passou a “Rua” e o campo Código IBGE foi removido do formulário e do JSON enviado. O contrato consumidor `codigoIbgePara(cep, municipio, uf)` fornece o código internamente antes de construir `Endereco`. A fonte cadastral deve entregar essa consulta; nenhuma implementação real de município/CEP foi criada. Antes da alteração, o teste de tela falhou por encontrar o campo removido e o teste HTTP falhou ao receber endereço sem código. Depois, os testes conferem avanço sem o campo e persistência do código obtido da referência mockada.

Esta revisão passou na suíte Java completa, nos 17 testes frontend, no TypeScript, no build e no validador CML. O navegador percorreu as cinco etapas até a confirmação simulada e verificou que o JSON não contém `codigoIbge`, preservando a rua informada. Foram alterados somente dez arquivos já aprovados de F5, sem mudanças compartilhadas ou em F9.

Adaptação dos testes após todas as alterações de F5: 5 casos de frontend cobrem dados obrigatórios, Rua sem campo IBGE, numeração dos contatos com preservação de valores e envio de RG/CNH com CPF inicial ou corrigido. O JSON do endereço deve conter somente rua, bairro, município, UF e CEP. O contrato interno continua usando a propriedade `logradouro` para Rua. Não foram alterados código de produção, modelos, configurações, F9 ou responsabilidades de outros integrantes nesta revisão da suíte.

Resultado atualizado: 34 testes Java de F5 aprovados (25 de domínio, incluindo 13 cenários BDD; 3 de aplicação; 3 de persistência; 3 HTTP). O teste HTTP de cadastro é parametrizado com os CPFs fictícios `52998224725` e `11144477735`: em ambos, o código IBGE é obtido pela referência mockada e o CPF é preservado no cadastro e no documento. A suíte frontend conjunta passou nos 20 casos, incluindo 5 de F5 e os testes preexistentes; TypeScript também passou. A execução Java completa passou em 89 testes, incluindo os 55 de F9 sem modificações. Esta revisão adapta testes ao código existente; não constitui evidência de implementação nova por TDD.

Executar com JDK 25 e Maven, na raiz, `mvn -pl ui-backend -am test`. No ambiente desta entrega foi usado o repositório Maven de apoio `../tmp/m2` e o agente Mockito 5.23.0 via `-DargLine=-javaagent:<caminho-absoluto-do-jar>`. Isso evita o bloqueio de autoanexação no Windows sem mudar configurações do projeto.

No diretório React: `node node_modules/vitest/vitest.mjs run`, `node node_modules/typescript/bin/tsc -b` e `node node_modules/vite/bin/vite.js build`.

O CML foi validado pela skill `validar-modelo`, procurando a mensagem `has been validated without errors`; tipos, fronteiras e invariantes foram conferidos separadamente. Referência sintática adicional: [Context Mapper — padrões táticos](https://contextmapper.org/docs/tactic-ddd/).

O roteiro de navegador na pasta de apoio exercita CPF inválido, cinco etapas, anexo, revisão e resultado, com APIs interceptadas somente no teste. Capturas em `../tmp/qa-f5-f9` foram inspecionadas. Isso verifica apresentação; não comprova integração bancária real.

## Auditoria de escopo

Base preservada: `042fd37`. O checkout estava limpo antes do trabalho. A comparação inclui arquivos já commitados, modificados e novos; cada caminho é confrontado com o manifesto da lista aprovada.

A entrega inicial conjunta F5/F9 continha 144 caminhos da lista então aprovada. Naquela entrega, o único arquivo compartilhado alterado foi `ui-frontend/src/main/react/src/app/rotas.tsx`. Na refatoração Template Method, o diff é auditado separadamente contra os 11 arquivos aprovados, a partir da base `fb49e46`; nenhum arquivo compartilhado ou dos demais integrantes foi alterado.

Os commits são separados por funcionalidade e artefato. Publicações anteriores foram solicitadas pelo usuário; esta revisão da suíte não faz push nem reescreve commits publicados. Esta implementação foi produzida com assistência de IA nesta conversa; as limitações de método acima fazem parte da entrega.

## Integração de 06/12/2026

F5: pedido de abertura validado no teste HTTP com referência, cliente, tipo, subtipo e quatro limites distintos; demais asserções preservadas. Provedor F2 já existe, mas ignora subtipo/saque. Referências, validação documental, identidade canônica e acesso de novo cliente permanecem pendentes. Não houve alteração de produção em F5.

Validação desta entrega: 574 testes Java em 84 suítes; 86 testes React em 21 arquivos; TypeScript e build aprovados. Testes não comprovam operação ponta a ponta com fontes reais ausentes. Relatório próprio: `integracao-integrante2.md`. Registro/PDF discriminam as pendências e paliativos não implementados. A declaração histórica de TDD parcial acima permanece válida.

## Entrega aprovada de 08/12/2026 — base b673423

As referências de produção e informações dos consentimentos agora existem. RendaInformada.mensalizada segue os fatores aprovados; OUTROS não tem frequência inventada e recebe limites iniciais zero. ConsultaCepViaCep valida município/UF/IBGE com o contrato público. AberturaConta mostra os dois textos, suas versões e a indisponibilidade de contas conjuntas. Regressões de Rua, CPF único e numeração de contatos permanecem.

Antes do código novo, RendaInformadaTest falhou por ausência de mensalizada; os testes de adaptadores falharam por classes ausentes; os testes React falharam pelos textos/capacidades ausentes. O primeiro GET de referências e o novo GET informacoes preservam o contrato original de inclusão.

A ausência de IValidacaoCadastral continua sendo indisponibilidade explícita, sem aprovação fictícia. Abertura para novo cliente, identidade canônica e contas conjuntas permanecem externas. A inicialização dos quatro limites já é encaminhada por F2/F7; o registro antigo de perda do saque foi superado.

Validação conjunta: 632 testes Java em 97 suítes e 93 testes React em 23 arquivos; TypeScript e build aprovados. CML de cadastro validado pelo Context Mapper com mensagem de sucesso. A sintaxe não foi usada como prova de correspondência: o método mensalizada e seus testes foram conferidos com o modelo e a política aprovada. Inventário e limites completos no relatório próprio atualizado.

Verificação HTTP real complementar: referências e informacoes responderam 200 com sessão; abertura anônima permaneceu 401. O adaptador consultou o ViaCEP público com sucesso. Executado em H2 isolado/porta local efêmera, sem alterar configuração ou banco existente. PDF de pendências atualizado em 08/12/2026, com quatro páginas inspecionadas. Detalhes no relatório próprio.


## Estado atual — execução de 08–09/12/2026

Abertura anônima, revisão interna auditada, conta/limites/acesso reais, acompanhamento e ativação na sessão autora comprovados por HTTP/H2 e navegador. RN11 permanece parcial por conjuntas. Sem homologação PostgreSQL ou verificador oficial externo.

Resultado final: 643 testes Java/101 suítes, 99 testes React/26 arquivos, package/TypeScript/Vite aprovados. Comandos, critérios de fechamento, inventário e limitações estão na seção base 5bac93e do [relatório de integração](integracao-integrante2.md). Afirmações anteriores incompatíveis são históricas. Mantido o registro de TDD parcial; nenhum teste de colega removido ou enfraquecido.


## Atualização de 09/12/2026 — cotitularidade F005

RN11/P02/I1-INT-009 passou a ter suporte a contas individuais, conjuntas simples e conjuntas solidárias, com os titulares persistidos, aceites autenticados e o guardião de débitos da simples. A política foi aprovada pelo usuário. A situação antiga de conjuntas indisponíveis é histórica. Implementação, roteiro, testes HTTP/H2, evidências do navegador e limites estão na seção Conclusão da cotitularidade F005 do [relatório de integração](integracao-integrante2.md). O limite anterior de recuperação da sessão inicial e a ausência de homologação PostgreSQL não foram omitidos nem tratados como resolvidos.
