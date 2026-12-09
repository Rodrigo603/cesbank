# Validação — Integrante 1 (F002 Transferência e F013 Investimentos)

Verificação das entregas do Integrante 1 contra os requisitos da disciplina (`Trabalho em grupo.pdf`) e contra o documento do integrante (`Atividade 2026 02 - Integrante 1.docx.pdf`). A rastreabilidade do F013 está em [../investimentos/validacao-F013.md](../investimentos/validacao-F013.md).

## Requisitos da disciplina

| Requisito | Situação | Onde está |
|---|---|---|
| Sistema web com banco relacional | Atendido | Backend Spring Boot + JPA (PostgreSQL no perfil `local`); frontend React |
| 2 funcionalidades de complexidade alta | Atendido | F002 Iniciação de transferência (alta) e F013 Investimentos (alta) |
| Funcionalidade completa, não só leitura | Atendido | Comandos: transferir, configurar limites, aplicar, comprar ações, resgatar, vender, cadastrar/alterar/excluir produto |
| Artefatos no GitHub | Atendido após o `git push` | Repositório do grupo |
| Java, Spring Boot, JPA | Atendido | Módulos `dominio-*`, `aplicacao`, `infraestrutura`, `ui-backend` |
| Descrição do domínio com linguagem onipresente | Atendido | [funcionalidades/F002.md](funcionalidades/F002.md), [../investimentos/funcionalidades/F013.md](../investimentos/funcionalidades/F013.md) e [../contexto-cesbank.md](../contexto-cesbank.md) |
| Mapa da história do usuário | Atendido | Seção "Mapa de histórias" abaixo |
| Protótipos de alta fidelidade | **Pendente** | O PDF do integrante ainda tem o marcador "[Inserir aqui os protótipos]". Usar capturas das telas rodando ou um protótipo no Figma |
| Modelo CML do subdomínio | Atendido | [projeto.cml](projeto.cml), [../investimentos/projeto.cml](../investimentos/projeto.cml) |
| Cenários BDD | Atendido | `dominio-operacoesbancarias/src/test/resources/features/transferencia.feature` (35 cenários) e `dominio-investimentos/src/test/resources/features/aplicacao.feature` (22 cenários) |
| Automação BDD com Cucumber | Atendido | `TransferenciaStepDefinitions` e `AplicacaoStepDefinitions`; todos passando |
| Níveis preliminar, estratégico, tático e operacional do DDD | Atendido | Preliminar: descrição e regras; estratégico: subdomínios principais e `ContextMap` (investimentos Downstream-Upstream operacoesbancarias); tático: agregados, objetos de valor, serviços, repositórios; operacional: código D5 |
| Arquitetura limpa | Atendido | Domínio em Java puro com SPIs; infraestrutura implementa as SPIs; dependências apontam para o domínio |
| Padrões de projeto (4 ou mais no grupo) | Contribuição: Strategy | Seção "Padrão de projeto" abaixo |
| Persistência com mapeamento objeto-relacional | Atendido | Entidades JPA `ContaBancariaJpa`, `TransferenciaJpa`, `LancamentoContaJpa`, `ProdutoInvestimentoJpa`, `AplicacaoJpa`; modelo em [projeto.dbml](projeto.dbml) |
| Camada de apresentação web | Atendido | Telas em `ui-frontend/src/main/react/src/app/operacoesbancarias` e `.../investimentos`, ligadas em `rotas.tsx` e no menu |
| Uso de IA | Link fornecido pelo integrante | [Registro de interações no Claude Code](https://claude.ai/code/cshk_019JEtfXxKWZYMrRJzG1pKkG7NUKfTAZYmcUTs3zeWVW7H) |

## Rastreabilidade do F002

| Regra | Implementação | Cenário |
|---|---|---|
| RN001 Destino por chave ou dados bancários | `DestinoTransferencia`, `TipoChavePix`, `TransferenciaServico.resolverDestino`, SPI `IChavePixConsulta` | chave Pix, agência e conta, chave sem vínculo, chave inválida |
| RN002 Conta de destino ativa | `TransferenciaServico.transferir` (`CONTA_INEXISTENTE_OU_INATIVA`) | conta inexistente, conta inativa |
| RN003 Origem ≠ destino | `Transferencia` (construtor), `TransferenciaServico` | origem e destino iguais |
| RN004 Prévia mascarada e confirmação | `PreviaTransferencia`, `Titular.nomeAbreviado/documentoMascarado`, `PedidoTransferencia.confirmado` | prévia, sem confirmação |
| RN005 Saldo disponível | `ContaBancaria.getSaldoDisponivel/avaliarDebito` | saldo com bloqueio |
| RN006 Limite diário | `LimitesTransferencia.avaliar/avaliarDiario`, `TransferenciaServico.debitadoNoDia/limitesVigentes`, SPI `ILimitesVigentesConsulta` (`LimitesVigentesF7Adaptador`) | soma do dia, boletos do dia, limites vigentes da F007; `LimitesVigentesF7AdaptadorTest` |
| RN007 Limite noturno | `LimitesTransferencia.isHorarioNoturno/avaliar` | 22h30 e 06h00 |
| RN008 Valor mínimo e por transação | `PedidoTransferencia`, `LimitesTransferencia` | valor zero, acima do limite |
| RN009 Débito e crédito atômicos | `TransferenciaServico` + transação do D5 por POST, bloqueio em ordem | débito e crédito com lançamentos |
| RN010 Idempotência | `IdRequisicao`, `Transferencia.corresponde`, coluna única `TRF_ID_REQUISICAO` | reenvio, mesmo UUID com outros dados |
| RN011 Identificador de ponta a ponta | `IdentificadorPontaAPonta.gerar` | formato A.4 e colisão |
| RN012 Situação da transação | `SituacaoTransacao.podeEvoluirPara`, `RegistroSituacao` | histórico e transições |
| RN013 Valores exatos | `Dinheiro` | duas casas decimais |
| RN014 Comprovante | `Comprovante`, `ParteComprovante` | comprovante por chave e por conta |
| RN015 Configuração de limites | `LimitesTransferencia`, `ContaBancariaServico.configurarLimites` | até o teto, acima do teto |
| RN016 Abertura pelo cadastro | `ContaBancariaServico.abrir`, `AberturaContaAdaptador` (`@Transactional`, `ILimitesContaInicializacao` da F007) | abertura, abertura repetida; `AberturaContaAdaptadorTest` (limites pela F007, recusa da F007 desfaz a conta, reenvio não reinicializa, conta conjunta recusada); `AberturaContaLimitesF7ContextoTest` (cadeia real com tetos e qualificação) |
| RN017 Movimentação por integração | `LancamentoContaServico.movimentar`, `OperacoesContaAdaptador` | sem saldo, mesma referência, crédito |
| RN018 Consulta de conta para chaves | `ContaChavesPixAdaptador` | coberto pelo F001 |
| RN019 Débito do boleto (tipo `BOLETO`) | `OperacoesContaBoletoAdaptador`, `TipoLancamento.BOLETO`, `TransferenciaServico.avaliarDebitoDiario`, `LancamentoConta.PREFIXO_REFERENCIA_BOLETO` | débito de boleto acima do limite diário; `OperacoesContaBoletoAdaptadorTest` |
| RN020 Execução agendada | `TransferenciaServico.transferirAgendada`, `ExecucaoTransferenciaAgendada` (ramo PIX/TRANSFERENCIA de `IExecucaoPagamento`) | 4 cenários `@RN020`; `ExecucaoTransferenciaAgendadaTest`; `ExecucaoTransferenciaAgendadaContextoTest` |

## Integração com os outros integrantes (07/12)

| Arquivo | Alteração | Motivo |
|---|---|---|
| `dominio-operacoesbancarias/.../contabancaria/spi/ILimitesVigentesConsulta.java` | criado | Porta para ler os limites vigentes sem o domínio da F002 importar o pacote da F007, que já importa `contabancaria` |
| `.../contabancaria/LimitesTransferencia.java` | `avaliarDiario` | Mesma regra de limite diário para transferência e boleto |
| `.../contabancaria/ContaBancaria.java` | sobrecarga de `avaliarDebito` com os limites vigentes | A assinatura anterior continua e usa os limites da conta |
| `.../lancamentoconta/LancamentoConta.java` | `PREFIXO_REFERENCIA_BOLETO` | Identificar os débitos de boleto (tipo `OUTROS`, referência `BOLETO:<pagamento>`); o catálogo de tipos não muda porque a F014 o verifica |
| `.../lancamentoconta/spi/ILancamentoContaRepositorio.java` | `somarDebitosPorReferencia` | Somar os boletos do dia no limite diário |
| `.../transferencia/TransferenciaServico.java` | parâmetro `Optional<ILimitesVigentesConsulta>`; `limitesVigentes`, `debitadoNoDia`, `avaliarDebitoDiario` | Usar os limites da F007 e somar boletos no limite diário |
| `infraestrutura/.../lancamentoconta/ILancamentoContaRepositorioJpa.java` e `LancamentoContaRepositorio.java` | consulta `somar` | Implementar `somarDebitosPorReferencia` |
| `infraestrutura/.../contabancaria/LimitesVigentesF7Adaptador.java` | criado | Ler `LimitesConta` da F007 pela conta e limitar aos tetos |
| `infraestrutura/.../contabancaria/LimitesContaIniciais.java` | criado | Criar a configuração inicial da F007 quando ainda não existe |
| `infraestrutura/.../contabancaria/AberturaContaAdaptador.java` | cria `LimitesConta` com o limite de saque da F005 | Pendência P03 do Integrante 2 |
| `infraestrutura/.../contabancaria/ContasDemonstracao.java` | cria `LimitesConta` (saque R$ 1.000,00) | Tela da F007 funcionar com as contas de demonstração |
| `infraestrutura/.../lancamentoconta/OperacoesContaBoletoAdaptador.java` | criado | Implementar `IOperacoesContaBoleto` da F003 |
| `ui-frontend/.../contabancaria/ContasBancarias.tsx` e `conta-bancaria.api.ts` | formulário trocado por link para a F007 | Uma única tela de limites |
| `ui-frontend/.../contabancaria/FormularioLimites.tsx` | removido | Sem uso após a troca |
| `TransferenciaStepDefinitions.java`, `transferencia.feature` | construtor com o novo parâmetro; 3 cenários | Limites da F007 e boletos no limite diário |
| `LimitesVigentesF7AdaptadorTest.java`, `OperacoesContaBoletoAdaptadorTest.java` | criados | Cobrir os adaptadores |
| `infraestrutura/.../contabancaria/AberturaContaAdaptador.java` (08/12) | `abrir` com `@Transactional` | Conta e limites iniciais gravados juntos, como exige o contrato `IAberturaContaIntegracao`; participa da transação do chamador quando houver |
| `infraestrutura/.../contabancaria/AberturaContaAdaptador.java` (08/12) | `exigirSubtipoSuportado`, `CONTA_CONJUNTA_INDISPONIVEL` | Paliativo da pendência P02 do Integrante 2: recusar conta conjunta com "Integração pendente" (503 no cadastro) em vez de abrir conta individual em silêncio |
| `AberturaContaAdaptadorTest.java` (08/12) | criado | Com banco real: falha ao gravar os limites desfaz a conta; abertura normal grava a conta e o saque da F005; conta conjunta simples e solidária recusadas sem gravar nada |
| `docs/operacoesbancarias/funcionalidades/F002.md`, `docs/investimentos/funcionalidades/F013.md` (08/12) | cliente autenticado | Texto dizia "sem implementação"/"ainda pendente"; já existe `ClienteOperacoesSessaoConsulta` |

### Pendências dos outros integrantes

A F002 já está pronta do lado dela para cada item abaixo. O que falta está nos arquivos de outros integrantes, que não foram alterados. P1, P2 e P3 formam uma corrente: enquanto P1 e P2 não forem resolvidos, os limites de todas as contas ficam congelados nos valores iniciais.

| Integrante | Funcionalidades | Pendências |
|---|---|---|
| 1, rafa | F2, F13 | P7 (Pix/TED agendado) e conta conjunta |
| 2, André (avelinoandre) | F5, F9 | P1 (qualificação) e P4 |
| 3, Rodrigo Dantas | F3, F10 | P5 e P7 (boleto agendado) |
| 4, Vinícius Spósito | F11, F12 | nenhuma |
| 5, Caio (CaioMathews) | F4, F8, F14 | P6 e P7 |
| 6, majufponte | F1, F6, F7 | P1, P2, P3 e P4 (identidade) |

| # | Problema | Responsável | Também envolvido | Onde está | O que o usuário vê hoje | Gravidade |
|---|---|---|---|---|---|---|
| P1 | Tetos e carência dos limites sem implementação | Integrante 6 (F7) | Integrante 2 (F5), que fornece a qualificação | `limitesconta/spi/ITetosLimitesConsulta.java`, `LimitesContaServico.java` | Erro ao solicitar alteração de limite | Alta |
| P2 | Segundo fator dos limites sem implementação | Integrante 6 (F7/F6) | nenhum | `limitesconta/spi/ISegundoFatorLimites.java`, `SegundoFatorLimitesProxy.java` | Erro ao confirmar alteração de limite | Alta |
| P3 | Aumento aprovado nunca passa a valer | Integrante 6 (F7) | nenhum | `LimitesConta.efetivar`, `LimitesContaServico.java` | O limite continua o antigo para sempre | Média, aparece depois de P1 e P2 |
| P4 | Conta aberta pela F5 não pertence ao login do cliente | Integrante 2 (F5) | Integrante 6 (F6, identidade) | `aplicacao/cadastro/solicitacaoaberturaconta/spi/IAberturaContaIntegracao.java` | O cliente novo não vê a própria conta | Alta |
| P5 | Registro de cobrança do boleto sem implementação | Integrante 3 (F3) | nenhum | `boleto/spi/IRegistroCobrancaBoleto.java`, `PagamentoBoletoServico.java` | Erro na prévia e no pagamento do boleto | Alta |
| P6 | Catálogo de tipos de lançamento fixado no teste da F14 | Integrante 5 (F14) | Integrante 1 (F2) | `documentacaobancaria/solicitacaoemissao/DocumentoIntegracaoTest.java` | O boleto aparece como "Outros" no extrato | Baixa |
| P7 | Nenhum pagamento agendado é executado | Integrante 5 (F4) | Integrantes 3 (F3) e 1 (F2) | `agendamentos/agendamento/spi/IExecucaoPagamento.java`, `ProcessamentoAgendamentoServico.java`, `aplicacao/operacoesbancarias/boleto/ExecucaoBoletoAgendado.java` | Agendamentos nunca são pagos | Alta para a F4 |

| # | O que acontece no código | Como afeta o resultado final | O que precisa ser feito |
|---|---|---|---|
| P1 | Nenhuma classe implementa a interface. O serviço lança "Integração de tetos e carência indisponível" | A F7 só consulta e nenhum limite pode ser alterado; as RN002 a RN005 da F7 não podem ser demonstradas. Transferência e boleto ficam presos nos valores iniciais (diário R$ 20.000,00, por transação R$ 10.000,00, noturno R$ 1.000,00, saque R$ 1.000,00) | Criar um adaptador que devolva os tetos por qualificação (dados da F5) e as horas de carência. Os tetos da F2 estão em `LimitesTransferencia.TETO_*`; se a F7 aceitar valores maiores, a transferência continua limitada aos tetos da F2 |
| P2 | Ninguém verifica o código. Ao confirmar, o serviço lança "Integração de segundo fator indisponível" | Pela RN006 da F7, nenhuma alteração vale sem segundo fator, nem uma redução. Mesmo com P1 resolvido, tudo fica `PENDENTE` | Implementar `verificar(cliente, codigo, instante)` ligado ao segundo fator da sessão. O código pode ir pelo canal interno de notificações, como a F12 já faz |
| P3 | A redução vale na confirmação. O aumento espera a carência e só vale depois de `efetivar`, que nenhum código do projeto chama | Depois de P1 e P2, o aumento aprovado nunca vale, nem na tela da F7 nem na transferência; a RN004 da F7 não é cumprida | Chamar `efetivar(agora)` em `LimitesContaServico.consultar` e gravar se algo mudar, ou criar uma rotina periódica. A F2 só lê os valores vigentes |
| P4 | A F5 envia no `Pedido` o ID do cliente do cadastro (ex.: `"1"`). F2, F13, F9, F4, F14 e F1 procuram as contas pelo login da sessão (ex.: `"u"`) | O cliente novo vê "Nenhuma conta encontrada" e, ao transferir, recebe "Conta de origem inexistente". O fluxo abrir conta → usar conta não funciona, por isso as demonstrações usam contas pré-criadas | Opção 1: a F5 envia o login do cliente no `Pedido`, sem nenhuma mudança na F2. Opção 2: a F6 publica uma busca de login por CPF e a F2 traduz na abertura |
| P5 | Não há implementação. A prévia e o pagamento lançam "Integração de registro de cobrança indisponível para boletos." | Nenhum boleto é pago; a F3 só demonstra cadastro e consulta. O débito na conta (F2) já está pronto e testado, mas não é alcançado | Implementar `listarVinculados`, `consultarCondicoes`, `validarPagador` e `validarBeneficiario`, nem que seja um registro local de demonstração. No débito, a F2 lança `IllegalStateException` (saldo insuficiente, limite diário excedido, conta inativa) ou `NoSuchElementException` ("Conta pagadora não encontrada.") |
| P6 | O teste confere que os tipos são exatamente PIX, TRANSFERENCIA_MESMA_INSTITUICAO, EMPRESTIMO e OUTROS. Para não quebrá-lo, o boleto usa `OUTROS` com a referência `BOLETO:<id do pagamento>` | No extrato e no filtro por tipo, o boleto aparece como "Outros". O débito e o limite estão corretos | Se o grupo quiser "Boleto" no extrato, o teste da F14 passa a aceitar o tipo novo, e a F2 troca o enum e uma linha de `OperacoesContaBoletoAdaptador` |
| P7 | Nenhum provedor de `IExecucaoPagamento` está registrado. `ExecucaoBoletoAgendado` (F3) existe mas não é bean, e o Pix/TED agendado da F2 ficou para depois | A F4 cadastra, edita e cancela, mas na data nada é pago e as ocorrências ficam pendentes | F4: criar um despachante por tipo (BOLETO para a F3; PIX e TRANSFERENCIA para a F2) e definir o formato do destino (chave Pix, ou `instituição:agência:número` para TED). F3: registrar o provedor de boleto. F2: criar uma entrada de transferência sem sessão, com cliente e conta explícitos, idempotente pela referência da ocorrência e com recusa temporária que permita nova tentativa |

| Integrante | O que fazer | Resolve | O que passa a funcionar |
|---|---|---|---|
| 6, majufponte | Implementar `ITetosLimitesConsulta` e `ISegundoFatorLimites`, e chamar `LimitesConta.efetivar` | P1, P2, P3 | Alterar limites pela tela da F7, com os novos valores valendo na transferência e no boleto |
| 2, André | Enviar o login do cliente no `Pedido` da abertura, ou combinar com o Integrante 6 a busca por CPF | P4 | O cliente abre a conta, entra com o próprio login e usa a conta |
| 3, Rodrigo | Implementar `IRegistroCobrancaBoleto` e registrar `ExecucaoBoletoAgendado` como provedor | P5 e P7 (boleto) | Pagar boleto na hora e boleto agendado |
| 5, Caio | Criar o despachante de `IExecucaoPagamento` e, se o grupo quiser, aceitar `BOLETO` no teste da F14 | P7 e P6 | Agendamentos executados na data e "Boleto" no extrato |
| 1, rafa | Entrada de Pix/TED agendado, depois que o despachante e o formato do destino forem definidos | P7 (Pix/TED) | Pix e TED agendados debitando na data |

| # | Como conferir depois de corrigir (usuário `u` / `u`) |
|---|---|
| P1 e P2 | Contas → "Ver e alterar limites" → reduzir o limite por transação para R$ 500,00 e confirmar. Uma transferência de R$ 600,00 deve ser recusada com `LimitePorTransacaoExcedido` |
| P3 | Com carência de 0 hora, aumentar um limite e confirmar. Na consulta seguinte o novo valor aparece na tela e vale na transferência |
| P4 | Aprovar uma abertura de conta para um cliente com login, entrar com esse login e ver a conta em Contas |
| P5 | Pagar um boleto com a conta 1000000001. O saldo cai e "Pagamento de boleto" aparece no extrato |
| P6 | Filtrar o extrato por "Boleto" |
| P7 | Agendar um Pix para hoje, avançar o relógio da rotina e ver a ocorrência como `EXECUTADA`, com o débito na conta |

Pendência do Integrante 1: a `ContaBancaria` tem um único titular. Desde 08/12, como paliativo, o pedido de conta conjunta é recusado com "Integração pendente" (503) antes de qualquer gravação, em vez de virar uma conta individual. Suportar conta conjunta de fato exige um modelo com vários titulares, o que afeta a titularidade usada pela F9, pela F1 e pelas transferências.

Efeito na F5 (Integrante 2), corrigido em 08/12: a versão anterior deste parágrafo dizia que `incluir` não roda numa transação. Está errado: o D5 abre uma transação em todo `@PostMapping`, então a recusa desfaz também a solicitação. Além disso, a F5 desabilitou as opções de conta conjunta. Falta só confirmar pelo HTTP real (G09 em ../pendencias-integracao-grupo.md).

## Conferência das entregas e conexões (08/12, base 11b1d3c)

Conferido no código, depois das entregas `5bac93e` (Integrante 2), `a01f3bd` (Integrante 3), `1aa0b2e` (Integrante 5) e `11b1d3c` (Integrante 6). Os IDs `I1-INT-*` são os do diagnóstico do Integrante 1; entre parênteses, o P correspondente acima.

| ID | Situação | Evidência |
|---|---|---|
| I1-INT-001 (P7, lado F2) | Entregue pela F2, aguardando composição pelo Integrante 5 | RN020 em [funcionalidades/F002.md](funcionalidades/F002.md); 4 cenários `@RN020`; `ExecucaoTransferenciaAgendadaContextoTest` (sem sessão, repetição sem 2º débito, recusa temporária sem gravar, conta alheia) |
| I1-INT-002 (P7) | Não atendido (Integrante 5) | Nenhum bean de `IExecucaoPagamento`; depende do formato publicado na RN020 |
| I1-INT-003 (P6) | Entrega e integração validadas | Teste da F14 deriva o catálogo do enum; `TipoLancamento.BOLETO` e débito de boleto com `BOLETO`; catálogo real do extrato traz `BOLETO` e o filtro "Boleto" aparece na tela |
| I1-INT-004 (P5) | Entrega validada em teste de contexto; HTTP real não exercitado | `RegistroCobrancaBoletoArquivo` ativado por `cesbank.boleto.registro-arquivo`; `RegistroCobrancaBoletoContextoTest` paga com a conta 1000000001, consome o limite diário e recusa repetição. No backend real, às 22h50 a prévia indicou liquidação no dia útil seguinte |
| I1-INT-005 (P1) | Parcial: tetos entregues, carência não | `TetosLimitesConsultaAdaptador` + `IQualificacaoClienteConsulta`; `consultarCarenciaHoras` lança "Integração pendente". Abertura conectada a `ILimitesContaInicializacao` e validada em `AberturaContaLimitesF7ContextoTest` |
| I1-INT-006 (P2) | Não atendido (Integrante 6) | Só existe `SegundoFatorLimitesProxy` |
| I1-INT-007 (P3, consumo) | Conectado pela F2 | `LimitesVigentesF7Adaptador` aplica `efetivar` na cópia lida, sem gravar; testes de aumento vencido e em carência |
| I1-INT-008 (P4) | Não atendido: decisão parcial do Integrante 2, vínculo login ↔ cadastro ausente | Passagem `docs/cadastro/passagem-i2-778af7c.md`; `SegurancaConfiguracao` só tem `u` e `a` |
| I1-INT-009 | Bloqueado por decisão do grupo | Paliativo mantido |
| I1-INT-010 | Decidido em 07/12: configuração pela F007 | Depende de I1-INT-005 (carência) e I1-INT-006 |
| I1-INT-011 | Pendente de decisão do Integrante 1 | Ver [../investimentos/validacao-F013.md](../investimentos/validacao-F013.md) |
| I1-INT-015 | Concluído | `saldoInicial` já é recusado pelo contrato `Pedido` da F005; erro da transferência ecoa o `idRequisicao` (verificado no backend real: 404 com o UUID enviado) |

Arquivos alterados nesta rodada: `TipoLancamento`, `TransferenciaServico`, `ExecucaoTransferenciaAgendada` (novo), `LimitesVigentesF7Adaptador`, `AberturaContaAdaptador`, `OperacoesContaBoletoAdaptador`, `TransferenciaControlador`, `TransferenciaErroManipulador`, os testes correspondentes, `transferencia.feature`, este documento, `F002.md` e `validacao-F013.md`.

## Mapa de histórias

Atividades do usuário (espinha dorsal) da esquerda para a direita; histórias em ordem de prioridade dentro de cada atividade.

| Gerenciar minhas contas | Transferir | Acompanhar transferências | Investir | Acompanhar e resgatar | Manter catálogo (administrador) |
|---|---|---|---|---|---|
| Ver saldo, bloqueado e disponível de cada conta | Informar destino por chave Pix | Listar minhas transferências | Escolher produto disponível | Ver posição consolidada | Cadastrar CDB, fundo ou ação |
| Configurar limites até os tetos | Informar destino por agência e conta | Ver comprovante | Aplicar valor em renda fixa | Ver saldo apurado diariamente | Alterar taxa, mínimo e disponibilidade |
| | Conferir dados mascarados do recebedor | Ver motivo de rejeição | Comprar ações pela cotação | Simular resgate (IR, IOF, líquido) | Excluir produto sem aplicações |
| | Confirmar e receber comprovante | Ver histórico de situações | | Resgatar total ou parcial | |
| | Reenviar sem duplicar | | | Vender ações | |

Primeira entrega (demonstração): todas as histórias acima. A chave Pix é resolvida pelo cadastro do F001; CDI e IPCA vêm do Banco Central e as cotações da brapi.dev.

## Padrão de projeto

**Strategy** no cálculo da rentabilidade (F013, RN002 e RN003):

- Contrato: `EstrategiaRentabilidade.fatorDiario(taxa, dia, indicadores)`.
- Estratégias concretas: `RentabilidadePrefixada`, `RentabilidadePosFixadaCdi` (só dias úteis) e `RentabilidadeHibridaIpca`.
- Seleção: cada valor de `TipoRentabilidade` carrega sua estratégia; `Rentabilidade.fatorDiario` delega para `tipo.estrategia()`.
- Contexto: `Aplicacao.apurar` usa o fator diário sem saber qual fórmula está sendo aplicada.

Um novo tipo de rentabilidade entra como uma nova estratégia, sem alterar `Aplicacao` nem os cálculos existentes.

## Como demonstrar

1. Backend: no mesmo terminal, definir a chave da brapi (`$env:BRAPI_TOKEN = "<sua chave>"`) e rodar `mvn spring-boot:test-run -pl ui-backend` (ou o perfil `local` do README). Ao subir, `ContasDemonstracao` e `ProdutosDemonstracao` criam dados de exemplo; desligar com `cesbank.demonstracao.ativa=false`.
2. Frontend: em `ui-frontend/src/main/react`, `npm install` e `npm start`; abrir `http://localhost:4200`.
3. Entrar como `u`/`u`: contas 0001/1000000001 (R$ 10.000,00) e 0001/1000000002 (poupança). Transferir para a agência 0001, conta 2000000001 (Maria Souza de Oliveira); testar acima de R$ 10.000,00 (limite por transação) e o limite noturno.
4. Investimentos: aplicar no CDB Prefixado 12% a.a. ou comprar PETR4; simular e resgatar.
5. Entrar como `a`/`a` para cadastrar e editar produtos.

O cliente logado é o usuário do login (`ClienteOperacoesSessaoConsulta`), até o grupo definir a associação entre usuário e cliente do cadastro.
