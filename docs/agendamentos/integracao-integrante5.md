# Integração do Integrante 5 — 05/12/2026

## Reavaliação das pendências — 08/12/2026

Base desta revisão: 496e6fa, árvore inicialmente limpa. Esta seção atualiza o estado das pendências; os resultados datados de 05/12 abaixo são históricos. A seção do integrante 2 foi preservada integralmente.

- **Entregue parcialmente pelos colegas:** existe `OperacoesContaBoletoAdaptador`, que implementa `IOperacoesContaBoleto`, valida titularidade e coordena débito, limite diário e deduplicação. Não deve mais ser solicitado como se estivesse inteiramente ausente. A implementação ainda grava `TipoLancamento.OUTROS`; o catálogo não possui `BOLETO`. Não cabe à F004/F014 corrigir esse código ou reclassificar lançamentos por heurística.
- **Ainda externo:** não há provedor de produção registrado para `IExecucaoPagamento`. A F002 continua exigindo cliente da sessão e retorna a transferência anterior pelo UUID, inclusive se rejeitada. Não criar sessão artificial, reimplementar débito ou trocar UUID para contornar a idempotência. Integrante 1 precisa publicar a entrada financeira adequada; integrante 3 precisa concluir a integração de boleto, incluindo a origem de cobrança `IRegistroCobrancaBoleto`.
- **Tarefa futura nossa, condicionada às entregas:** adaptar/compor e registrar o provedor de execução nos arquivos de agendamentos, preservando os três tipos de pagamento, as transações, as novas tentativas e a deduplicação. Executar os testes do fluxo completo após receber os contratos. A ponta SPI existente continua disponível; não registrar o ramo de boleto sozinho como se atendesse todos os pagamentos.
- **Segunda via de boleto:** `PagamentoBoleto` preserva data de liquidação e valores, mas não o instante nem o retrato completo das partes. `ComprovanteBoleto` também não publica esses dados. Integrante 3 precisa preservar/publicar o original requerido; depois adaptaremos a F014 nos nossos arquivos. A segunda via de transferência já consome o retrato disponível. Não reconstruir histórico com cadastros atuais nem inventar horário.
- **Autenticação central:** o integrante 6 acrescentou permissões das suas funcionalidades, mas `agendamento`, `favorito` e `solicitacaoEmissao` continuam ausentes do recurso central. O responsável precisa publicar esses três campos; o menu próprio já os prioriza e mantém a consulta própria enquanto ausentes.
- **Identidade:** o vínculo canônico login/cliente cadastrado continua dependência dos integrantes 1 e 6, conforme o registro P05 do integrante 2. Os nossos adaptadores usam o contrato operacional existente e não inventam conversão de identificadores. Validar a integração novamente quando o vínculo for disponibilizado.

### Ajuste mínimo e validação desta etapa

Os testes próprios `AgendamentoContextoTest`, `FavoritoContextoTest` e `DocumentoContextoTest` agora aceitam `cesbank.test.datasource.url`, `cesbank.test.datasource.username` e `cesbank.test.datasource.password`. H2 continua sendo o padrão. Nenhum teste novo, mudança de regra de negócio ou alteração na configuração da aplicação. A documentação de validação da F008 explica o uso.

Para repetir em PostgreSQL, usar uma instância/banco exclusivamente de teste, pois esses contextos usam `create-drop` e dados fictícios. Executar `mvn -o -pl ui-backend -am test -Dtest=AgendamentoContextoTest,FavoritoContextoTest,DocumentoContextoTest -Dsurefire.failIfNoSpecifiedTests=false -Dcesbank.test.datasource.url=jdbc:postgresql://127.0.0.1:55435/postgres -Dcesbank.test.datasource.username=integrante5_test`, acrescentando as opções locais de cache/agente Mockito quando necessárias. A instância temporária usa porta 55435 e diretório externo ao repositório; não é o banco do serviço da equipe. Não reutilizar essas opções contra dados reais.

### Resultados de 08/12/2026

- Suíte Java completa: **594 testes em 88 suítes**, sem falhas, erros ou ignorados; compilação até ui-backend aprovada.
- PostgreSQL **18.6 real, temporário e isolado**: **11 testes dos três contextos**, sem falhas ou erros. Os logs confirmam PostgreSQLDialect e conexão na porta 55435. O cenário HTTP usou serviços/repositórios financeiros reais, usuário de teste e dados fictícios; verificou cadastro de favorito, transferência, repetição sem débito duplicado e emissão/download de segunda via CSV. Agendamentos verificou persistência de aviso único e rollback conjunto de aviso/confirmação. A instância foi encerrada ao concluir.
- Frontend: TypeScript aprovado; **90 testes em 23 arquivos**, todos aprovados; build aprovado com **509 módulos e 58 arquivos**. Nenhum arquivo React alterado nesta etapa.
- Logs e resumos: `../tmp/integrante5-20261208-{java,postgres,frontend,build}.log` e `../tmp/integrante5-20261208-{java,postgres}-resumo.json`, fora do repositório. Reutilizados PostgreSQL, Java, Maven, Node e cache já instalados; nada baixado.

A pendência de não ter executado nossos testes no PostgreSQL foi resolvida para os cenários acima. Isso não comprova ambiente de implantação final, navegador conectado ao backend real, todas as regras no PostgreSQL ou execução financeira automática ainda sem provedor. Os bloqueios financeiros não são eliminados por testes de banco ou por colaboradores simulados.

### Arquivos alterados nesta etapa

| Arquivo | Alteração e motivo |
|---|---|
| `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/AgendamentoContextoTest.java` | Permitir banco de teste configurável, mantendo H2 como padrão e os cenários existentes. |
| `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/favoritos/favorito/FavoritoContextoTest.java` | Executar os mesmos fluxos HTTP reais também no PostgreSQL, sem duplicar testes. |
| `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/documentacaobancaria/solicitacaoemissao/DocumentoContextoTest.java` | Validar o contexto de documentos no banco configurado, preservando os testes existentes. |
| `docs/favoritos/validacao-F008.md` | Explicar a configuração do banco descartável e registrar o resultado adicional. |
| `docs/agendamentos/integracao-integrante5.md` | Corrigir o estado do adaptador de boleto, separar tarefas futuras nossas e externas e registrar evidências/limites. |

Nenhum arquivo de produção, modelo CML/DBML, configuração compartilhada ou código de colega alterado. Não há alteração de regra, interface pública ou banco da equipe. A seção do integrante 2 foi comparada com HEAD e permanece integralmente preservada. Diff e status conferidos; sem stage, commit ou push.

## Escopo e autorização

Base inicial: commit 125fa81, árvore de trabalho limpa. Funcionalidades F004, F008 e F014 do integrante 5. Exceção expressamente autorizada pelo usuário: registrar suas rotas em ui-frontend/src/main/react/src/app/rotas.tsx e seus itens de menu em ui-frontend/src/main/react/src/app/App.tsx. Nesses dois arquivos, somente adições de navegação. Nenhum POM ou outro arquivo de colega foi alterado. Sem commit, push ou instalação de dependência.

## Conexões implementadas

| Fluxo | Conexão e proteção |
|---|---|
| Identidade | As três SPIs próprias delegam a IClienteOperacoesConsulta já utilizado pelo projeto. Sem sessão fabricada. |
| Contas | F004 exige titularidade e atividade sem reservar saldo; F014 exige titularidade e permite histórico de conta inativa. Frontend consome a listagem de contas próprias da F002. |
| Calendário | F004 reutiliza a política pública da F003. Não injeta o bean que já depende do calendário, evitando ciclo. Não cria outra lista de feriados. |
| Destinos favoritos | Consulta ChavePix/IChavePixConsulta/DadosBancarios/IContaBancariaRepositorio. TELEFONE/ALEATORIA são traduzidos para PHONE/EVP. Pix e conta usam instituição:agência:número como identidade canônica. Cadastro bancário não exige existência; revalidação exige. |
| Usar favorito | Fluxo próprio bloqueia e obtém o retrato no servidor, mostra prévia e delega execução à F002 com o UUID e valor confirmados. Se o favorito mudar, exige nova confirmação. Se a conta efetiva divergir da confirmada, lança erro que provoca rollback da transação financeira do chamador. |
| Inexistência | Confirmada pelo provedor no servidor, chama registrarResultadoInterno. Resposta normal de negócio permite confirmar a invalidação no banco. Não há endpoint que aceite resultado financeiro forjado. registrarResultadoUso(String) foi preservado. |
| Extrato | Consulta somente leitura no pacote próprio, restringindo cliente/conta e período com início inclusivo e fim exclusivo no dia seguinte. Usa o catálogo de TipoLancamento existente e valores BRL exatos; não inventa BOLETO nem converte moeda. |
| Segunda via | Consome o comprovante preservado da F002, inclusive para a conta recebedora. Mantém dados originais já mascarados e aplica proteção de terceiros da F014. Não altera o pagamento nem usa cadastro atual para reconstruir o retrato. |
| Avisos | Delega ao notificador interno da F012. Gravação da notificação e confirmação da ocorrência participam da mesma transação. A referência e bloqueios deduplicam; flush antes de refresh evita descartar a confirmação ainda não sincronizada. Sem outra tabela de aviso. |
| Executor sem financeiro | Somente a fila de avisos é selecionada. Pagamentos permanecem pendentes sem consumir tentativas nem produzir sucesso fictício. |
| Navegação | As três coleções de rotas são registradas sob RotaProtegida; menu ganha somente os acessos próprios. Autorizações permanecem verificadas no servidor. |

### Novas rotas da F008

- POST /backend/favoritos/favorito/{identificador}/transferencia/previsualizar: contaOrigem.
- POST /backend/favoritos/favorito/{identificador}/transferencia/confirmar: idRequisicao, contaOrigem, valor textual/moeda, destinoConfirmado e confirmado.
- Frontend: /favoritos/favorito/{identificador}/transferencia, acessível na lista de favoritos válidos.

## Processo do AGENTS.md

Especificações próprias foram complementadas antes do código; cenário Gherkin e step correspondente cobrem o retorno interno; contratos próprios CML atualizados; domínio mantém as invariantes; testes unitários e integrados exercitam os adaptadores. DBML revisado: não há nova tabela/coluna nem mudança de esquema. Infraestrutura, aplicação/REST e React consomem contratos existentes. Português, pacotes @NullMarked, Optional, validação defensiva e bases D5 preservados. Os novos comandos HTTP usam as transações de POST do D5.

Os três testes próprios de contexto antes esperavam integração de identidade ausente. Agora verificam NaoAutenticadoExcecao sem sessão e o cliente real da sessão autenticada. Não foram removidos ou enfraquecidos testes de colegas.

## Validação

- Java: 557 testes em 82 suítes, zero falhas, erros ou ignorados. F004: 59; F008: 47; F014: 62. Compilação de todos os módulos até ui-backend aprovada.
- HTTP/H2: cadastro de favorito, prévia, transferência efetivada, reenvio com mesmo UUID sem débito duplicado, segunda via CSV gerada/baixada e sem novo débito; invalidação consultada em outra requisição. Serviços financeiros e repositórios reais do projeto no teste, sem mock do financeiro.
- Avisos/H2: processamento repetido grava uma notificação; rollback reverte aviso e confirmação juntos.
- Extrato/H2: titularidade, limites de datas, tipos, natureza e precisão decimal. Comprovante antigo e ambas as partes da transferência.
- Frontend: TypeScript aprovado, 75 testes em 19 arquivos aprovados, incluindo confirmação explícita, destino inexistente e envio do identificador da conta selecionada pelo número exibido. Build aprovado, 494 módulos e 53 arquivos na saída de validação.
- CML: agendamentos e favoritos confirmados por has been validated without errors.
- Revisão de escopo: git status e git diff conferidos; 49 arquivos (31 modificados e 18 novos), todos próprios exceto os dois arquivos de navegação expressamente autorizados. Nesses dois, o diff contém apenas três imports, registro das três coleções de rotas e três itens de menu. git diff --check sem erros. Nada preparado no stage; sem commit ou push.

Logs e build ficam em ../tmp/integrante5-integracao-*.log e ../tmp/f004-build, fora do repositório. Reutilizados Java, Maven, Node, bibliotecas e alternativa WebAssembly já instalados. Não foi necessário baixar nada. Build no Windows usa geração em memória e gravação pelo script local existente; configurações do projeto preservadas. Não foi feita nova inspeção manual em navegador nem validação com PostgreSQL real nesta entrega.

## O que permanece pendente e responsáveis

| Pendência | Responsável | O que precisa fornecer |
|---|---|---|
| Pix/transferência automática sem sessão | Integrante 1 (F002) | Entrada financeira adequada a execução agendada com cliente/origem explícitos e autorização interna apropriada. Preservar saldo, limites, bloqueios, transação do chamador e deduplicação de efeitos confirmados. Recusa temporária deve permitir reavaliar nova tentativa; simplesmente repetir a entrada atual retorna a rejeição já registrada. A ponta IExecucaoPagamento está definida e testada na F004; seu adaptador final poderá precisar de mapeamento após a publicação do contrato. |
| Liquidação financeira de boleto | Integrantes 1 (movimentação/lançamentos), 3 (F003) e 6 (limites F007) | Atualização de 08/12: IOperacoesContaBoleto já possui OperacoesContaBoletoAdaptador com débito/limite diário; falta classificar o lançamento como BOLETO em vez de OUTROS, concluir o registro de cobrança e a composição com execução de transferências. Integração dos limites vigentes deve ser preservada. ExecucaoBoletoAgendado já existe; não foi registrado como provedor único, pois não atende Pix/transferência e depende dessas integrações. |
| Comprovante de outros tipos de operação | Responsável pela operação (1/3 ou outro conforme origem) | Fonte do retrato original com os campos necessários. A F014 já emite os comprovantes disponíveis de transferência. Campos históricos que a origem não guardou não podem ser reconstruídos pelo adaptador; não inventar hora de boleto nem substituir por dados atuais. |
| Validação no ambiente final | Equipe, com os adaptadores entregues | Atualização de 08/12: os três contextos próprios passaram no PostgreSQL real isolado. Continuam pendentes o ambiente de implantação final, o fluxo de navegador com backend real e a execução automática financeira. Canais adicionais somente se exigidos; o canal interno existente está integrado, sem declaração de envio por e-mail/SMS. |

O calendário consumido é o já adotado pela F003. Feriados locais adicionais dependem de política/dados definidos pelo grupo. Os anexos A.5/A.7 continuam ausentes; seguem os padrões anteriormente autorizados. A integração disponível está pronta; o fluxo financeiro automático completo não está concluído.

## Como revisar e testar

1. Executar o backend e frontend como no projeto, com os dados de demonstração existentes; entrar como u/u.
2. Em Favoritos, cadastrar destino CONTA: instituição 12345678, agência 0001, conta 3000000001, documento 11144477735 (dados fictícios da demonstração).
3. Acionar Transferir, selecionar a conta de origem pelo número, conferir o recebedor e confirmar valor pequeno. O resultado abre a tela existente da F002.
4. Em Extrato e comprovantes, selecionar a conta, aplicar filtros e exportar PDF/CSV. Para segunda via, usar o identificador da transferência exibido no resultado. Repetir o download pelo histórico durante a validade.
5. Em Agendamentos, selecionar conta própria e cadastrar/editar/cancelar. A execução financeira automática continua pendente; não interpretar cadastro como pagamento realizado.
6. Executar mvn -o -pl ui-backend -am test com o cache e agente Mockito locais; no frontend executar TypeScript e Vitest. No Windows deste ambiente, reutilizar os scripts WebAssembly documentados acima.

## Registro completo dos arquivos

Caminhos relativos à raiz do repositório. A lista inclui arquivos de teste e documentação; as únicas exceções de arquivos compartilhados são os dois de navegação autorizados.

| Arquivo | Motivo |
|---|---|
| `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/agendamentos/agendamento/ProcessamentoAgendamentoServico.java` | Aceitar ausência do provedor financeiro sem executar pagamentos e reconhecer confirmação já persistida pelo adaptador de aviso. |
| `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/favoritos/favorito/TransferenciaFavoritoServico.java` | Delegar prévia e execução à F002, preservar confirmação do destino e registrar inexistência confiável; reverter se o destino efetivo divergir. |
| `aplicacao/src/test/java/br/com/cesbank/cesbank/aplicacao/favoritos/favorito/TransferenciaFavoritoServicoTest.java` | Validar os novos contratos, isolamento, conversões e regressões da integração. |
| `docs/agendamentos/funcionalidades/F004.md` | Documentar as conexões autorizadas sem alterar as regras de negócio. |
| `docs/agendamentos/projeto.cml` | Atualizar os contratos próprios de domínio; validar com Context Mapper. |
| `docs/documentacaobancaria/funcionalidades/F014.md` | Documentar as conexões autorizadas sem alterar as regras de negócio. |
| `docs/favoritos/funcionalidades/F008.md` | Documentar as conexões autorizadas sem alterar as regras de negócio. |
| `docs/favoritos/projeto.cml` | Atualizar os contratos próprios de domínio; validar com Context Mapper. |
| `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/ocorrenciaexecucao/spi/IOcorrenciaExecucaoRepositorio.java` | Acrescentar busca pela referência e seleção exclusiva de avisos pendentes. |
| `dominio-favoritos/src/main/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/FavoritoServico.java` | Preservar retorno por referência e acrescentar entrada interna para resultado obtido pela orquestração no servidor. |
| `dominio-favoritos/src/test/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/FavoritoStepDefinitions.java` | Automatizar o novo cenário BDD mantendo os cenários anteriores. |
| `dominio-favoritos/src/test/resources/features/favorito.feature` | Especificar cenário BDD de invalidação pelo resultado interno confiável. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/agendamento/AgendamentoIntegracaoConfiguracao.java` | Registrar adaptadores de identidade, conta, calendário e aviso interno consumindo contratos existentes. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/agendamento/AvisoAgendamentoIntegracao.java` | Entregar pelo notificador F012 com titularidade, bloqueios e confirmação atômica/idempotente da ocorrência. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/ocorrenciaexecucao/IOcorrenciaExecucaoRepositorioJpa.java` | Consultar referência da ocorrência e avisos pendentes sem modificar repositórios dos colegas. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/ocorrenciaexecucao/OcorrenciaExecucaoRepositorio.java` | Implementar as consultas e executar flush antes de refresh para preservar confirmação pendente na mesma transação. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/DocumentoIntegracaoConfiguracao.java` | Registrar identidade e conta própria para F014, além do adaptador de transações. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/IDocumentoLancamentoLeituraJpa.java` | Criar consultas somente leitura de lançamentos e comprovantes; restringir cliente, conta e período. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/TransacoesDocumentoIntegracao.java` | Converter catálogo, lançamentos e retrato original da F002; preservar moeda, natureza, data e mascaramento. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/favoritos/favorito/DestinoFavoritoIntegracao.java` | Normalizar e validar destinos com contratos F001/F002; mapear tipos de chave e identidade canônica comum. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/favoritos/favorito/FavoritoIntegracaoConfiguracao.java` | Registrar identidade e adaptador de destino da F008. |
| `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/agendamento/AgendamentoIntegracaoTest.java` | Validar os novos contratos, isolamento, conversões e regressões da integração. |
| `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/DocumentoIntegracaoTest.java` | Validar os novos contratos, isolamento, conversões e regressões da integração. |
| `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/favoritos/favorito/FavoritoIntegracaoTest.java` | Validar os novos contratos, isolamento, conversões e regressões da integração. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/ExecutorAgendamentos.java` | Processar avisos sem provedor financeiro; selecionar fila exclusiva para pagamentos pendentes não bloquearem avisos. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/favoritos/favorito/FavoritoErroManipulador.java` | Aplicar o tratamento de erros existente também ao novo controlador próprio. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/favoritos/favorito/TransferenciaFavoritoConfiguracao.java` | Registrar a orquestração própria sem anotar os serviços de aplicação com componentes Spring. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/favoritos/favorito/TransferenciaFavoritoControlador.java` | Expor prévia e confirmação do fluxo próprio; retornar falhas de negócio sem desfazer a invalidação persistida. |
| `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/AgendamentoContextoTest.java` | Verificar identidade integrada e recusa sem autenticação; executar fluxos reais HTTP/H2 ou aviso atômico conforme a funcionalidade. |
| `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/ExecutorAgendamentosTest.java` | Validar os novos contratos, isolamento, conversões e regressões da integração. |
| `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/documentacaobancaria/solicitacaoemissao/DocumentoContextoTest.java` | Verificar identidade integrada e recusa sem autenticação; executar fluxos reais HTTP/H2 ou aviso atômico conforme a funcionalidade. |
| `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/favoritos/favorito/FavoritoContextoTest.java` | Verificar identidade integrada e recusa sem autenticação; executar fluxos reais HTTP/H2 ou aviso atômico conforme a funcionalidade. |
| `ui-frontend/src/main/react/src/app/agendamentos/agendamento/FormularioPagamento.tsx` | Permitir seleção de conta própria mantendo a compatibilidade do componente. |
| `ui-frontend/src/main/react/src/app/agendamentos/agendamento/NovoAgendamento.tsx` | Consumir a lista de contas próprias existente na F002. |
| `ui-frontend/src/main/react/src/app/App.tsx` | Exceção autorizada: acrescentar somente os três itens de menu das funcionalidades do integrante 5. |
| `ui-frontend/src/main/react/src/app/documentacaobancaria/solicitacaoemissao/Documento.test.tsx` | Validar os novos contratos, isolamento, conversões e regressões da integração. |
| `ui-frontend/src/main/react/src/app/documentacaobancaria/solicitacaoemissao/ExtratoBancario.tsx` | Carregar as contas próprias existentes e fornecer aos formulários de extrato e segunda via. |
| `ui-frontend/src/main/react/src/app/documentacaobancaria/solicitacaoemissao/FormularioExtrato.tsx` | Exibir conta por agência/número e enviar seu identificador, mantendo o contrato anterior. |
| `ui-frontend/src/main/react/src/app/documentacaobancaria/solicitacaoemissao/FormularioSegundaVia.tsx` | Permitir escolher conta própria usando a lista fornecida pelo fluxo integrado. |
| `ui-frontend/src/main/react/src/app/favoritos/favorito/ListaFavoritos.tsx` | Oferecer Transferir apenas para favorito válido. |
| `ui-frontend/src/main/react/src/app/favoritos/favorito/rotas-favoritos.ts` | Exportar a nova rota própria de transferência por favorito. |
| `ui-frontend/src/main/react/src/app/favoritos/favorito/transferencia-favorito.api.ts` | Declarar contratos HTTP tipados próprios sem alterar o cliente de API compartilhado. |
| `ui-frontend/src/main/react/src/app/favoritos/favorito/TransferirFavorito.test.tsx` | Validar os novos contratos, isolamento, conversões e regressões da integração. |
| `ui-frontend/src/main/react/src/app/favoritos/favorito/TransferirFavorito.tsx` | Acrescentar fluxo de seleção de conta, prévia, confirmação, invalidação e navegação ao resultado da F002. |
| `ui-frontend/src/main/react/src/app/rotas.tsx` | Exceção autorizada: importar e registrar somente as três coleções de rotas próprias. |
| `docs/agendamentos/integracao-integrante5.md` | Registrar conexões, decisões, resultados, pendências e inventário desta entrega. |
| `docs/agendamentos/validacao-F004.md` | Vincular a validação anterior ao estado atualizado desta integração. |
| `docs/favoritos/validacao-F008.md` | Vincular a validação anterior ao estado atualizado desta integração. |
| `docs/documentacaobancaria/validacao-F014.md` | Vincular a validação anterior ao estado atualizado desta integração. |

## Correções após a revisão dos tópicos 2, 5 e 6 — 05/12/2026

Esta etapa começou com os 49 arquivos não commitados descritos acima. O registro anterior documenta aquela etapa; os resultados atuais são os desta seção. As alterações anteriores foram preservadas. Nenhum domínio, CML, DBML, POM ou arquivo de autenticação compartilhada precisou mudar nesta correção.

### Tópico 2 — conformidade corrigível nos arquivos próprios

O extrato passou a preencher a contraparte de Pix/transferências quando existe comprovante original preservado. A consulta busca os retratos em lote, restritos à conta; escolhe recebedor na saída e pagador na entrada, aplica mascaramento e não consulta cadastro atual. Ausência de dados históricos continua explícita, sem inventar informação. O teste existente foi ampliado para os dois lados, isolamento entre contas e conteúdo do CSV.

Os três controladores próprios agora oferecem GET autorizacoes. MenuIntegrante5 prioriza autorizacoesDe(agregado)?.buscar. Somente se o campo estiver ausente consulta o endpoint próprio; negação central prevalece e falha/ausência de resposta não concede acesso. Não altera o cache de autenticação nem o código dos colegas. Os testes verificam papéis autorizados/negados, sessão ausente e precedência das permissões centrais.

**Pendência literal do padrão do professor:** GET /backend/autenticacao ainda não publica agendamento, favorito e solicitacaoEmissao. O responsável por identidade/acesso (integrante 6), em coordenação com quem mantém o recurso compartilhado AutenticacaoRecurso, deve publicar as autorizações dos três agregados. O consumo já está preparado e passa automaticamente a preferir esses campos. Não foi alterado esse arquivo compartilhado.

### Tópico 5 — frontend

Favoritos reúne listagem e cadastro lado a lado; salvar atualiza a lista e reinicia o formulário na mesma tela. Agendamentos reúne formulário, orientações reais e listagem de séries. CadastroAgendamento reutiliza a implementação na rota de inclusão preservada e na lista. Cores, fundo, bordas, espaçamentos e ações das três funcionalidades foram aproximados dos protótipos do PDF. Colunas empilham no celular e a tabela do extrato tem rolagem interna.

Não se declara reprodução pixel a pixel. Dados fictícios de experimentação e botões que simulam pagamento do protótipo não foram incorporados ao produto. O campo nativo de data segue a configuração do navegador; datas da API continuam ISO e os textos de datas/horários exibidos pela aplicação seguem o padrão brasileiro.

### Tópico 6 — conclusão e limites

As correções identificadas nesta revisão que cabem nos arquivos próprios foram concluídas. Favoritos e documentação bancária estão ligados às fontes existentes; agendamentos mantém contratos, regras, persistência e avisos próprios prontos. A execução financeira automática real continua dependendo das entregas dos integrantes 1, 3 e 6 descritas na tabela anterior. A disponibilização central de permissões também permanece externa. Não se afirma completude do fluxo financeiro ou conformidade literal desse recurso compartilhado antes dessas entregas.

### Validação atual

- Java: **558 testes, 82 suítes, zero falhas, erros ou ignorados**, incluindo compilação dos módulos até ui-backend.
- Frontend: TypeScript aprovado; **79 testes em 20 arquivos**, todos aprovados; build de produção aprovado com **496 módulos e 54 arquivos**.
- Chrome automatizado: cadastro de favorito e de agendamento pelas telas combinadas, aplicação de filtros do extrato e captura das três telas em desktop e celular (390 px). Seis capturas inspecionadas; sem erros JavaScript ou rolagem horizontal da página.
- A revisão visual usou APIs simuladas exclusivamente no script temporário externo ao repositório. Não equivale a teste ponta a ponta com backend real. Os testes HTTP/H2 executados na suíte Java usam os fluxos reais indicados no registro anterior; PostgreSQL permanece sem validação.
- Ferramentas e dependências existentes reutilizadas; nada baixado. Nenhum teste de colega alterado, removido ou enfraquecido. Os quatro testes React adicionais cobrem os novos comportamentos; o teste Java adicional cobre permissões HTTP.

Capturas: ../tmp/revisao-integrante5-visual. Logs: ../tmp/integrante5-revisao-{java,frontend,build}.log. Esses arquivos temporários ficam fora do repositório.

### Arquivos desta correção e motivo

A lista abaixo separa esta correção da integração já registrada. Três novos arquivos de produção/teste: CadastroAgendamento.tsx, MenuIntegrante5.tsx e MenuIntegrante5.test.tsx. Os demais já existiam no projeto ou na árvore de trabalho anterior.

| Arquivo | Motivo nesta correção |
|---|---|
| `docs/agendamentos/funcionalidades/F004.md` | Atualizar a especificação própria dos contratos e da navegação efetivamente disponíveis. |
| `docs/documentacaobancaria/funcionalidades/F014.md` | Atualizar a especificação própria dos contratos e da navegação efetivamente disponíveis. |
| `docs/favoritos/funcionalidades/F008.md` | Atualizar a especificação própria dos contratos e da navegação efetivamente disponíveis. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/IDocumentoLancamentoLeituraJpa.java` | Consultar em lote comprovantes originais restritos à conta do extrato. |
| `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/TransacoesDocumentoIntegracao.java` | Preencher contrapartes de entrada/saída pelo retrato original, com mascaramento, sem N+1. |
| `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/DocumentoIntegracaoTest.java` | Ampliar o teste existente de retrato histórico com extrato, entrada/saída, isolamento e CSV. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/AgendamentoControlador.java` | Expor GET autorizacoes com o serviço de domínio próprio, sem alterar autenticação compartilhada. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissaoControlador.java` | Expor GET autorizacoes com o serviço de domínio próprio, sem alterar autenticação compartilhada. |
| `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/favoritos/favorito/FavoritoControlador.java` | Expor GET autorizacoes com o serviço de domínio próprio, sem alterar autenticação compartilhada. |
| `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/favoritos/favorito/FavoritoContextoTest.java` | Verificar HTTP das permissões nas três funcionalidades, papéis negados e ausência de sessão. |
| `ui-frontend/src/main/react/src/app/agendamentos/agendamento/agendamento.module.css` | Aproximar fundo, cartões, espaçamento e ações do protótipo. |
| `ui-frontend/src/main/react/src/app/agendamentos/agendamento/Agendamento.test.tsx` | Verificar cadastro e histórico juntos na pesquisa. |
| `ui-frontend/src/main/react/src/app/agendamentos/agendamento/CadastroAgendamento.tsx` | Extrair o cadastro já existente para reutilização na pesquisa e na rota de inclusão, preservando UUID e navegação. |
| `ui-frontend/src/main/react/src/app/agendamentos/agendamento/ListaAgendamentos.tsx` | Reunir cadastro, orientações e séries, preservando acesso ao histórico se referências falharem. |
| `ui-frontend/src/main/react/src/app/agendamentos/agendamento/MenuIntegrante5.test.tsx` | Cobrir permissões ausentes, acesso negado e prioridade da autenticação central. |
| `ui-frontend/src/main/react/src/app/agendamentos/agendamento/MenuIntegrante5.tsx` | Priorizar autorizacoesDe e consultar permissões próprias somente na ausência dos campos centrais. |
| `ui-frontend/src/main/react/src/app/agendamentos/agendamento/NovoAgendamento.tsx` | Reutilizar CadastroAgendamento preservando abertura do detalhe após inclusão. |
| `ui-frontend/src/main/react/src/app/App.tsx` | Somente navegação própria autorizada: delegar os três itens ao componente que verifica permissões. |
| `ui-frontend/src/main/react/src/app/documentacaobancaria/solicitacaoemissao/documento.module.css` | Aproximar cores, cartões, cabeçalhos, foco e adaptação móvel do protótipo. |
| `ui-frontend/src/main/react/src/app/favoritos/favorito/favorito.module.css` | Organizar lista e formulário em duas colunas, com empilhamento móvel e ações laranja. |
| `ui-frontend/src/main/react/src/app/favoritos/favorito/Favorito.test.tsx` | Cobrir cadastro na própria lista, atualização dos registros e limpeza do formulário. |
| `ui-frontend/src/main/react/src/app/favoritos/favorito/ListaFavoritos.tsx` | Exibir cadastro junto à lista sem remover os fluxos anteriores. |
| `docs/agendamentos/integracao-integrante5.md` | Registrar correções, evidências, limites e inventário atualizado sem apagar o histórico anterior. |

Os 12 caminhos que não constavam do inventário anterior são os três controladores próprios, Agendamento.test.tsx, ListaAgendamentos.tsx, agendamento.module.css, CadastroAgendamento.tsx, MenuIntegrante5.tsx, MenuIntegrante5.test.tsx, documento.module.css, Favorito.test.tsx e favorito.module.css. O inventário acumulado contém **61 arquivos (40 modificados e 21 novos)**. A correção desta etapa atinge **23 arquivos**, contando este relatório.

A exceção compartilhada nesta correção limita-se ao import e componente de menu próprio em App.tsx. rotas.tsx mantém exatamente os bytes da integração anterior. O restante pertence aos três subdomínios do integrante 5. Nenhuma alteração preparada no stage, commit ou push.



---

## Seção do integrante 2 - integração de F5/F9 (06/12/2026)

Adição expressamente autorizada pelo usuário; todo o conteúdo anterior do integrante 5 foi preservado. Nenhuma pendência originalmente descrita acima foi identificada como exclusiva do integrante 2 e resolvida nesta entrega; por isso nenhuma foi removida.

- **Minhas funcionalidades:** F5 (abertura de conta/documentos) em cadastro; F9 (empréstimos) em crédito. Inventário completo e justificativas: [relatório próprio do integrante 2](../cadastro/integracao-integrante2.md).
- **F5 expõe:** GET `/backend/cadastro/solicitacao-abertura-conta/inclusao` e POST `/incluir`. Consome `IReferenciasCadastrais`, `IValidacaoCadastral` e `IAberturaContaIntegracao.abrir(Pedido)`. Pedido envia UUID idempotente, cliente, tipo/subtipo, qualificação, quatro limites e saldo inicial zero. Consumidor não implementa contas, saldo ou lançamentos.
- **F9 expõe:** GET `/backend/credito/proposta-credito/inclusao`; POST `/simular`, `/{identificador}/analisar` e `/{identificador}/contratar`; GET `/backend/credito/contrato-emprestimo/pesquisa` e `/{identificador}/visualizacao`; POST de simulação de quitação, quitação, cancelamento e processamento administrativo de vencimentos. Valores monetários em texto decimal BRL; quitação conserva UUID e valorEsperado.
- **Conexões existentes reutilizadas:** novo `ClienteCreditoSessaoConsulta` delega a `IClienteOperacoesConsulta`; financeiro segue no `OperacoesContaAdaptador` de F2, sem duplicação. Sua tela de contratação consulta F2 pela pesquisa paginada de contas próprias, mostra agência/número e envia identificador, sem dispensar as validações no servidor. Não altera menu ou rotas compartilhadas.
- **Cuidados:** referência financeira deve deduplicar os efeitos e participar da transação do chamador. Não tratar login como Cliente ID numérico; não aceitar renda/histórico ou comprovação documental fabricados pelo navegador. Não implementar F4 para acionar parcelas: executor automático continua pendente por decisão do usuário. Template Method existente permanece intacto.
- **Pendências externas:** [registro do integrante 2](../cadastro/pendencias-integracao-integrante2.md), P01-P06. Incluem acesso de novo cliente, suporte operacional a subtipo/saque, identidade canônica e navegação/permissões centrais. Fontes de referências/documentos e política/dados da análise também seguem sem definição. O PDF local agrupa as solicitações por responsável. Nenhum dos arquivos de código dos responsáveis foi alterado.
- **Verificação desta entrega:** 574 testes Java/84 suítes, 86 testes React/21 arquivos, TypeScript e build aprovados. Não comprova fluxo ponta a ponta com provedores ausentes, PostgreSQL ou uso real do navegador. O teste novo de composição usa adaptadores reais e colaboradores externos simulados.

Integração concluída apenas para as ligações disponíveis previstas na lista aprovada. F5/F9 não estão declaradas completas ponta a ponta. O relatório próprio detalha os arquivos alterados, os testes, a correspondência com os modelos e cada limitação.
