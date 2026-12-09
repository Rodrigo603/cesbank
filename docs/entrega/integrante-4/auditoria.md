# Auditoria do Integrante 4 (F011 e F012)

## Identificação

| Item | Valor |
|---|---|
| Integrante | 4, Vinícius Spósito (git: `nogsposito`, `viniciussposito3103@gmail.com`) |
| Funcionalidades | F011 Compras, fechamento e pagamento de faturas (subdomínio `cartoes`); F012 Disputas, devoluções e estorno (subdomínio `contestacoes`) |
| PDF usado | `Atividade Requisitos - Vinícius Spósito.docx (2).pdf`, 31 páginas: F011 RN1 a RN12, F012 RN1 a RN12, anexo A |
| Data | 08/12/2026 |
| Commit-base | `903a36d` no branch local `vinicius/versao-final` |
| Markdown de passagem recebido | Nenhum. Não existe `docs/entrega/` no repositório. A passagem do Integrante 3 (Rodrigo, F003 e F010) chegou por mensagem e foi atendida no PR #1 |
| Exceções autorizadas em arquivos compartilhados | Nenhuma |

### Estado inicial do Git

- Árvore de trabalho limpa, nada em stage, sem stash.
- `vinicius/versao-final` existe só nesta máquina. Ele junta `vinicius/integracao-f10` (PR [#1](https://github.com/Rodrigo603/cesbank/pull/1), para o branch `integracao-f10` do Rodrigo) e `vinicius/avisos-compactos` (PR [#2](https://github.com/Rodrigo603/cesbank/pull/2), para o `main`). Nenhum dos dois PRs foi mesclado.
- `origin/main` está em `778af7c`, 20 commits à frente da base, todos das F005 e F009. O único arquivo misto que eles tocam é o `AutenticacaoControlador`/`AutenticacaoRecurso`, que acrescenta campos da F005 e da F009 e mantém os de compra, fatura e contestação.
- Esta auditoria não mudou branch, stage nem commit. O único arquivo criado é este.

## Arquivos

### Só meus

São 194 arquivos, todos com commits apenas de `nogsposito`:

- domínio: `dominio-cartoes/.../compracartao/**`, `.../fatura/**`, `.../cartaocredito/spi/IContaCorrenteCliente.java` (o único arquivo meu no pacote do agregado do Rodrigo), `dominio-contestacoes/**` (contestacao, diautil, estorno) e `dominio-compartilhado/.../spi/IRelogio.java`;
- aplicação: `aplicacao/.../cartoes/compracartao/**`, `.../cartoes/fatura/**`, `.../contestacoes/contestacao/**` e `.../demonstracao/spi/**`;
- infraestrutura: `infraestrutura/.../cartoes/compracartao/**`, `.../cartoes/fatura/**`, `.../cartoes/cartaocredito/ContaCorrenteClienteAdaptador.java`, `.../contestacoes/**` e `.../demonstracao/**`;
- backend: `ui-backend/.../cartoes/compracartao`, `.../cartoes/fatura`, `.../contestacoes/contestacao` e `.../demonstracao`;
- frontend: `ui-frontend/.../app/cartoes/compracartao`, `.../cartoes/fatura`, `.../cartoes/formatacao.ts`, `.../contestacoes/contestacao` e `.../demonstracao/Relogio.tsx`;
- testes: as features de `dominio-cartoes` (7 arquivos, menos `cartao-credito.feature`), as de `dominio-contestacoes` (4 arquivos), os step definitions, `DiasUteisIteratorTest` e os testes de infraestrutura listados em Validações;
- documentação: `docs/cartoes/funcionalidades/F011.md`, `docs/cartoes/dominio.md` e `projeto.dbml`, `docs/contestacoes/**` (menos `projeto.cml`) e `docs/ia/integrante4/**`.

### Mistos (não mexer sem combinar)

| Arquivo | Outros autores | Minha parte nele |
|---|---|---|
| `docs/cartoes/projeto.cml` | Rodrigo | Agregados CompraCartao e Fatura, Services e Repositories da F011 |
| `docs/contestacoes/projeto.cml`, `docs/compartilhado/projeto.cml` | Rodrigo | Agregado Contestacao, `CalendarioDiasUteis`, `IRelogio` |
| `dominio-cartoes/.../cartaocredito/spi/ICartaoCreditoRepositorio.java` | Rodrigo | Métodos usados pelo fechamento e pelo bloqueio |
| `infraestrutura/.../cartaocredito/CartaoCreditoJpa.java`, `CartaoCreditoRepositorio.java`, `ICartaoCreditoRepositorioJpa.java` | Rodrigo | Consulta `listarContasAtivasDoCliente` (débito na conta) |
| `ui-backend/.../seguranca/AutenticacaoControlador.java`, `AutenticacaoRecurso.java` | Rodrigo, majufponte | Campos `compraCartao`, `fatura`, `contestacao` |
| `ui-frontend/.../App.tsx`, `rotas.tsx` | Caio, Rodrigo, rafa, André, majufponte | Itens de menu e rotas das minhas telas |
| `cartoes.module.css`, `contestacoes.module.css`, `relogio.module.css` | rafa | Criei os arquivos. A Rafa refez o visual em 07/12 |
| `package-lock.json` | rafa | Não é meu de fato. Não commitar |

### Dúvidas de responsabilidade

- `IRelogio` fica em `dominio-compartilhado`. Fui eu que criei, mas o módulo é de todos. Proponho tratar como contrato público, mudando só por acréscimo.
- `DadosDemonstracao` é meu, mas cria a conta `0001/7654321` e a da loja, que são conceitos da F002. O Integrante 1 depois criou `ContasDemonstracao`, que dá ao cliente `u` outras duas contas (ver I4-INT-008).

## Matriz de requisitos

Situações possíveis: **atendido** (com evidência), **parcial**, **ausente**, **bloqueado por integração** e **não validado**. Na coluna de evidência, "BDD" quer dizer cenário Cucumber com dublês, e "navegador" quer dizer fluxo feito em 08/12/2026 na tela, com o backend e o PostgreSQL de verdade.

### F011, Compras, fechamento e pagamento de faturas

| RN | Situação | Implementação | Testes | Lacuna e ação |
|---|---|---|---|---|
| Descrição: simular compra com opções de parcela | atendido | `CompraCartaoServico.simular` (`compracartao/CompraCartaoServico.java:84`), tela `CompraCartao.tsx` | `compra-cartao.feature` (simulação sem juros e Price), `CompraCartao.test.tsx`; navegador (6x de R$ 535,58) | Nenhuma |
| RN1 Ciclo de faturamento | atendido | `CicloFaturamento.daData` (`fatura/CicloFaturamento.java:35`), fecha no dia 25 e vence no dia 10 | `compra-cartao.feature` (3 cenários de ciclo), `fatura.feature` (fechamento no dia 25, vários ciclos) | Nenhuma |
| RN2 Composição da fatura | parcial | `Fatura.fechar` (`fatura/Fatura.java:106`), `TipoLancamentoFatura` com COMPRA, SALDO_REMANESCENTE, ENCARGO, TARIFA e CREDITO_ESTORNO | `fatura.feature`, `resolucao-contestacao.feature`; navegador (estorno de -R$ 450,00 na fatura) | O tipo TARIFA existe, mas nenhuma tarifa é gerada, e a spec não define tarifa nenhuma. Ver I4-DEC-012 |
| RN3 Parcelamento | atendido | `CompraCartao.realizar` (`compracartao/CompraCartao.java:91`), no máximo 12 parcelas, `calcularLimiteDisponivel` (`CompraCartaoServico.java:144`) | `compra-cartao.feature` (parcelas, limite, recusa, 4 cenários de integração com a F010) | A integração com a F010 só existe no PR #1, fora do main (I4-INT-001) |
| RN4 Valor mínimo | atendido | `Fatura.PERCENTUAL_MINIMO = 0.15` (`Fatura.java:33`), `getValorMinimo` (`:380`) | `fatura.feature` (arredondamento para baixo); navegador (mínimo de R$ 80,33 sobre R$ 535,58) | Nenhuma |
| RN5 Pagamento total, mínimo ou parcial | atendido | `Fatura.calcularPagamento` (`:177`) com Strategy (`PagamentoTotalStrategy`, `PagamentoMinimoStrategy`, `PagamentoParcialStrategy`); `FaturaServico.pagar` (`FaturaServico.java:263`) debita a conta pela F002 | `pagamento-fatura.feature` (16 cenários), `ContaCorrenteClienteAdaptadorTest`; navegador (pagamento do mínimo) | O erro não traz o código `PagamentoInferiorAoMinimo` do A.6. Ver I4-DEC-013 |
| RN6 Rotativo | atendido | `EncargoRotativo` (12% ao mês, mês de 30 dias), Template method em `EncargoFinanceiro.calcular` (`EncargoFinanceiro.java:23`), `Fatura.transferirSaldo` (`:309`) | `pagamento-fatura.feature`, `fatura.feature`; navegador (R$ 455,25 mais R$ 27,32 por 15 dias) | Antes de pagar, a tela mostra a regra em texto, mas não calcula o valor da próxima fatura como nos protótipos das páginas 7 e 8 (I4-LOC-015) |
| RN7 Encargos por atraso | atendido | `EncargoMoratorio` (multa de 2% e mora de 1% ao mês), `Fatura.verificarAtraso` (`:230`), `calcularDiasAtraso` (`:276`) | `atraso-fatura.feature` (10 cenários) | Não foi visto no navegador nesta rodada |
| RN8 Recomposição do limite após a liquidação | atendido | `Fatura.liquidarPagamentos` (`:205`), liquidação no dia seguinte, `FaturaServico.atualizarFaturas` (`:91`) | `pagamento-fatura.feature` (liquidação), `atraso-fatura.feature`; navegador | Nenhuma |
| RN9 Bloqueio por inadimplência | atendido | `FaturaServico.DIAS_ATRASO_PARA_BLOQUEIO = 5`, `atualizarBloqueio` (`FaturaServico.java:162`), sem desfazer um bloqueio feito pelo próprio cliente | `atraso-fatura.feature` (4 cenários), `cartao-credito.feature` ("Preservar bloqueio registrado pela fatura", do Rodrigo) | Não foi visto no navegador nesta rodada |
| RN10 Antecipação de parcelas | atendido | `CompraCartao.anteciparParcela` (`:148`) e `simularAntecipacao` (`:155`), `CompraCartaoServico.anteciparParcela` (`:123`) com débito na conta | `antecipacao-parcela.feature` (9 cenários); navegador (parcela 6 por R$ 525,07, desconto de R$ 10,50) | O protótipo da página 11 antecipa várias parcelas de uma vez. A tela antecipa uma por vez (I4-LOC-015) |
| RN11 Situação da fatura | atendido | `SituacaoFatura` (ABERTA, FECHADA, PAGA, PAGA_PARCIALMENTE, EM_ATRASO), `MudancaSituacaoFatura` com data, hora e responsável | `fatura.feature` (histórico, transições proibidas) | Nenhuma |
| RN12 Disponibilização | atendido | `Fatura.getDataDisponibilizacao` (`:427`) e `getDiasAntecedencia` (`:432`), 16 dias antes do vencimento | `fatura.feature` ("fica disponível ao cliente no fechamento") | Nenhuma |

### F012, Disputas, devoluções e estorno

| RN | Situação | Implementação | Testes | Lacuna e ação |
|---|---|---|---|---|
| RN1 Protocolo | atendido | `Protocolo` (`AAAA-NNNNNNNNNN`), `Contestacao.abrir` (`contestacao/Contestacao.java:80`) | `abertura-contestacao.feature` (2 cenários); navegador (2026-0000000001) | Nenhuma |
| RN2 Vínculo à transação do próprio cliente | atendido | `ContestacaoServico.abrir` (`ContestacaoServico.java:92`), `IObjetosContestaveis` com `ObjetosContestaveisAdaptador` (compras da F011 e transferências da F002) | `abertura-contestacao.feature` (3 cenários) | A titularidade compara com o login da sessão. Ver I4-INT-007 |
| RN3 Prazo para contestar | atendido | `PRAZO_CONTESTACAO_DIAS = 80` (`ContestacaoServico.java:36`) | `abertura-contestacao.feature` (80º dia aceito, 81º recusado) | O PDF não fixa o número e o protótipo usa 90. Vale o F012.md (80). Falta o código `PrazoDeContestacaoExpirado` (I4-DEC-013) |
| RN4 Contestação única | atendido | Mensagem `JA_EM_ABERTO_MODELO`, opção desabilitada na tela | `abertura-contestacao.feature`, `suspensao-contestacao.feature`, `analise-contestacao.feature`, `Contestacoes.test.tsx` | Falta o código `ContestacaoJaEmAberto` (I4-DEC-013) |
| RN5 Bloqueio cautelar | atendido | `BloqueioCautelar`, `ContaObserver`, `ContaContestadaAdaptador`, que grava `cba_bloqueado` na conta da F002 | `contestacao-conta.feature` (3 cenários), `ContaContestadaAdaptadorTest` (4 testes); navegador em 02/12 (bloqueio e devolução de R$ 150,00) | Nenhuma |
| RN6 Prazo de análise | atendido | Iterator: `CalendarioDiasUteis` e `DiasUteisIterator` (`contestacoes/diautil`), `Contestacao.prorrogar` (`:119`) | `DiasUteisIteratorTest` (7 testes), `abertura-contestacao.feature`, `analise-contestacao.feature`; navegador (aberta em 08/12, resposta até 22/12/2026) | Nenhuma |
| RN7 Ciclo de vida | atendido | `SituacaoContestacao`, `MudancaSituacaoContestacao`, `iniciarAnalise` (`:111`), `decidirProcedente` (`:135`), `decidirImprocedente` (`:149`), `encerrar` (`:177`) | `analise-contestacao.feature` (11 cenários); navegador (histórico com responsável `u` e `a`) | Nenhuma |
| RN8 Devolução na procedência | atendido | `DevolucaoContestacao`, `MotivoDevolucao` (MD06, BE08, FR01), `CobrancaCartaoObserver` (crédito na fatura), `ContestacaoServico.efetivarDevolucoesPendentes` (`:169`) para transferências | `analise-contestacao.feature`, `contestacao-conta.feature`, `resolucao-contestacao.feature`; navegador (estorno de R$ 450,00 FR01 na fatura; em 02/12, R$ 150,00 de volta na conta) | Nenhuma |
| RN9 Prazos da devolução | atendido | `PrazosDevolucao` com Strategy (`DevolucaoPadraoStrategy` 72 h e 6 h, `DevolucaoFalhaOperacionalStrategy` 48 h) | `analise-contestacao.feature`, `contestacao-conta.feature` (rotina fora do prazo) | Nenhuma |
| RN10 Estorno automático | bloqueado por integração | `EstornoAutomaticoServico.estornarFalhas` (`estorno/EstornoAutomaticoServico.java:28`) pronto, mas `FalhasOperacaoAdaptador` devolve lista vazia | `estorno-automatico.feature` (3 cenários com dublê) | Não existe fonte real: a F002 debita e credita na mesma transação, então nunca sobra débito sem crédito. A regra está pronta no domínio e não aparece na tela. Ver I4-INT-011 |
| RN11 Suspensão da cobrança | atendido | `FaturaServico.suspenderCobrancaPorContestacao` (`FaturaServico.java:203`) e `resolverContestacao` (`:221`), `Fatura.suspenderLancamentosDaCompra` (`Fatura.java:359`), `CobrancaCartaoAdaptador` | `suspensao-contestacao.feature` (4 cenários), `resolucao-contestacao.feature` (4 cenários); navegador (R$ 450,00 suspensos, total de R$ 535,58) | `CobrancaCartaoAdaptador` não tem teste próprio (I4-LOC-010) |
| RN12 Notificação e histórico | atendido | `NotificacaoClienteObserver`, `NotificadorCliente` (tabela `NCL_NOTIFICACAO_CLIENTE`), avisos e "Minhas contestações" em `Contestacoes.tsx` | `abertura-contestacao.feature`, `analise-contestacao.feature`, `Contestacoes.test.tsx` (avisos compactos e janela) | O subdomínio `notificacoes` está vazio (só tem um `projeto.cml`), por isso o aviso é próprio da F012. O protótipo da página 26 mostra uma tela "Notificações" separada, e aqui os avisos ficam na própria tela (I4-LOC-015) |

### Anexo A (formatos)

| Item | Situação | Observação |
|---|---|---|
| A.4 Identificador de ponta a ponta | atendido no consumo | Vem da F002. A F012 só lê |
| A.5 Enumerações (situação da fatura e da ocorrência, motivo da devolução, canal) | atendido | Os nomes conferem com o anexo |
| A.6 Códigos de erro e resposta de erro única | ausente | Nenhuma funcionalidade do grupo devolve `codigo`, `titulo`, `detalhe`, `idRequisicao` e `dataHora`. O D5 responde só a mensagem. I4-DEC-013 |
| A.7 Dinheiro em texto `"1500.00"` e data e hora em UTC com `Z` | parcial | A API envia número e data e hora local. Acontece no grupo todo. I4-DEC-014 |
| A.7 Protocolo `^[0-9]{4}-[0-9]{10}$` | atendido | `Protocolo` |

### Processo do AGENTS.md

| Etapa | Situação | Evidência |
|---|---|---|
| Especificar funcionalidade | atendido | `docs/cartoes/funcionalidades/F011.md`, `docs/contestacoes/funcionalidades/F012.md` |
| Especificar testes (Gherkin) | atendido | 7 features da F011 e 4 da F012, com as RNs marcadas em comentário |
| Projetar software (CML) | atendido | Os dois `projeto.cml` foram validados sem erros em 08/12/2026 |
| Domínio D5 | atendido | Agregados `CompraCartao`, `Fatura`, `Contestacao` com serviços e SPIs. Padrões: Strategy, Template method, Observer e Iterator |
| Desenvolver testes | atendido | Step definitions próprios. Não há como provar a ordem em que o TDD aconteceu, e esta auditoria não declara isso |
| Projetar banco (DBML) | atendido, sem validador | As tabelas `CMP`, `PCC`, `FAT`, `LFT`, `HFT`, `PGF`, `CTS`, `HCT`, `NCL` batem com as entidades JPA. O repositório não tem validador de DBML |
| Infraestrutura | atendido, com lacuna | Há `CompraCartaoRepositorioTest`, `FaturaRepositorioTest`, `ContestacaoRepositorioTest` e os testes de adaptador. Faltam testes dos adaptadores de integração (I4-LOC-010) |
| Backend | parcial | Os `AplicacaoRepositorio` existem, mas faltam os testes `*AplicacaoRepositorioTest` que a skill `desenvolver-backend-d5` pede (I4-LOC-009) |
| Frontend | atendido | Compras, Faturas, Contestações e Atendimento estão no menu e nas rotas e têm testes com API simulada. Também foram percorridas no navegador com o backend de verdade |

## Pendências

Prefixos: LOC é algo que resolvo nos meus arquivos, INT depende de outro responsável, DEC precisa de decisão.

| ID | Prioridade | Responsável | Depende de | Arquivos ou contrato | Ação do meu lado | Critério de conclusão |
|---|---|---|---|---|---|---|
| I4-INT-001 | Alta | Integrante 3 (Rodrigo) | Revisão e merge do PR #1 no `integracao-f10` e depois desse branch no `main` | `CompraCartaoServico`, `ICompraCartaoRepositorio.listarAutorizacoesDoCartao` | Responder à revisão | O `main` tem os 4 cenários "integração com a F010" e o `mvn verify` passa |
| I4-LOC-002 | Média | Integrante 4 | Aprovação do grupo para o merge | PR #2 (avisos compactos) | Fazer o merge quando aprovado | O `main` mostra só os 2 avisos mais recentes e o botão "Ver mais" |
| I4-INT-003 | Média | Integrante 3 | Nenhuma | A F010 deve ler a hora pelo `IRelogio` (`dominio-compartilhado/.../spi/IRelogio.java`) em `CartaoCreditoAplicacaoServico.agora()` | Nenhuma, o contrato já existe | Com o relógio avançado, uma reserva recém-feita na F010 continua reduzindo o limite na tela da F011 |
| I4-DEC-004 | Média | Integrantes 3 e 4 | Decisão conjunta | `AutorizacaoCompra` CONFIRMADA sem `CompraCartao` | Se a decisão for gerar a compra, oferecer `CompraCartaoServico.comprar` como ponto de entrada da F010 | Uma confirmação da F010 vira compra faturada, ou fica documentado que ela não pode acontecer sem a F011 |
| I4-INT-005 | Baixa | Integrante 3 | Nenhuma | `rotas-cartao-credito.ts` fora de `rotas.tsx` | Nenhuma. Só atrapalha a demonstração da integração | `/cartoes/cartao-credito/pesquisa` abre |
| I4-INT-006 | Média | Integrante 3 | Acordo | `listarContasAtivasDoCliente` em `ICartaoCreditoRepositorioJpa` (arquivo dele) | Propor mover a consulta para uma interface JPA minha. Isso só pode ser feito com o aceite dele, porque exige tirá-la do arquivo dele | A consulta fica num arquivo só meu, ou o Rodrigo confirma por escrito que ela continua no dele |
| I4-INT-007 | Alta | Integrantes 6 (identidade) e 1 (F002) | Pendências P4/P05 do grupo | Uma consulta de login para titular operacional, já pedida por P05 | Usar o contrato em `ContaCorrenteClienteAdaptador` e nos adaptadores da F012 | Um cliente com conta aberta pela F005 paga a fatura e contesta uma transferência com o próprio login |
| I4-INT-008 | Baixa | Integrantes 1 e 4 | Acordo | `DadosDemonstracao` (meu) e `ContasDemonstracao` (Integrante 1) criam contas diferentes para `u` | Parar de criar a conta do cliente se a do Integrante 1 servir para F011 e F012 | O cliente `u` tem uma conta corrente só, e os débitos da F011 caem nela |
| I4-INT-009 | Baixa | Integrante 1 | Nenhuma | Falta `CARTAO` em `TipoLancamento` (A.5 lista CARTAO para o extrato) | Trocar `OUTROS` por `CARTAO` em `ContaCorrenteClienteAdaptador` | O extrato (F014) mostra o pagamento da fatura como "Cartão" |
| I4-LOC-009 | Média | Integrante 4 | Nenhuma | Testes `CompraCartaoAplicacaoRepositorioTest`, `FaturaAplicacaoRepositorioTest`, `ContestacaoAplicacaoRepositorioTest` com `@DataJpaTest` | Criar os 3 testes | Os 3 rodam no `mvn verify` e cobrem filtro, ordenação e paginação |
| I4-LOC-010 | Média | Integrante 4 | Nenhuma | `CobrancaCartaoAdaptador`, `ObjetosContestaveisAdaptador`, `NotificadorCliente` | Criar testes de adaptador | Cada adaptador tem teste próprio passando |
| I4-INT-011 | Baixa | Integrante 1, se houver liquidação externa | Fonte de "débito sem crédito" | `IFalhasOperacao` | Nenhuma. Manter documentado | Existe uma fonte real e o estorno aparece no extrato, ou fica registrado no vídeo e na validação que a regra está só no domínio |
| I4-DEC-012 | Baixa | Integrante 4 | Nenhuma | `F011.md` RN002 | Registrar que o produto não cobra tarifa, ou definir uma | O F011.md diz qual é a tarifa ou que não há tarifa |
| I4-DEC-013 | Baixa | Grupo | Decisão do grupo ou do professor | Resposta de erro do A.6 | Se adotada, mapear as mensagens da F011 e da F012 para `LimiteDeCreditoIndisponivel`, `CartaoBloqueadoOuCancelado`, `PagamentoInferiorAoMinimo`, `PrazoDeContestacaoExpirado` e `ContestacaoJaEmAberto` | Os erros da F011 e da F012 trazem o código do A.6 |
| I4-DEC-014 | Baixa | Grupo | Decisão do grupo | Formatos do A.7 na API | Seguir o que o grupo decidir | Decisão registrada e aplicada |
| I4-LOC-015 | Baixa | Integrante 4 | Nenhuma | Diferenças visuais em relação aos protótipos: prévia do rotativo, antecipação em lote, tela de notificações | Só se houver tempo. As regras já estão atendidas | Prévia do valor que vai para a próxima fatura em `PagarFatura.tsx` |
| I4-DEC-016 | Baixa | Integrantes 1 e 4 | Acordo | `ContaCorrenteClienteAdaptador` grava o lançamento com `Instant.now()`, enquanto a F011 usa o relógio da demonstração | Passar o instante do `IRelogio` se o grupo concordar | Com o relógio avançado, a data do extrato e a da fatura coincidem |

## Plano mínimo

Uma funcionalidade por vez, só nos meus arquivos:

1. F011: I4-LOC-009 (`CompraCartaoAplicacaoRepositorioTest` e `FaturaAplicacaoRepositorioTest`), I4-DEC-012 (texto da RN002) e, se der tempo, I4-LOC-015 (prévia do rotativo). Rodar `mvn verify` e os testes do front.
2. F012: I4-LOC-009 (`ContestacaoAplicacaoRepositorioTest`) e I4-LOC-010 (testes dos adaptadores). Rodar `mvn verify`.
3. Acompanhar I4-INT-001 e I4-LOC-002 até o merge e repetir o roteiro no navegador sobre o `main`.

Nada do plano mexe em arquivo misto ou de colega.

## Validações

### Executadas em 08/12/2026

| Comando ou verificação | Resultado |
|---|---|
| `mvn verify -Dskip.npm -Dskip.installnodenpm` (raiz, JDK 25) | BUILD SUCCESS, 623 testes, nenhuma falha. `dominio-cartoes` 85, `dominio-contestacoes` 43, `infraestrutura` 120 (meus: ContaCorrenteCliente 2, CompraCartaoRepositorio 7, FaturaRepositorio 6, ContaContestada 4, ContestacaoRepositorio 6), `ui-backend` 55 |
| Validador de CML em `docs/cartoes/projeto.cml` e `docs/contestacoes/projeto.cml` | Os dois validados sem erros |
| `vitest run compracartao fatura contestacoes` | 4 arquivos, 9 testes, todos passaram |
| `tsc -b` | Sem erros |
| Navegador com backend e PostgreSQL locais, a partir do banco zerado | Compra parcelada e à vista, recusa por limite, antecipação com débito na conta, contestação com suspensão, análise e decisão procedente FR01, estorno na fatura, fechamento, pagamento do mínimo e rotativo na fatura seguinte |

### Não executadas

- Atraso, multa e mora, bloqueio e desbloqueio (RN7 e RN9 da F011) no navegador. Estão cobertos só por BDD.
- Contestação de transferência no navegador nesta rodada. A última vez foi em 02/12.
- Validação de DBML, porque o repositório não tem validador.
- Testes do front de todo o projeto. Só rodei os das minhas pastas. Na rodada anterior, o teste do boleto do grupo falhou de forma intermitente.
- A auditoria foi feita sobre `903a36d`, não sobre o `main` atual. Os 20 commits novos do `main` não tocam a F011 nem a F012, mas o `mvn verify` não foi repetido sobre eles.

Observação sobre o ambiente: para ensaiar o vídeo, o banco local foi zerado nas tabelas da F011, da F012 e na autorização de teste da F010. O comando também apagou a tabela `CLP_BLOQUEIO_CONTA`, das chaves Pix, que estava vazia: foram 0 linhas removidas.

## Passagem

- **Recebido do Integrante 3:** o pedido de usar as autorizações da F010 no limite. Foi atendido no PR #1 e espera revisão. Os retornos para ele são I4-INT-001, I4-INT-003, I4-DEC-004, I4-INT-005 e I4-INT-006.
- **Para o Integrante 5:** não há contrato novo da F011 ou da F012 que ele precise consumir. Fica o aviso de que pagamentos de fatura e antecipações aparecem no extrato como `OUTROS` até I4-INT-009 ser resolvida.
- **Retornos pontuais:** com o Integrante 1, I4-INT-008, I4-INT-009 e I4-DEC-016; com os Integrantes 6 e 1, I4-INT-007, que é a mesma P05 do Integrante 2.
- **O que já está pronto:** a parte local da F011 e da F012 está pronta e validada no navegador. A integração com a F002 (débito, bloqueio e devolução) funciona e foi validada no navegador. A integração com a F010 funciona no branch do PR #1, mas ainda não está no `main`. RN10 da F012 está pronta no domínio, mas não tem fonte real.
