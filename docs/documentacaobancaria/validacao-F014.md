# F014 — Implementação, testes e pendências

## Atualização de integração — 05/12/2026

Estado atual, alterações por arquivo, validações e dependências estão no [relatório de integração do integrante 5](../agendamentos/integracao-integrante5.md). As seções anteriores à integração, preservadas abaixo, registram o estado histórico da entrega original; as pendências já resolvidas nesta integração são discriminadas no relatório atualizado.

## Escopo e processo

Funcionalidade 3 do Integrante 5, conforme PDF, páginas 8–10, AGENTS.md e docs/. Implementação assistida por IA nesta conversa. Funcionalidades 1 e 2 preservadas no estado do commit 129fcc4. Não houve commit ou push desta entrega.

As nove etapas têm artefatos: F014.md; solicitacao-emissao.feature; projeto.cml validado; domínio; Cucumber/Mockito; projeto.dbml; infraestrutura JPA e testes; aplicação/REST; React e testes. Os testes foram desenvolvidos após o domínio conforme a ordem do professor; não se declara TDD integral.

## Refatoração Decorator — 05/12/2026

Escopo aprovado pelo integrante 5: somente a codificação de células CSV da F014, em oito arquivos próprios (três existentes e cinco novos). A regra RN005 e a saída dos arquivos permanecem as mesmas. Não há novas dependências, alteração de contrato público, banco, domínio, rotas ou frontend. Agendamentos, favoritos e arquivos de outros integrantes não fazem parte desta refatoração.

Participantes do padrão:

| Papel | Participante | Responsabilidade |
|---|---|---|
| Componente | ICodificadorCelulaCsv | Contrato codificar(String). |
| Componente concreto | CodificadorCelulaCsv | Delimitar a célula com aspas e duplicar aspas internas, preservando separadores, quebras e caracteres. |
| Decorador base | CodificadorCelulaCsvDecorador | Guardar o componente envolvido, validar nulidade e delegar a chamada. |
| Decorador concreto | CodificadorCelulaCsvSeguro | Acrescentar a proteção existente contra fórmulas antes de delegar a codificação. |
| Consumidor | EmissorArquivo | Usar a composição para cada célula do CSV de extrato ou segunda via. |

O componente concreto e o decorador base implementam ICodificadorCelulaCsv; o decorador concreto herda esse mesmo contrato. A composição padrão é `new CodificadorCelulaCsvSeguro(new CodificadorCelulaCsv())`: primeiro proteger o texto, depois escapar e delimitar a célula, por último devolver a saída do componente envolvido sem recodificá-la. Encadear a proteção novamente não duplica o apóstrofo nem as aspas. O componente concreto pode ser usado isoladamente para codificação CSV; na emissão da F014, a proteção continua obrigatória na composição padrão.

O construtor público sem argumentos de EmissorArquivo, seu contrato IEmissorArquivo e a configuração de injeção existente foram preservados. Um construtor com visibilidade de pacote permite fornecer a composição sem ampliar a API pública do emissor. Não se acrescentaram cache, novas tentativas, logs ou responsabilidades financeiras para justificar outros decoradores.

Processo: revisão da especificação e do plano aprovado, teste de caracterização dos bytes do CSV aprovado antes da extração, refatoração da infraestrutura e testes de regressão. CML, DBML, Gherkin, domínio, backend e frontend existentes continuam aplicáveis: esta mudança interna não altera conceitos de domínio, persistência, regras de negócio ou fluxos de usuário. Não foi necessário editar os artefatos dessas etapas.

Validação específica: comparação integral de um CSV conhecido em UTF-8 com BOM e CRLF; casos de aspas, separador, quebras, acentos, vazio, espaços e fórmulas; delegação única e ordem da proteção; composição de decoradores; propagação de falha e rejeição de nulos. Os testes existentes de PDF paginado, segunda via, mascaramento e extrato vazio são mantidos.

Resultado desta refatoração: compilação Java e suíte Maven até ui-backend aprovadas, com 532 testes em 78 suítes, zero falhas, erros ou ignorados. Desse total, 59 testes são de F014, 52 de F004 e 32 de F008. Foram acrescentados 19 casos na classe CodificadorCelulaCsvTest e um teste de comparação integral do CSV em EmissorArquivoTest. Comando: `mvn -o -pl ui-backend -am test`, usando o cache Maven e o agente Mockito locais já instalados. A execução inicial no sandbox não conseguiu ler um JAR do cache; a execução com acesso autorizado foi concluída com sucesso. Nenhuma dependência foi baixada. Frontend não foi alterado nem revalidado nesta refatoração Java. Conferência de git status/diff restrita aos oito arquivos aprovados e git diff --check sem erros; sem commit ou push. As pendências de integração já documentadas permanecem.

## 1 — Requisitos do professor e PDF

| Regra | Implementação e evidência |
|---|---|
| RN1 — Período válido | PeriodoExtrato exige par de datas e ordem; datas ausentes usam intervalo efetivo de 12 meses. BDD, testes de domínio e formulário. |
| RN2 — Máximo de 12 meses | Intervalo e início dentro da janela permitida, com limites inclusivos e ano bissexto. Não restringe a idade da operação para segunda via. Domínio e navegador. |
| RN3 — Tipos/natureza e mesmos filtros | Tipos fornecidos pela integração; crédito/débito opcionais. Visualização e emissão aplicam o mesmo FiltroExtrato. A tela exporta os filtros devolvidos pela visualização, sem usar alterações ainda não aplicadas no formulário. BDD, domínio e React. |
| RN4 — Solicitação registrada | UUID/protocolo único, cliente autenticado, conta, instante, filtros, formato, tipo e situação persistidos. Falha de consulta/geração depois da aceitação fica no histórico como FALHADA, sem mensagem externa sensível nem arquivo fictício. JPA e HTTP. |
| RN5 — PDF/CSV e conteúdo | Gerador próprio da funcionalidade usa PDFBox e CSV UTF-8. Inclui período, conta, total, filtros, lançamentos e dados originais de comprovante. PDF pagina e preserva acentos/último lançamento; CSV escapa aspas/quebras/separador e protege textos contra fórmulas. Arquivo vazio de movimentos continua contendo metadados e total zero. Testes reais de arquivo. |
| RN6 — Mascaramento | ContraparteDocumento mascara documento e trunca conta antes de responder ao navegador e ao gerador, inclusive na segunda via. Valores curtos são ocultados integralmente para não revelar a referência completa. BDD, PDF/CSV, HTTP e downloads do navegador. |
| RN7 — Segunda via imutável | Contrato somente de leitura fornece o retrato original da conta/operação. Cada emissão tem novo arquivo/protocolo e indicação SEGUNDA VIA, mantendo data original, valor, situação e autenticação; dados de terceiros continuam mascarados. Não escreve na transação financeira. BDD, domínio, arquivo e navegador com operação de 2020. |
| RN8 — Banco, prazo e descarte | Arquivo binário fica no banco, com metadados e histórico. Download reutiliza conteúdo enquanto válido, não gera outra emissão. A partir da expiração retorna HTTP 410; rotina própria descarta bytes preservando linhas/metadados. BDD, domínio, JPA e HTTP. |

Decisões confirmadas pelo usuário: catálogo de tipos vindo da integração na ausência do Anexo A.5; natureza crédito/débito; API ISO e exibição brasileira na ausência do Anexo A.7; datas vazias usam últimos 12 meses; prazo coerente adotado em 30 dias configuráveis, com descarte do conteúdo e preservação do histórico.

DDD, CQRS, SPIs, bases D5, português e @NullMarked. Cada agregado tem uma entidade raiz: SolicitacaoEmissao guarda histórico/validade e referencia ArquivoGerado, que guarda os bytes e seu descarte. Solicitações e arquivos não têm escrita/exclusão genérica autorizada. Pesquisa usa Consulta e projeção JPQL com cliente imposto pelo servidor, sem carregar bytes ou entidades na listagem. Domínio não usa Spring/JPA.

## 2 — Simplicidade

Dois agregados correspondem aos dois ciclos de vida exigidos: o arquivo pode perder o conteúdo enquanto a solicitação continua no histórico. Não foram criados conta, saldo, lançamento ou transação financeira. Não há fila, microsserviço ou geração assíncrona; consulta e emissão são síncronas, com falha registrada quando aplicável.

O descarte usa ScheduledTaskRegistrar próprio, gerenciado pelo Spring, em transação e lotes de até 100 solicitações por varredura. Não habilita agendamento global nem altera executores das outras funcionalidades. O prazo é verificado também no download, sem depender do instante da próxima varredura. Lotes são proteção operacional, não limite de lançamentos do extrato.

JSON de download contém base64 para reutilizar chamarApi, sessão e reautenticação, sem alterar o helper compartilhado. O navegador reconstrói os bytes e baixa o arquivo. Dinheiro na visualização é texto decimal exato para não perder centavos no JavaScript. CSV mantém decimal com ponto; datas/valores de exibição no PDF e interface seguem o padrão brasileiro.

## 3 — Preservação dos colegas

Somente arquivos de documentacaobancaria foram criados/alterados, com uma exceção expressamente autorizada pelo usuário: inclusão exclusiva de org.apache.pdfbox:pdfbox:3.0.8 em infraestrutura/pom.xml. O bloco não altera dependências ou código existentes. A versão/dependência foi conferida na [documentação oficial do PDFBox](https://pdfbox.apache.org/3.0/getting-started.html).

Nenhum arquivo de agendamentos, favoritos, cadastro, crédito ou outro colega foi alterado. Autenticação, menu, rotas centrais e modelos compartilhados foram preservados. A suíte completa passou com os testes preexistentes. Isso comprova o escopo e as verificações executadas; as integrações reais abaixo ainda precisam ser conectadas/testadas.

## Resultado das verificações

- **Java:** 212 testes aprovados, sem falhas, erros ou ignorados; **39 de F014**: 19 de domínio (9 cenários Cucumber), 2 de aplicação, 8 de infraestrutura/geração/pesquisa e 10 de backend/inicialização.
- **Interface:** 50 testes aprovados, sendo **9 de F014**; TypeScript aprovado.
- **Build:** entrada principal e entrada isolada F014 compiladas, 437 módulos e 19 arquivos. Reutilizada a alternativa WebAssembly de F004 devido ao bloqueio nativo do Windows, sem mudar configuração do frontend. Minificação desativada somente nessa configuração temporária de validação.
- **Modelo:** Context Mapper confirmou `has been validated without errors` no CML de documentacaobancaria. DBML e mapeamentos conferidos; testes relacionais em H2. PostgreSQL com integrações reais não foi validado.
- **Arquivos reais:** PDF de 15 páginas com 100 lançamentos, comprovante e CSV gerados nos testes. Conteúdo lido por PDFBox e conferido; páginas renderizadas com Poppler e inspecionadas. CSV lido e validado quanto a campos, filtros, valores e mascaramento. Dados exclusivamente fictícios.
- **Navegador:** filtros, visualização, PDF/CSV baixados, segunda via antiga, histórico, arquivo expirado indisponível, download repetido com bytes idênticos, recarga e largura móvel de 390 px aprovados. Sem erros JavaScript nem rolagem horizontal da página; tabela tem rolagem própria.

No teste de navegador, APIs/identidade/contas/transações são simuladas fora do projeto. Os arquivos são emitidos pela classe Java EmissorArquivo do projeto. Isso testa telas/downloads/gerador, não constitui validação de integração com contas reais nem persistência real através da prévia. A persistência é testada separadamente com JPA/H2.

Logs fora do repositório: ../tmp/f014-dominio.log, f014-infraestrutura.log, f014-java.log, f014-frontend.log, f014-build.log e f014-navegador.log. Exemplos dos testes em infraestrutura/target/f014-qa; capturas/downloads do navegador em ../tmp/qa-f014. Foram baixadas somente dependências ausentes do PDFBox; demais ferramentas/dependências foram reutilizadas.

## Pendências de integração

| Contrato/exportação | Responsável/fonte necessária |
|---|---|
| IClienteDocumentoConsulta | Identidade: cliente associado à sessão, sem assumir que nome de login é identificador de cliente. |
| IContaDocumentoConsulta | Operações bancárias: confirmar conta própria e fornecer identificação de exibição. |
| ITransacoesDocumentoConsulta | Operações bancárias: catálogo oficial de tipos, lançamentos filtráveis da conta própria e retrato preservado do comprovante original. Contrato somente de leitura. |
| rotasDocumentos e SolicitacaoEmissaoAutorizacoes | Registro autorizado nas rotas protegidas, menu e recurso de autenticação compartilhados. |
| Anexos A.5/A.7 | Conferência futura das listas/formato oficiais quando fornecidos; padrão provisório foi autorizado pelo usuário. |

Sem os adaptadores, o backend informa integração pendente e não inventa dados. A implementação local está concluída e validada; **o fluxo real integrado ainda não está concluído**. Não se declara 100% do sistema pronto enquanto essas dependências persistirem.

## Configuração e como testar

| Propriedade | Padrão |
|---|---|
| cesbank.documentacao.prazo-dias | 30 |
| cesbank.documentacao.expiracao-ativa | true |
| cesbank.documentacao.varredura-segundos | 60 |

Com Java 25 e Maven, executar na raiz `mvn -pl ui-backend -am test`. Neste computador, usaram-se o Java existente do IntelliJ, Maven/cache em .m2 e o agente Mockito já instalado, em modo offline após obter a biblioteca autorizada.

No diretório ui-frontend/src/main/react: `node node_modules/typescript/bin/tsc -b` e `node node_modules/vitest/vitest.mjs run`. A configuração de apoio para este Windows e o WebAssembly reaproveitado estão em ../tmp/f004-ferramentas, relativo à raiz do repositório.

### Prévia isolada das telas

O apoio está fora do código do projeto, em ../tmp/f014-ferramentas. A tela mostra aviso permanente de dados fictícios e APIs simuladas. Não faz parte do commit e não acessa o backend real. Históricos/arquivos da prévia ficam somente em memória e reiniciam com seu servidor.

Depois da compilação de apoio, iniciar na raiz `node ../tmp/f014-ferramentas/revisar-f014.cjs` e abrir http://127.0.0.1:4214/. Quando iniciado no próprio terminal, encerrar com Ctrl+C. O apoio usa o Java/gerador.args com o classpath dos testes já compilados, sem instalar outra biblioteca no projeto.

1. Usar conta1; informar 01/11/2026 a 30/11/2026; selecionar PIX e Débito; aplicar filtros.
2. Exportar PDF e CSV; conferir um lançamento, dados mascarados e filtros no arquivo.
3. Emitir segunda via de t1/t2 ou de t-antiga (operação de 2020), em PDF ou CSV.
4. Abrir Documentos gerados, consultar detalhes e baixar novamente o mesmo arquivo. A solicitação expirada de exemplo fica sem download.
5. Conferir a tela em largura móvel. Alterações no formulário só entram na exportação depois de aplicar os filtros novamente.

Repetir o roteiro automatizado: `node ../tmp/f014-ferramentas/navegador-f014.cjs`. A compilação usa compilar-f014.mjs e os recursos locais de F004. A prévia é apenas apoio de revisão; integração real continua pendente.

## Arquivos desta entrega

77 arquivos: 75 novos e dois existentes alterados. O POM é a exceção autorizada; a auditoria verificou que todas as outras dependências/configurações permanecem iguais à base 129fcc4.

- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissaoAplicacaoServico.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissaoConsulta.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissaoProjecao.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/documentacaobancaria/solicitacaoemissao/package-info.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/documentacaobancaria/solicitacaoemissao/spi/ISolicitacaoEmissaoAplicacaoRepositorio.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/documentacaobancaria/solicitacaoemissao/spi/package-info.java` — novo
- `aplicacao/src/test/java/br/com/cesbank/cesbank/aplicacao/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissaoAplicacaoServicoTest.java` — novo
- `docs/documentacaobancaria/funcionalidades/F014.md` — novo
- `docs/documentacaobancaria/projeto.cml` — existente alterado
- `docs/documentacaobancaria/projeto.dbml` — novo
- `docs/documentacaobancaria/validacao-F014.md` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/arquivogerado/ArquivoGerado.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/arquivogerado/ArquivoGeradoIdentificador.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/arquivogerado/ArquivoGeradoServico.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/arquivogerado/FormatoArquivo.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/arquivogerado/package-info.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/arquivogerado/spi/IArquivoGeradoRepositorio.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/arquivogerado/spi/package-info.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/ArquivoExpiradoExcecao.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/ComprovanteOriginal.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/ContaDocumento.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/ContraparteDocumento.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/DocumentoParaEmissao.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/FiltroExtrato.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/LancamentoDocumento.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/NaturezaLancamento.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/PedidoExtrato.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/PedidoSegundaVia.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/PeriodoExtrato.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/SituacaoEmissao.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissao.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissaoAutorizacoes.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissaoIdentificador.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissaoServico.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/TipoEmissao.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/package-info.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/spi/IClienteDocumentoConsulta.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/spi/IContaDocumentoConsulta.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/spi/IEmissorArquivo.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/spi/ISolicitacaoEmissaoRepositorio.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/spi/ITransacoesDocumentoConsulta.java` — novo
- `dominio-documentacaobancaria/src/main/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/spi/package-info.java` — novo
- `dominio-documentacaobancaria/src/test/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissaoServicoTest.java` — novo
- `dominio-documentacaobancaria/src/test/java/br/com/cesbank/cesbank/dominio/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissaoStepDefinitions.java` — novo
- `dominio-documentacaobancaria/src/test/resources/features/solicitacao-emissao.feature` — novo
- `infraestrutura/pom.xml` — existente alterado
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/arquivogerado/ArquivoGeradoJpa.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/arquivogerado/ArquivoGeradoRepositorio.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/arquivogerado/IArquivoGeradoRepositorioJpa.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/arquivogerado/package-info.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/EmissorArquivo.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/EmissorConfiguracao.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/ISolicitacaoEmissaoRepositorioJpa.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissaoAplicacaoRepositorio.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissaoJpa.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissaoRepositorio.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/package-info.java` — novo
- `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/arquivogerado/ArquivoGeradoRepositorioTest.java` — novo
- `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/EmissorArquivoTest.java` — novo
- `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissaoAplicacaoRepositorioTest.java` — novo
- `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissaoRepositorioTest.java` — novo
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/documentacaobancaria/solicitacaoemissao/DocumentoConfiguracao.java` — novo
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/documentacaobancaria/solicitacaoemissao/DocumentoErroManipulador.java` — novo
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissaoControlador.java` — novo
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/documentacaobancaria/solicitacaoemissao/package-info.java` — novo
- `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/documentacaobancaria/solicitacaoemissao/DocumentoContextoTest.java` — novo
- `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/documentacaobancaria/solicitacaoemissao/SolicitacaoEmissaoControladorTest.java` — novo
- `ui-frontend/src/main/react/src/app/documentacaobancaria/solicitacaoemissao/DetalheDocumento.tsx` — novo
- `ui-frontend/src/main/react/src/app/documentacaobancaria/solicitacaoemissao/Documento.test.tsx` — novo
- `ui-frontend/src/main/react/src/app/documentacaobancaria/solicitacaoemissao/ErroDocumento.tsx` — novo
- `ui-frontend/src/main/react/src/app/documentacaobancaria/solicitacaoemissao/ExtratoBancario.tsx` — novo
- `ui-frontend/src/main/react/src/app/documentacaobancaria/solicitacaoemissao/FormularioExtrato.tsx` — novo
- `ui-frontend/src/main/react/src/app/documentacaobancaria/solicitacaoemissao/FormularioSegundaVia.tsx` — novo
- `ui-frontend/src/main/react/src/app/documentacaobancaria/solicitacaoemissao/HistoricoDocumentos.tsx` — novo
- `ui-frontend/src/main/react/src/app/documentacaobancaria/solicitacaoemissao/documento.api.ts` — novo
- `ui-frontend/src/main/react/src/app/documentacaobancaria/solicitacaoemissao/documento.module.css` — novo
- `ui-frontend/src/main/react/src/app/documentacaobancaria/solicitacaoemissao/rotas-documentos.ts` — novo
