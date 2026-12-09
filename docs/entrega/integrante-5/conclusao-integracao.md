# Conclusão de integração do Integrante 5

**Caio Mathews de Farias Ferreira · Integrante 5 · 09/12/2026**

O enunciado `Atividade 2026 02 - Integrante 5 ( Caio Mathews).docx.pdf` contém 10 páginas, com protótipos nas páginas 3–4, 7 e 10. As decisões complementares vigentes constam nas [especificações de F004](../../agendamentos/funcionalidades/F004.md), [F008](../../favoritos/funcionalidades/F008.md) e [F014](../../documentacaobancaria/funcionalidades/F014.md).

O repositório começou no commit `99d822d`, com status limpo e diffs de trabalho e staged vazios. O relatório anterior do [Integrante 5](../../agendamentos/integracao-integrante5.md), o [consolidado do grupo](../../pendencias-integracao-grupo.md) e a [passagem do Integrante 3](../integrante-3/conclusao-integracao.md) foram confrontados com o código e preservados. O [AGENTS.md](../../../AGENTS.md), as orientações locais em `.agents/skills`, as especificações, os modelos e as passagens pertinentes em `docs/` orientaram a revisão. Os anexos A.5 e A.7 citados no PDF não acompanham a atividade. Permanecem as decisões registradas de usar o catálogo operacional e datas ISO na API, com exibição brasileira.

## F004 · Agendamento e recorrência de pagamentos · PDF págs. 1–4

| Regra do PDF | Implementação | Situação e evidência |
| --- | --- | --- |
| RN1 · Data futura e ajuste de dia útil | `RegraRecorrencia` e calendário reutilizado da F003 | Implementado e validado em BDD/testes de domínio para o calendário disponível. Feriados locais adicionais dependem de G28. |
| RN2 · Avulso, recorrência e término | `PedidoAgendamento`, `RegraRecorrencia`, `FormularioPagamento` | Implementado e validado por cenários de recorrência, quantidade e data-limite. O calendário preserva o dia nominal de séries mensais. |
| RN3–4 · Saldo e limite na execução | `AgendamentoServico`, `ExecutorAgendamentos`, `ExecucaoTransferenciaAgendada`, `ExecucaoBoletoAgendado`; limites vigentes em F002/F007 | Implementado e validado. HTTP → F004 → varredura → F002 → saldo das duas contas e histórico, com Pix e transferência no PostgreSQL isolado. A F003 validou programação e débito único de boleto em H2 usando catálogo de teste. As regressões financeiras cobrem recusas por saldo e limites. |
| RN5 · Retentativas, aviso e continuidade da série | `ProcessamentoAgendamentoServico`, `PoliticaTentativas`, adaptador do aviso interno F012 e tabelas de ocorrências/tentativas | Validado em BDD e testes de integração. O fluxo F003 → F004 com o catálogo de teste e conta sem saldo completou três tentativas, terminou sem débito ou liquidação e registrou um único aviso interno. |
| RN6 · Editar ocorrência sem alteração de execução confirmada | `AgendamentoServico.alterar`, `OcorrenciaExecucao`, tela de edição | Implementado e validado por testes de edição, histórico e imutabilidade. Alteração válida conserva o escopo da ocorrência. |
| RN7 · Cancelar ocorrência e encerrar série | Comandos de domínio, bloqueio JPA e confirmação na interface | Implementado e validado em testes de calendário e estado, incluindo preservação do dia corrente ao encerrar série. |
| RN8 · Estado, tentativas e referência da transação | `AgendamentoAplicacaoServico`, projeções, JPA e `DetalheAgendamento` | Implementado e validado por consulta HTTP à ocorrência efetivada, referência persistida, proteção de titularidade e testes React de histórico. Pix e transferência levam ao comprovante operacional quando executados. |

O formulário enviava um destino livre, enquanto a F002 exige tipo da chave Pix ou ISPB, agência e conta. A criação e a edição usam os formatos já publicados pela F002. O controlador valida esses formatos com o mesmo interpretador do executor e usa `LinhaDigitavel` da F003 para entrada manual de boleto. O histórico preserva os dados antigos. Valores legados que nunca identificaram um destino financeiro precisam ser corrigidos pelo titular. A resposta HTTP continua com os mesmos campos e tipos.

## F008 · Cadastro e edição de favoritos · PDF págs. 5–7

| Regra do PDF | Implementação | Situação e evidência |
| --- | --- | --- |
| RN1–2 · Dados mínimos e apelido único por titular | `FavoritoServico`, objetos de valor e unicidade no banco | Implementado e validado em domínio, JPA e formulário. |
| RN3–4 · Validar o destino e impedir duplicidade | `DestinoFavoritoIntegracao`, conta/chave da F002/F001 e identidade canônica do destino | Implementado e validado contra dados bancários reais do banco de teste e em testes de resolução Pix. A origem externa DICT é uma dependência do cadastro F001. |
| RN5 · Edição/remoção independentes das transações | `TransferenciaFavoritoServico` e comprovante imutável da F002 | Implementado e validado. Prévia e transferência usam a conta real, e a repetição mantém um único débito. |
| RN6 · Invalidar quando o destino deixa de existir e exigir revalidação | Consulta de destino do servidor e persistência da invalidade | Implementado e validado. O cenário HTTP com destino inexistente verifica o estado em nova requisição. Testes cobrem revalidação, resultado antigo e indisponibilidade. |
| RN7 · Remover logicamente | `Favorito.remover`, repositório e confirmação na tela | Implementado e validado em domínio e JPA, com histórico e reutilização do apelido preservados. |

O fluxo de transferência já estava ligado ao serviço financeiro e foi confirmado na base atual. A alteração de produção da F008 nesta execução é a inclusão de sua autorização no recurso central. A sessão continua definindo o titular no servidor.

## F014 · Extrato e segunda via · PDF págs. 8–10

| Regra do PDF | Implementação | Situação e evidência |
| --- | --- | --- |
| RN1–2 · Datas válidas e janela de 12 meses | `PeriodoExtrato`, `FormularioExtrato`, fuso de São Paulo | Implementado e validado em BDD/React, incluindo par de datas, período inválido e fronteira inclusiva. |
| RN3 · Tipos e natureza iguais na prévia e no arquivo | `TransacoesDocumentoIntegracao`, catálogo `TipoLancamento` e `pedidoAplicado` | Implementado e validado. `BOLETO` já vem da fonte operacional, com teste de catálogo/lançamento e rótulo e filtro na UI. A lista depende dos tipos efetivamente publicados. |
| RN4–5 · Protocolo, histórico, conteúdo, PDF e CSV | `SolicitacaoEmissaoServico`, `EmissorArquivo`, JPA de solicitação/arquivo, tela de histórico | Implementado e validado por testes de geração, persistência e download. O CSV protege células contra fórmulas. |
| RN6 · Mascarar documento e conta da contraparte | `ContraparteDocumento` e comprovante original consultado em lote | Implementado e validado para os dados históricos fornecidos pela F002. Os testes cobrem pagador, recebedor, referências curtas e acesso a outra conta. |
| RN7 · Segunda via com retrato original, sem alterar a operação | `TransacoesDocumentoIntegracao.comprovante` e geração de segunda via | Pix, transferências e boletos com retrato da conta pagadora. A integração de boleto usa a própria referência exibida no extrato. |
| RN8 · Disponibilidade, novo pedido e descarte | `SolicitacaoEmissao.disponivel`, descarte em `DocumentoConfiguracao` e download autorizado | Implementado e validado por testes de janela, descarte idempotente e proteção de download. Prazo padrão de 30 dias. |

A F014 consome as fontes existentes de contas, lançamentos e comprovantes da F002. A validação no navegador encontrou HTTP 500 ao baixar um extrato recém-gerado. A consulta por identificador devolvia a coleção JPA de tipos sem carregá-la, e o D5 encerra a sessão de persistência antes da conversão para o domínio nesse GET. O repositório passou a carregar os filtros nessa consulta com `@EntityGraph`, padrão já usado no projeto. A consulta de histórico continua lendo projeções. O React agora exibe nomes legíveis para os tipos operacionais e preserva seus códigos nos filtros da API.

## Pendências anteriores e integrações

| Identificador | Resultado comprovado e próxima ação |
| --- | --- |
| G01 / P05 / I1-INT-008 · Identidade operacional | Adaptadores das três funcionalidades usam `IClienteOperacoesConsulta`. A implementação já reconhece vínculo de cadastro provisionado e mantém os logins anteriores. Sessão e isolamento foram validados com contas de teste. A passagem do Integrante 2 registra validação de provisionamento para novos cadastros. Uma repetição dessa jornada com os três consumidores do Integrante 5 permanece como aceite de implantação. |
| G02 · Permissões centrais | Implementação entregue e validada no endpoint central para papel permitido, papel sem permissão e sessão ausente. `agendamento`, `favorito` e `solicitacaoEmissao` são campos adicionais. Regressões dos endpoints próprios e da permissão de boleto também passaram. |
| G13 · Limites após carência | A F002 reutiliza `LimitesConta.efetivar` no adaptador financeiro ao consultar os valores vigentes, independentemente da tela de F007. A suíte de limites e suas regressões financeiras passou. |
| G17–G19 · Fontes externas de chave Pix | A F004 e a F008 consomem vínculos ativos persistidos via F002/F001. O teste de Pix usa vínculo real no banco de teste. Cadastro no DICT e confirmação externa são responsabilidades da origem e exigem seus provedores de implantação. |
| G22/G25 / I1-INT-002 / P7 · Despacho F004 | Implementação já presente, com um `IExecucaoPagamento` no Spring. A correção desta execução conecta o formato do formulário à F002. O despacho para F002 foi validado no PostgreSQL e o de boleto na F003 com catálogo de teste em H2. |
| G23/G24 / I1-INT-004 / P5 · Fonte de boleto e aviso de rejeição | F003 já fornece adaptador de catálogo e aviso interno. Regressão usa catálogo de teste, incluindo aviso ao beneficiário, recurso e liquidação pelo executor. A implantação exige catálogo de cobrança autorizado e dados válidos das partes. |
| G26 / P6 · Boleto no extrato | O código atual grava `BOLETO` em F002 e F014 consome o tipo. Regressões de catálogo, lançamento e seleção no frontend preservadas. |
| G27 · Segunda via de boleto | A liquidação guarda o retrato da conta pagadora. A consulta F014 cruza o pagamento, o lançamento da conta e os dados originais do título. Boletos antigos sem o retrato preservado continuam com o comprovante da F003. Uma reemissão desses registros pela F014 depende de uma fonte histórica. |
| G28 · Feriados locais | A F004 reutiliza a política financeira da F003. O grupo precisa fornecer o calendário local aplicável à implantação. O critério de validação é cobrir cada feriado adicional com a data efetiva nas duas direções permitidas. |
| G30 · Implantação | Suítes e integrações locais executadas com dados de teste. A equipe precisa repetir o roteiro com catálogo, identidades e calendário do ambiente de entrega. |

O teste integrado cobre a sequência completa de retentativas de boleto. A reemissão de boleto na F014 usa o contrato de leitura documentado na [especificação F014](../../documentacaobancaria/funcionalidades/F014.md).

## Arquivos desta execução

Os caminhos abaixo são relativos ao repositório. A execução não alterou arquivos de autoria exclusiva de outro integrante. F002, F003, F007 e F012 foram consumidas pelos contratos existentes. Os dois arquivos de autenticação são compartilhados.

| Autoria | Arquivo | Motivo |
| --- | --- | --- |
| Próprio | `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/AgendamentoControlador.java` | Validar destinos do executor na criação e quando o destinatário é alterado. |
| Próprio | `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/AgendamentoContextoTest.java` | Exercitar cadastro por API, requisição inválida, Pix/transferência na data, efeitos persistidos, repetição e titularidade. |
| Próprio | `ui-frontend/src/main/react/src/app/agendamentos/agendamento/FormularioPagamento.tsx` | Capturar dados operacionais de Pix, transferência e boleto e preencher a edição. |
| Próprio | `ui-frontend/src/main/react/src/app/agendamentos/agendamento/DetalheAgendamento.tsx` | Exibir destinatário sem prefixos de transporte e ligar comprovante de Pix/transferência à F002. |
| Próprio | `ui-frontend/src/main/react/src/app/agendamentos/agendamento/Agendamento.test.tsx` | Conferir os destinos enviados conforme o contrato financeiro. |
| Próprio | `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/favoritos/favorito/FavoritoContextoTest.java` | Comprovar autorização central das três funcionalidades, negativa por papel e compatibilidade de boleto. |
| Próprio | `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/ISolicitacaoEmissaoRepositorioJpa.java` | Carregar os tipos persistidos no extrato antes de encerrar a consulta JPA. |
| Próprio | `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/documentacaobancaria/solicitacaoemissao/DocumentoContextoTest.java` | Reproduzir e verificar a consulta e o download em requisições separadas, incluindo recusa para outro titular. |
| Próprio | `ui-frontend/src/main/react/src/app/documentacaobancaria/solicitacaoemissao/documento.api.ts` | Exibir rótulos legíveis de tipos de lançamento sem mudar os códigos da API. |
| Compartilhado | `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/seguranca/AutenticacaoControlador.java` | Consultar as permissões nos três serviços de domínio existentes conforme o padrão D5. |
| Compartilhado | `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/seguranca/AutenticacaoRecurso.java` | Publicar três campos adicionais para o menu, preservando os campos existentes. |
| Próprio | `docs/agendamentos/funcionalidades/F004.md` | Atualizar formatos de destino e contratos efetivamente conectados. |
| Próprio | `docs/favoritos/funcionalidades/F008.md` | Documentar a autorização central e preservar a referência à API anterior. |
| Próprio | `docs/documentacaobancaria/funcionalidades/F014.md` | Documentar autorização central, tipo de lançamento boleto e limite da fonte de segunda via. |
| Próprio | `docs/entrega/integrante-5/conclusao-integracao.md` | Consolidar diagnóstico, execução, validação e pendências. |

Os artefatos temporários de evidência ficam em `../tmp/entrega5-atual`, fora da árvore Git. Incluem as páginas renderizadas do PDF, logs, build, capturas, roteiro Playwright e dados da instância descartável. A revisão percorreu as camadas existentes e conferiu os modelos próprios do projeto. A alteração de integração dispensou novos agregados, mudanças de esquema e dependências.

## Validação

| Camada | Execução | Evidência e limite |
| --- | --- | --- |
| Java | `mvn -o -pl ui-backend -am test` com JBR 25.0.4 e cache local | **710 testes em 109 suítes**, zero falhas, erros ou ignorados. A compilação e os testes passaram nos 17 módulos do reator até o backend. Inclui BDD com colaboradores simulados, JPA e regressões F002, F003, F007 e de avisos internos. |
| PostgreSQL 18 isolado | `mvn -o -pl ui-backend -am test -Dtest=AgendamentoContextoTest,FavoritoContextoTest,DocumentoContextoTest -Dsurefire.failIfNoSpecifiedTests=false -Dcesbank.test.datasource.url=jdbc:postgresql://127.0.0.1:55436/postgres -Dcesbank.test.datasource.username=integrante5_test` | **15 testes aprovados** após a correção F014. O teste de download reproduziu HTTP 500 antes do ajuste e passou depois, com filtros persistidos e recusa à conta alheia. A rodada anterior incluiu as regressões H2 `BoletoIntegracaoContextoTest` e `ExecucaoTransferenciaAgendadaContextoTest`. |
| Frontend | Em `ui-frontend/src/main/react`, `node node_modules/typescript/bin/tsc -b`, `node node_modules/vite/bin/vite.js build --outDir <pasta-temporária>` e `node node_modules/vitest/vitest.mjs run --maxWorkers=1 --testTimeout=20000` | TypeScript e build aprovados. **103 testes React em 27 arquivos** aprovados. Os testes React isolam a resposta da API quando apropriado. |
| Navegador, API e banco | `node ../tmp/entrega5-atual/validar-navegador.cjs` com build servido localmente, Edge, Tomcat real e banco de teste separado no mesmo PostgreSQL | Login e menu, cadastro/edição/cancelamento F004, cadastro/transferência/remoção F008 e extrato com filtros de transferências e débitos, download de PDF/CSV, segunda via CSV e novo download F014. Consulta SQL confirmou ocorrência cancelada, favorito removido logicamente e três arquivos gerados com bytes persistidos. |
| Visual e arquivos | Capturas em 1360 × 950 e 390 × 844, comparadas com as págs. 3–4, 7 e 10. PDF do extrato renderizado e inspecionado com Poppler. CSV e PDF conferidos contra movimentação, filtros e mascaramento. | Foi observada a disposição em colunas e seu empilhamento, estados da lista, edição, filtros, download e histórico. O Cesbank usa seu menu e estilo atuais, a F004 mostra o histórico por série, e a tabela do extrato tem rolagem horizontal no celular. A aparência do seletor de data segue o navegador. |
| Modelos | `mvn -o -q exec:java -f .agents/skills/validar-modelo/scripts/pom.xml "-Dexec.args=validate --input <arquivo>"` | Context Mapper 6.12.0 aprovou os cinco CML testados, incluindo raiz, compartilhado e os três subdomínios do Integrante 5. O validador verifica sintaxe. |

O ambiente de execução inicialmente restringiu a leitura de dependências locais. As repetições com acesso ao cache e aos binários já instalados permitiram completar os testes, sem baixar bibliotecas. O banco temporário foi criado para a execução e encerrado após as verificações. Os logs principais são `java-entrega.log`, `postgres-final.log`, `frontend-final.log`, `build.log`, `cml.log`, `navegador-final.log`, `postgres-navegador.log` e `f014-repro.log`. O inventário de `docs/` fica em `docs-inventario.csv`.

O Git permaneceu no commit `99d822d`, com stage vazio. `git status --porcelain=v1 -uall` listou 14 arquivos modificados e este relatório novo. `git diff --check` e `git diff --cached --check` passaram. A configuração local do Git emitiu avisos de conversão LF/CRLF.

## Como executar e testar

O teste `AgendamentoContextoTest#boletoSemSaldoEsgotaTentativasSemLiquidarEConfirmaUmUnicoAviso` programa o boleto pela API F003 e aciona o executor com horário controlado. A consulta F004 confirma o histórico e a falha definitiva na terceira tentativa. Varreduras repetidas preservam o estado e registram um único aviso. A rodada conjunta de F003, F004, F008 e F014 passou em 19 testes com H2. As suítes de contexto de F004, F008 e F014 passaram em 16 testes com PostgreSQL 18 isolado.

Na rodada seguinte, o teste `DocumentoContextoTest#reemiteBoletoEmPdfECsvComDadosOriginaisDaLiquidacao` liquidou um boleto, localizou o lançamento no extrato e baixou a segunda via em CSV e PDF. A alteração posterior do nome da conta pagadora manteve o nome original nos documentos. O teste também cobriu a recusa para a conta errada, a ausência do retrato em um pagamento legado e a preservação do saldo e do comprovante da F003. As três suítes de contexto passaram em **17 testes com PostgreSQL 18 isolado**.

```powershell
mvn -pl ui-backend -am test '-Dtest=AgendamentoContextoTest,BoletoIntegracaoContextoTest,FavoritoContextoTest,DocumentoContextoTest' '-Dsurefire.failIfNoSpecifiedTests=false'
```

1. Prepare um PostgreSQL local para o desenvolvimento conforme o [README](../../../README.md). Com JDK 25 e Maven, inicie o backend na porta 8080 com o perfil local ou use o ambiente isolado de teste documentado no AGENTS.md. Para boletos, configure uma fonte de cobrança da [F003](../../operacoesbancarias/funcionalidades/F003.md). Habilite o executor F004 no ambiente de verificação automática com `cesbank.agendamentos.ativo=true`.
2. Em `ui-frontend/src/main/react`, execute `npm run start` e entre com uma conta autorizada. A UI usa `GET /backend/autenticacao`, sessão por cookie e CSRF nas requisições de escrita. Para teste manual via API, autentique com HTTP Basic nesse endpoint, guarde os cookies e envie `X-XSRF-TOKEN` nas requisições de escrita.
3. Em **Serviços → Agendamentos**, selecione origem, tipo, destinatário, valor e data futura. Confira a ocorrência, edite ou cancele antes da execução. Para Pix e transferência, consulte o histórico depois da data de execução e abra o comprovante registrado. Via API, use `GET /backend/agendamentos/agendamento/inclusao`, `POST /backend/agendamentos/agendamento/programar` e `GET /backend/agendamentos/agendamento/{id}/visualizacao`. A especificação F004 contém o JSON e as rotas de edição e cancelamento.
4. Em **Serviços → Favoritos**, cadastre por Pix ou dados bancários, revalide, transfira e remova. Via API, use `/backend/favoritos/favorito` com `GET /pesquisa`, `POST /cadastrar` e `POST /{id}/revalidar` ou `/{id}/remover`. A transferência por favorito resolve o destino no servidor e exige nova conferência se houver mudança.
5. Em **Serviços → Extrato e comprovantes**, aplique filtros, exporte PDF/CSV e consulte **Documentos gerados**. Para uma transferência efetivada, informe sua referência na seção de segunda via. Via API, use `/backend/documentacaobancaria/solicitacao-emissao` com `POST /visualizar-extrato`, `/exportar` e `/segunda-via`, `GET /pesquisa` e `GET /{id}/arquivo`. A especificação F014 contém os corpos e o formato do download.
