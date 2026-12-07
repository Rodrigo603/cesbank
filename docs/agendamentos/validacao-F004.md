# F004 — Revisão, validação e pendências

## Atualização de integração — 05/12/2026

Estado atual, alterações por arquivo, validações e dependências estão no [relatório de integração do integrante 5](integracao-integrante5.md). As seções anteriores à integração, preservadas abaixo, registram o estado histórico da entrega original; as pendências já resolvidas nesta integração são discriminadas no relatório atualizado.

## Escopo da revisão

Revisão exclusiva da Funcionalidade 1 do Integrante 5, F004 no consolidado. Fontes: AGENTS.md, orientações locais do professor, docs/ e páginas 1–4 do PDF do integrante. Favoritos F008 e documentação bancária F014 não foram iniciados. Assistência de IA declarada nesta entrega.

## 1 — Requisitos do professor e PDF

As nove etapas possuem artefatos: especificação em funcionalidades/F004.md; cenários Gherkin; projeto.cml validado; domínio; testes Cucumber/Mockito; projeto.dbml; JPA; aplicação/REST; React. Testes posteriores ao domínio seguem a ordem do AGENTS.md; não se afirma TDD integral.

Pacotes em português, @NullMarked, objetos de valor D5, agregados com uma entidade raiz, domínio sem Spring/JPA e contratos SPI. AgendamentoServico concentra comandos e autorização; AgendamentoAplicacaoServico concentra consultas; ambos e o controlador usam as bases D5. AgendamentoConsulta herda Consulta e impõe o cliente autenticado no servidor. O histórico retorna projeções imutáveis. Inclusão, alteração e exclusão genéricas são negadas para impedir estados forjados e exclusão do histórico; programar recebe somente o pedido permitido.

| Regra do PDF | Implementação/evidência local | Integração real pendente |
|---|---|---|
| RN1 — Futuro e dia útil | Datas nominal/ajustada futuras; próximo útil ou anterior; BDD e testes de calendário | Provedor de calendário bancário e feriados |
| RN2 — Avulso ou recorrente com término | Frequência e exatamente um término: quantidade positiva ou data inclusiva; mensal preserva o dia inicial; testes inclusive acima de mil ocorrências | Nenhuma regra local pendente |
| RN3 — Saldo somente ao executar | Criação valida apenas conta própria ativa; executor delega saldo e débito à SPI; sem reserva na inclusão | Conta e execução financeira reais |
| RN4 — Limite no dia da execução | Contrato exige validação e consumo atômicos na operação real, com idempotência; testes capturam a chamada por ocorrência | Integração com limites/saldo dos colegas |
| RN5 — Tentativas, aviso e continuidade | Política configurável, registro das tentativas, falha individual e aviso persistido; reenvio do aviso sem repetir pagamento; testes de rollback e executor | Execução financeira e entrega real de notificações |
| RN6 — Alterar enquanto não executada | Valor/data/destino editáveis inclusive após tentativa; executadas imutáveis; nova data futura ou manutenção da vigente; tentativas preservadas; referência renovada para conteúdo pendente já tentado | Nenhuma regra local pendente |
| RN7 — Cancelar até véspera/encerrar série | Bloqueios série → ocorrência; futuras elegíveis canceladas, executadas e ocorrência do dia preservadas; BDD, domínio e navegador | Nenhuma regra local pendente |
| RN8 — Estado e transação individual | Quatro situações persistidas, histórico de tentativas e referência obrigatória no sucesso; JPA, HTTP e interface testados | Transação confirmada pelo provedor financeiro |

Editar FALHADA ou CANCELADA preserva sua situação, tentativas e aviso; não reabre a execução encerrada. É a interpretação conjunta de RN5, RN6 e RN7. A data vigente pode ser mantida ao alterar outros dados; somente uma nova data precisa ser futura. Se uma ocorrência pendente do dia for adiada para o futuro após encerrar a série, seus dados são alterados e ela fica cancelada, preservando o encerramento; teste específico cobre esse caso.

O PDF não define frequências exatas, número/intervalo de tentativas nem corte de execução. Conforme autorização do usuário para escolhas coerentes: diária/semanal/mensal; três tentativas totais a cada 60 minutos por padrão; prazo no próprio dia; fuso America/Sao_Paulo. Não se apresentam essas decisões como texto literal do PDF.

Os protótipos orientaram os campos de criação, ações e filtros de histórico. A navegação está separada em lista, criação, detalhe e edição, conforme as rotas do projeto. Não é reprodução visual idêntica: histórico é consultado por série; simulação fica no roteiro de testes, sem botão financeiro fictício em produção; o comprovante não é gerado nesta entrega. A referência da transação é exibida, e o acesso ao comprovante depende de integração futura com seu responsável. Portanto, não se certifica reprodução integral dos protótipos.

## 2 — Simplicidade

Removidos o teto de mil ocorrências sem previsão no PDF e o bloqueio de edição após tentativa. Foram mantidos dois agregados para cumprir a regra do professor de uma entidade raiz por agregado. D5 fornece pesquisa, autorizações e serviços básicos. O executor usa ScheduledTaskRegistrar gerenciado pelo Spring, sem controle manual de threads e sem habilitar agendamento global. O histórico usa uma consulta conjunta, verificada por teste. Consultas JPA de bloqueio sem uso foram removidas.

Interfaces de integração, bloqueio de banco, referência financeira, controle de tentativas e aviso persistido permanecem porque atendem às regras de negócio sem implementar saldo, limites ou notificações dos colegas. A busca de dia útil limitada a 366 dias protege contra calendário defeituoso; lote de execução limitado a 100 protege a varredura. Não são limites de negócio impostos à recorrência.

Os três arquivos de entrada para revisão das telas ficam fora do repositório, em ../tmp/f004-ferramentas/preview. Não foram adicionadas dependências ou configurações globais ao projeto nesta correção.

## 3 — Preservação das partes dos colegas

Comparação com o clone a228fa6fabf73960c39a4db314126137f47a942d: **74 arquivos de F004, sendo 73 novos e um existente alterado**. O único arquivo preexistente modificado é docs/agendamentos/projeto.cml. Nenhum código de outro integrante, AGENTS.md, POM, configuração global, autenticação, menu ou registro central de rotas foi modificado. Não houve commit nem push. A suíte completa também passou com os testes preexistentes preservados.

Isso comprova o escopo dos arquivos e ausência de regressão nos testes executados; a operação conjunta em produção depende das integrações seguintes.

## Testes executados nesta revisão

- Java: **141 testes aprovados**, dos quais **52 de F004**, zero falhas/erros/ignorados. F004: 29 de domínio (12 cenários BDD), 8 de aplicação, 5 de persistência e 10 de backend/executor/inicialização.
- Interface: **33 testes aprovados**, sendo **13 de F004**. Incluem edição após tentativa, cancelada e data passada preservada; quantidade superior a mil; rejeição de criação para hoje; dinheiro textual; confirmação de cancelamento e histórico executado.
- TypeScript aprovado; compilação Vite de 438 módulos aprovada, com 21 arquivos de saída. Configuração temporária usa WebAssembly e desativa minificação apenas na validação local devido ao bloqueio da biblioteca nativa pelo Windows.
- Context Mapper confirmou que docs/agendamentos/projeto.cml foi validado sem erros. DBML e mapeamentos JPA foram conferidos; persistência testada em H2, incluindo concorrência entre duas transações.
- Navegador: criação recorrente, edição individual, cancelamento, encerramento, recarga, estado de indisponibilidade e layout de 390 px passaram, sem erros de página. API interceptada somente no roteiro externo de teste.

Não houve movimentação financeira real. Ainda não foi validada execução integrada em PostgreSQL com saldo, limites e notificações reais. Logs locais: ../tmp/f004-conformidade-java.log, ../tmp/f004-conformidade-frontend.log e ../tmp/f004-conformidade-build.log.

## Pendências para integração completa

| Contrato/exportação de F004 | Conexão necessária |
|---|---|
| IClienteAgendamentoConsulta (domínio) | Cliente associado à sessão autenticada pelo módulo de identidade |
| IContaAgendamentoConsulta (domínio) | Titularidade e conta ativa, sem reserva de saldo |
| ICalendarioBancario (domínio) | Calendário de dias úteis e feriados adotado pelo grupo |
| IExecucaoPagamento (aplicação) | Pix/transferência/boleto, validação do destino, saldo e limites; débito atômico e idempotente na transação local do chamador |
| IAvisoAgendamento (aplicação) | Entrega durável e idempotente de aviso ao cliente |
| rotasAgendamentos e AgendamentoAutorizacoes | Registro autorizado nas rotas, menu e recurso de autenticação compartilhados |
| Referência da transação confirmada | Conexão com consulta/comprovante da transação quando o grupo expuser esse recurso |

Não foram criadas entidades de Cliente, Conta, Boleto, Limite ou Transferência para substituir o trabalho dos colegas. Sem os adaptadores, as operações dependentes indicam 503 e o executor suspende processamento sem simular sucesso. A SPI financeira exige que efeitos participem da transação local: integração remota independente exige acordo adicional e não foi implementada por suposição.

**Situação:** correções locais da Funcionalidade 1 concluídas e testes aprovados. As oito regras têm implementação/contratos e evidências locais; não é possível declarar 100% do fluxo integrado ou dos protótipos concluído enquanto persistirem as pendências acima. A Funcionalidade 2 permanece parada, aguardando confirmação do usuário.

## Configuração do executor

| Propriedade | Padrão |
|---|---|
| cesbank.agendamentos.ativo | true |
| cesbank.agendamentos.varredura-segundos | 60 |
| cesbank.agendamentos.maximo-tentativas | 3 |
| cesbank.agendamentos.intervalo-minutos | 60 |

Instantes são UTC; a data de negócio é America/Sao_Paulo. Há uma transação por ocorrência e bloqueio na ordem série → ocorrência. Falha de um item não impede processar os demais itens do lote.

## Como testar e revisar

### Testes Java

Com Java 25, Maven e as dependências do projeto, executar na raiz:

```text
mvn -pl ui-backend -am test
```

Neste computador foi reaproveitado o Java 25 já incluído no IntelliJ, o Maven em .m2/wrapper e as dependências de .m2/repository. Para evitar autoanexação bloqueada do Mockito, a execução usou `-DargLine=-javaagent:C:/Users/caiom/.m2/repository/org/mockito/mockito-core/5.23.0/mockito-core-5.23.0.jar`. Não houve download de Java nem alteração de POM.

### Testes de interface

No diretório ui-frontend/src/main/react:

```text
node node_modules/typescript/bin/tsc -b
node node_modules/vitest/vitest.mjs run src/app/agendamentos
```

O Windows deste computador bloqueou a biblioteca nativa do build. A validação usou a alternativa WebAssembly e um resolvedor JavaScript em arquivos de apoio externos ao repositório, sem editar vite.config.ts, package.json ou código dos colegas. Foi necessário baixar somente lru-cache e o pacote WebAssembly que não estavam em cache; os demais pacotes foram reaproveitados.

A configuração de apoio está em `../tmp/f004-ferramentas/vitest-windows.mjs`. Definindo `NAPI_RS_NATIVE_LIBRARY_PATH` como a entrada `rolldown-binding.wasi.cjs` da pasta de apoio wasm, executar:

```text
node --experimental-import-meta-resolve node_modules/vitest/vitest.mjs run --config ../../../../../tmp/f004-ferramentas/vitest-windows.mjs --configLoader native
node --experimental-import-meta-resolve ../../../../../tmp/f004-ferramentas/compilar-f004.mjs
```

Esses caminhos são relativos ao diretório React. O build de apoio fica em `../tmp/f004-build`, relativo à raiz do repositório. O roteiro de navegador é `../tmp/f004-ferramentas/navegador-f004.cjs`, executado com Node na raiz; as capturas ficam em `../tmp/qa-f004`. O roteiro cria e encerra seu próprio servidor e navegador, e não deixa serviço de teste rodando.

### Revisão manual das telas

A entrada auxiliar está em `../tmp/f004-ferramentas/preview`. Usa rotas próprias, autenticação existente e APIs reais, sem mocks. Depois da compilação de apoio, executar na raiz:

```text
node ../tmp/f004-ferramentas/revisar-f004.cjs
```

Abrir `http://127.0.0.1:4200/f004-validacao.html#/agendamentos/agendamento/pesquisa`. O servidor encaminha as chamadas para o backend real na porta 8080. Encerrar com Ctrl+C. Se o backend ou seus adaptadores estiverem indisponíveis, a tela informa essa condição.

Para repetir os fluxos com APIs simuladas exclusivamente no teste, executar `node ../tmp/f004-ferramentas/navegador-f004.cjs` na raiz. Esse roteiro confirma os fluxos e gera capturas, sem movimentação financeira real.

1. Com identidade/conta/calendário conectados, autenticar e criar uma série mensal com duas ocorrências e valor 100,50.
2. Conferir datas nominal e ajustada; editar somente a primeira ocorrência.
3. Cancelar uma ocorrência futura após confirmar a ação; conferir que a outra continua pendente.
4. Encerrar a série e conferir que somente as futuras elegíveis foram canceladas.
5. Conferir histórico, filtros, transação confirmada quando houver execução e imutabilidade das executadas e preservação da situação ao editar falhadas/canceladas.
6. Sem adaptador, conferir o estado de indisponibilidade 503; isso indica a integração pendente, não sucesso simulado.

A conexão definitiva ao menu/rotas globais depende do responsável pelo arquivo compartilhado. `rotas-agendamentos.ts` exporta `rotasAgendamentos` para inclusão dentro de RotaProtegida. Não foi alterado o registro central de rotas, menu, segurança ou autenticação.



## Manifesto completo desde o clone

- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/agendamentos/agendamento/AgendamentoAplicacaoServico.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/agendamentos/agendamento/AgendamentoConsulta.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/agendamentos/agendamento/AgendamentoProjecao.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/agendamentos/agendamento/ProcessamentoAgendamentoServico.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/agendamentos/agendamento/package-info.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/agendamentos/agendamento/spi/IAgendamentoAplicacaoRepositorio.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/agendamentos/agendamento/spi/IAvisoAgendamento.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/agendamentos/agendamento/spi/IExecucaoPagamento.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/agendamentos/agendamento/spi/package-info.java` — novo
- `aplicacao/src/test/java/br/com/cesbank/cesbank/aplicacao/agendamentos/agendamento/AgendamentoAplicacaoServicoTest.java` — novo
- `aplicacao/src/test/java/br/com/cesbank/cesbank/aplicacao/agendamentos/agendamento/ProcessamentoAgendamentoServicoTest.java` — novo
- `docs/agendamentos/funcionalidades/F004.md` — novo
- `docs/agendamentos/projeto.cml` — existente alterado
- `docs/agendamentos/projeto.dbml` — novo
- `docs/agendamentos/validacao-F004.md` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/agendamento/Agendamento.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/agendamento/AgendamentoAutorizacoes.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/agendamento/AgendamentoIdentificador.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/agendamento/AgendamentoServico.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/agendamento/Frequencia.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/agendamento/PedidoAgendamento.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/agendamento/RegraRecorrencia.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/agendamento/package-info.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/agendamento/spi/IAgendamentoRepositorio.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/agendamento/spi/ICalendarioBancario.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/agendamento/spi/IClienteAgendamentoConsulta.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/agendamento/spi/IContaAgendamentoConsulta.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/agendamento/spi/package-info.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/ocorrenciaexecucao/DadosPagamento.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/ocorrenciaexecucao/OcorrenciaExecucao.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/ocorrenciaexecucao/OcorrenciaExecucaoIdentificador.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/ocorrenciaexecucao/OcorrenciaExecucaoServico.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/ocorrenciaexecucao/PoliticaTentativas.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/ocorrenciaexecucao/ResultadoExecucao.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/ocorrenciaexecucao/SituacaoOcorrencia.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/ocorrenciaexecucao/TentativaExecucao.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/ocorrenciaexecucao/TipoPagamento.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/ocorrenciaexecucao/package-info.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/ocorrenciaexecucao/spi/IOcorrenciaExecucaoRepositorio.java` — novo
- `dominio-agendamentos/src/main/java/br/com/cesbank/cesbank/dominio/agendamentos/ocorrenciaexecucao/spi/package-info.java` — novo
- `dominio-agendamentos/src/test/java/br/com/cesbank/cesbank/dominio/agendamentos/agendamento/AgendamentoServicoTest.java` — novo
- `dominio-agendamentos/src/test/java/br/com/cesbank/cesbank/dominio/agendamentos/agendamento/AgendamentoStepDefinitions.java` — novo
- `dominio-agendamentos/src/test/java/br/com/cesbank/cesbank/dominio/agendamentos/ocorrenciaexecucao/OcorrenciaExecucaoTest.java` — novo
- `dominio-agendamentos/src/test/resources/features/agendamento.feature` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/agendamento/AgendamentoAplicacaoRepositorio.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/agendamento/AgendamentoJpa.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/agendamento/AgendamentoRepositorio.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/agendamento/IAgendamentoRepositorioJpa.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/agendamento/package-info.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/ocorrenciaexecucao/IOcorrenciaExecucaoRepositorioJpa.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/ocorrenciaexecucao/OcorrenciaExecucaoJpa.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/ocorrenciaexecucao/OcorrenciaExecucaoRepositorio.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/ocorrenciaexecucao/TentativaDados.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/ocorrenciaexecucao/package-info.java` — novo
- `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/agendamento/AgendamentoAplicacaoRepositorioTest.java` — novo
- `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/agendamentos/ocorrenciaexecucao/OcorrenciaExecucaoRepositorioTest.java` — novo
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/AgendamentoConfiguracao.java` — novo
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/AgendamentoControlador.java` — novo
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/AgendamentoErroManipulador.java` — novo
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/ExecutorAgendamentos.java` — novo
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/package-info.java` — novo
- `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/AgendamentoContextoTest.java` — novo
- `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/AgendamentoControladorTest.java` — novo
- `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/ExecutorAgendamentosTest.java` — novo
- `ui-frontend/src/main/react/src/app/agendamentos/agendamento/Agendamento.test.tsx` — novo
- `ui-frontend/src/main/react/src/app/agendamentos/agendamento/DetalheAgendamento.tsx` — novo
- `ui-frontend/src/main/react/src/app/agendamentos/agendamento/EditarOcorrencia.tsx` — novo
- `ui-frontend/src/main/react/src/app/agendamentos/agendamento/ErroAgendamento.tsx` — novo
- `ui-frontend/src/main/react/src/app/agendamentos/agendamento/FormularioPagamento.tsx` — novo
- `ui-frontend/src/main/react/src/app/agendamentos/agendamento/ListaAgendamentos.tsx` — novo
- `ui-frontend/src/main/react/src/app/agendamentos/agendamento/NovoAgendamento.tsx` — novo
- `ui-frontend/src/main/react/src/app/agendamentos/agendamento/agendamento.api.ts` — novo
- `ui-frontend/src/main/react/src/app/agendamentos/agendamento/agendamento.module.css` — novo
- `ui-frontend/src/main/react/src/app/agendamentos/agendamento/rotas-agendamentos.ts` — novo
