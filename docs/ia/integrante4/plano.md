# Plano da minha parte no Cesbank (Integrante 4: F11 e F12)

Funcionalidades: F11, compras, fechamento e pagamento de fatura (subdomínio `cartoes`), e F12, disputas, devoluções e estorno (subdomínio `contestacoes`). As duas são de complexidade alta e já foram validadas com o professor.

Repositório: https://github.com/Rodrigo603/cesbank. Cópia local: `C:\Users\vinic\CESAR\Cesar (5 Período)\Requisitos\cesbank`.

## Andamento

- 29/11: Etapa 0 concluída. JDK 25, Maven 3.9.16 e PostgreSQL 18 prontos, banco `cesbank` criado, projeto compila e o backend sobe no perfil `local` conectado ao Postgres. Branch local `vinicius/f11-f12`. As pendências com o grupo viraram decisões minhas (seção no fim).
- 29/11: Etapa 1 escrita: `docs/cartoes/dominio.md` e `docs/contestacoes/dominio.md` (descrição, glossário, mapa de histórias, telas do protótipo). Aguardando revisão.
- 30/11: Etapa 2 concluída (compras no cartão, RN001 e RN003): F011.md completo, compra-cartao.feature (12 cenários verdes), CML validado, domínio, DBML, JPA (5 testes), REST, relógio e cartão de demonstração, tela React `/cartoes/compra-cartao/compra` com teste. Branch atualizado com o main do grupo (F5 e F9 do André); build completo e todos os testes verdes. Front no padrão do André: estilo local por funcionalidade, layout do D5 intocado, só um item de menu e uma rota a mais.
- 30/11: Etapa 3 concluída (fechamento e fatura, RN001, RN002, RN004, RN011, RN012): fatura.feature (13 cenários verdes, 25 no módulo), agregado `Fatura` com lançamentos, situações e histórico, CML validado, DBML (FAT_, LFT_, HFT_), JPA (4 testes), rotina de fechamento (ao subir e diariamente) e tela React `/cartoes/fatura/faturas` com teste. O limite passou a contar o saldo das faturas fechadas (com os juros da parcela faturada) mais o principal das parcelas futuras. O relógio da demonstração agora é gravado no banco e só anda para a frente.
- 30/11: Etapa 4 concluída (pagamento, RN005, RN006, RN008): pagamento-fatura.feature (13 cenários verdes, 38 no módulo), Strategy nas formas de pagamento (`IFormaPagamentoStrategy` com `PagamentoTotalStrategy`, `PagamentoMinimoStrategy`, `PagamentoParcialStrategy`, escolhida pelo enum `FormaPagamento`), Template method nos encargos (`EncargoFinanceiro` com `EncargoRotativo`; o de atraso entra na Etapa 5), pagamento em processamento até a liquidação no dia seguinte, saldo remanescente com rotativo na fatura seguinte, CML validado, DBML (PGF_, FAT_SALDO_TRANSFERIDO), JPA (5 testes), REST `POST /cartoes/fatura/pagar` e cartão "Pagar a fatura" na tela, com teste. Verificado no navegador e pela API.
- 01/12: Etapa 5 concluída (atraso, bloqueio e antecipação, RN007, RN009, RN010; F11 completa): atraso-fatura.feature (10 cenários) e antecipacao-parcela.feature (7 cenários), 55 verdes no módulo; `EncargoMoratorio` completa o Template method (multa como parcela fixa, mora como taxa); bloqueio e desbloqueio do cartão do Rodrigo pelos métodos dele, com a fatura registrando que bloqueou; antecipação na `CompraCartao` (parcela não faturada, paga o principal, sai da fatura e do limite); CML validado; DBML (FAT_BLOQUEOU_CARTAO, PCC_ANTECIPADA_EM); JPA (7 + 6 testes); REST `POST /cartoes/compra-cartao/antecipar`; telas com aviso de atraso e de bloqueio e botão "Antecipar por" nas parcelas, com testes. Verificado pela API e no navegador. Etapas 2 a 5 commitadas no branch local.
- 01/12: Etapa 6 concluída (abrir contestação, F12 RN001 a RN004, RN006, RN011 e RN012): F012.md com as 12 regras do documento, abertura-contestacao.feature (13 cenários) no novo módulo de domínio `contestacoes` e suspensao-contestacao.feature (4 cenários) em `cartoes`; agregado `Contestacao` com `Protocolo` como identificador; Observer (evento `ContestacaoAlterada`, `IContestacaoAlteradaObserver`, `NotificacaoClienteObserver` e `CobrancaCartaoObserver`, registrados por `ContestacaoObservadoresConfiguracao`); Iterator adiantado da Etapa 7 (`DiasUteisIterator` com feriados nacionais, inclusive a Sexta-feira Santa) para o prazo de 10 dias úteis; interfaces spi para a compra, a cobrança e a notificação, com adaptadores na infraestrutura; CML de contestacoes e DBML (CTS_, HCT_, NCL_, CMP_CONTESTACAO, LFT_SUSPENSO) validados; JPA (4 testes); REST e tela `Contestações`, com link "Contestar" nas compras e aviso de contestação nas faturas. Verificado no navegador.
- 01/12: Etapa 7 concluída (análise, decisão e devolução, F12 RN006 a RN009 e RN011): analise-contestacao.feature (14 cenários, 27 no módulo) e resolucao-contestacao.feature (4 cenários, 63 em cartoes); Strategy dos prazos de devolução (`IPrazoDevolucaoStrategy`, `DevolucaoFalhaOperacionalStrategy` para BE08 e `DevolucaoPadraoStrategy` para MD06 e FR01, escolhida pelo enum `MotivoDevolucao`); comandos do analista (iniciar análise, prorrogar uma vez por mais 10 dias úteis, decidir, encerrar); o Observer passou a cobrir prorrogação, decisão, devolução efetivada e encerramento; na fatura, a decisão devolve à cobrança o que estava suspenso, com crédito por estorno (procedente) ou encargos (improcedente), e o saldo credor passa para a fatura seguinte; JPA (5 testes); REST do analista e tela `Atendimento`. Verificado no navegador como analista e como cliente.
- 02/12: Etapa 8 concluída (transação da conta e estorno automático, F12 RN005, RN008 a RN010; F12 completa): contestacao-conta.feature (6 cenários) e estorno-automatico.feature (3 cenários), 36 verdes no módulo; `BloqueioCautelar` na contestação com indício de fraude; `ContaObserver` (Observer) bloqueia na abertura e libera no improcedente; rotina de devoluções pendentes (a cada minuto, ao subir e antes de avançar o relógio) que debita a conta que recebeu, credita a de origem, grava os dois lançamentos e marca a transferência da F2 como devolvida; sem saldo, nada muda e a devolução fica pendente; `EstornoAutomaticoServico` com adaptador da F2 que devolve lista vazia (a transferência da F2 é atômica); adaptadores `ContaContestadaAdaptador` e `ObjetosContestaveisAdaptador` usando só os repositórios públicos da F2; CML validado; DBML (CTS_BLOQUEIO_*); JPA (4 + 1 testes); tela com a escolha entre compra e transferência e o bloqueio no atendimento. Verificado no navegador de ponta a ponta (abertura com fraude, bloqueio de R$ 150,00 na conta da loja, decisão FR01, devolução efetivada pela rotina). Build completo verde; front 67/67 (o teste de boleto do grupo segue instável por tempo).
- 02/12: Etapa 9 concluída. Branch mesclado com o main do grupo (investimentos; conflito só no menu e nas rotas, mantidos os dois lados; ajuste ao novo campo `referenciaAbertura` da conta) e enviado ao main do GitHub. Tabela de requisitos conferida contra o repositório: todos os itens com artefato. Conversas com IA exportadas para `docs/ia/integrante4/`, com a declaração de uso no README, os subagentes e uma cópia deste plano. Telas da F11 e da F12 conferidas no navegador depois do merge.
- 07/12: Integração com o grupo. O pagamento da fatura e a antecipação de parcelas passaram a debitar a conta do cliente na F2 (interface `IContaCorrenteCliente` e adaptador com `LancamentoContaServico.movimentar`, o mesmo caminho do empréstimo da F9), sem mudar nenhum arquivo de outro integrante. 5 cenários novos (68 em cartoes) e 2 testes de banco. Build completo com o main do grupo: 581 testes Java verdes; front 89/90 (o teste de boleto do grupo segue instável e passa sozinho). Verificado no navegador: a antecipação de R$ 210,04 baixou o saldo da conta 0001/7654321 de R$ 4.910,10 para R$ 4.700,06.
- 08/12: Integração com a F10 (branch `integracao-f10` do Rodrigo). `comprar()` e `calcularLimiteDisponivel()` passaram a receber as autorizações da F10 do cartão (`IAutorizacaoCompraRepositorio.listarDoCartao`) no lugar da lista vazia: o cartão desconta as reservas válidas, e a F11 soma ao valor em uso as confirmadas na F10 que não viraram compra (`ICompraCartaoRepositorio.listarAutorizacoesDoCartao` evita contar duas vezes). A F11 continua sem gravar a própria autorização na F10, porque o `utilizado` da F10 já soma a posição da F11 e as confirmadas. 4 cenários novos em compra-cartao.feature (85 no módulo, com os 13 da F10). Pontos levados ao Rodrigo: a F10 usa a hora real e a F11 o relógio da demonstração; compra confirmada só na F10 não é faturada.

## Como vamos trabalhar

- Cada etapa é uma fatia vertical: pega um grupo de regras e leva por todas as camadas (especificação, cenário BDD, CML, domínio, testes, banco, REST e tela React). Toda etapa termina com uma tela que você usa no navegador, e o projeto cresce a cada etapa. A próxima só começa depois do seu ok.
- Trabalho num branch próprio. Commit e PR só quando você pedir.
- Não altero arquivos de outros integrantes. Decisões em aberto eu tomo, registro aqui e explico.
- Sigo o processo do `AGENTS.md` (especificar, testar, projetar, desenvolver) e as convenções do D5, que é o código do professor.
- Os valores de negócio vêm do seu documento e do protótipo: fechamento no dia 25, vencimento no dia 10, mínimo de 15%, multa de 2%, mora de 1% ao mês, rotativo de 12% ao mês, bloqueio com mais de 5 dias de atraso, até 12 parcelas, contestação até 80 dias depois da transação, análise em 10 dias úteis com uma prorrogação, devolução BE08 em até 48 h e as demais iniciadas em até 72 h e efetivadas em até 6 h.

## Modelo proposto (fechado na etapa do CML)

F11, em `cartoes`:
- `CompraCartao` (agregado): compra feita com o cartão, à vista ou parcelada, com as parcelas como objeto de valor `ParcelaCompra`. Nasce de uma `AutorizacaoCompra` confirmada (F10, do Rodrigo).
- `Fatura` (agregado): ciclo de faturamento, situação (ABERTA, FECHADA, PAGA, PAGA_PARCIALMENTE, EM_ATRASO), lançamentos (`LancamentoFatura`) e pagamentos (`PagamentoFatura`, com a liquidação que libera o limite).
- O `CartaoCredito` do Rodrigo é referenciado pelo identificador. A F11 calcula o valor utilizado em compras que o método de limite dele já espera receber.

F12, em `contestacoes`:
- `Contestacao` (agregado): protocolo, o que foi contestado (compra de cartão ou transação de conta), prazos, prorrogação, histórico das mudanças de situação (ABERTA, EM_ANALISE, PROCEDENTE, IMPROCEDENTE, ENCERRADA) e decisão.
- `Devolucao` (agregado): valor, motivo (MD06, BE08, FR01), prazo e efetivação. Também cobre o estorno automático, que não tem contestação.
- A contestação de cartão aponta para a `CompraCartao`. Enquanto ela estiver pendente, os lançamentos dessa compra ficam fora do total, do mínimo e do rotativo.
- Conta e transação são da F2 (Integrante 1) e ainda não existem. Entram por uma interface `spi` em `contestacoes`. Até a F2 chegar, as regras que dependem disso (RN2 para conta, RN5, RN8 em conta e RN10) passam nos testes com a interface simulada, e a ligação real fica pendente.

Papéis: cliente é o usuário `USUARIO` e analista é o `ADMINISTRADOR` (os usuários `u` e `a` que o projeto já tem).

## Padrões de projeto

O enunciado pede pelo menos 4 entre Iterator, Decorator, Observer, Proxy, Strategy e Template method. O próprio professor alerta contra forçar padrão, então cada um só entra onde resolve um problema real das regras.

| Padrão | Onde | Por quê |
|---|---|---|
| Template method | Cálculo de encargos: rotativo e juros de mora seguem o mesmo cálculo (base, taxa e dias), e cada tipo define a base e o período. Os serviços também estendem `AgregadoServicoAbstrato` do D5. | RN6 e RN7 usam a mesma fórmula com passos diferentes. |
| Strategy | Prazo de efetivação da devolução por motivo (BE08 tem uma regra, MD06 e FR01 outra) e forma de pagamento da fatura (total, mínimo, parcial). | RN9 e RN5 da F11 variam o algoritmo conforme uma escolha. |
| Observer | A mudança de situação da contestação avisa o cliente e suspende ou devolve a cobrança no cartão. | RN12 e RN11 da F12 sem `contestacoes` precisar conhecer `cartoes` por dentro. |
| Iterator | Percorrer dias úteis (pulando fins de semana e feriados) para achar o prazo de 10 dias úteis e o da prorrogação. | RN6 da F12. |

Decorator e Proxy ficam como reserva, para usar só se aparecer um caso natural.

Estilo, no jeito dos slides 17 e 18:
- Observer: o evento vira objeto de domínio (como `Inadimplencia`), a interface observadora tem um método `observar<Evento>`, e o serviço que publica tem `adicionarObservador` e um `notificarObservadores` privado. Os observadores são classes de serviço.
- Strategy: a interface define o algoritmo, cada variante é uma classe `<Variante>Strategy` sem estado, recebida pelo construtor com validação de nulo.
- Template method: classe abstrata com o método esqueleto e os passos `protected abstract`, uma subclasse por variante.
- Iterator: classe iteradora própria com `existeProximo()` e `proximo()`, sem expor a estrutura interna, como o `ListaLigadaIterator` da aula.
- Interfaces com prefixo `I` (como o `IConexaoFabrica` do Decorator e todas as interfaces do D5), para manter a integridade conceitual com o resto do repo.

## Etapas (fatias verticais)

Em toda etapa, o pacote é o mesmo: as regras da fatia entram no `F011.md`/`F012.md`, ganham cenários no `.feature`, são modeladas no CML (validado), implementadas no domínio, automatizadas no Cucumber, persistidas (DBML, JPA, teste de repositório), expostas no REST e usadas numa tela React no visual do protótipo. A etapa só fecha depois que eu percorro a tela no navegador e todos os testes passam.

### Etapa 0. Base (feita)
Ambiente, banco e projeto compilando.

### Etapa 1. Nível preliminar (feita, aguardando revisão)
Descrição do domínio, glossário, mapa de histórias e telas do protótipo.

### Etapa 2. Compras no cartão
- Regras: parcelamento em até 12 vezes e parcelas futuras comprometendo o limite (RN3), simulação antes de comprar, compra entrando no ciclo certo pela data de fechamento (RN1).
- Também monta a base que as outras fatias reaproveitam: o menu e o layout React no estilo do protótipo, dados de demonstração (um cartão ativo para o usuário `u`) e um relógio de demonstração para avançar dias, como o do protótipo.
- O que você vê: tela "Compras no cartão" para simular o parcelamento, confirmar a compra e ver as parcelas e o limite comprometido.

### Etapa 3. Fechamento e fatura
- Regras: ciclo de faturamento (RN1), composição da fatura (RN2), valor mínimo de 15% (RN4), situação auditável (RN11), disponibilização antes do vencimento (RN12).
- O que você vê: tela "Faturas" com a fatura aberta e as fechadas, lançamentos, total, mínimo, vencimento e histórico de situações. Avançando o relógio até o dia 25, a fatura fecha.

### Etapa 4. Pagamento da fatura
- Regras: pagamento total, mínimo ou parcial e recusa abaixo do mínimo (RN5), recomposição do limite só após a liquidação (RN8), rotativo sobre o saldo remanescente (RN6).
- Padrões: Strategy (forma de pagamento) e Template method (cálculo de encargos).
- O que você vê: "Pagar esta fatura" com as três formas, a fatura ficando paga ou paga parcialmente, o limite voltando depois da liquidação e o saldo com rotativo aparecendo na fatura seguinte.

### Etapa 5. Atraso, bloqueio e antecipação
- Regras: multa e juros de mora (RN7), bloqueio por inadimplência e desbloqueio na regularização (RN9), antecipação de parcelas com desconto (RN10).
- O que você vê: avançando o relógio além do vencimento, a fatura fica em atraso com multa e mora, e depois de 5 dias o cartão bloqueia. Pagando, desbloqueia. Na lista de parcelas, o botão "Antecipar parcela". Com isso a F11 fica completa.

### Etapa 6. Abrir contestação
- Regras F12: protocolo (RN1), vínculo a uma compra do próprio cliente (RN2), prazo de 80 dias (RN3), uma ocorrência aberta por transação (RN4), compra suspensa na fatura (RN11), notificação e histórico (RN12).
- Padrão: Observer (a mudança de situação avisa o cliente e suspende a compra na fatura).
- O que você vê: o cliente escolhe uma compra, abre a contestação, recebe o protocolo e vê a compra sumir do total e do mínimo da fatura. Tela "Minhas contestações" com histórico.

### Etapa 7. Análise, decisão e devolução
- Regras: prazo de 10 dias úteis com uma prorrogação (RN6), ciclo de vida da ocorrência (RN7), devolução total ou parcial com motivo (RN8), prazos de efetivação (RN9). Improcedente devolve a compra à fatura seguinte com encargos (RN11).
- Padrões: Iterator (dias úteis) e Strategy (prazo por motivo).
- O que você vê: entrando como analista (`a`), a fila de ocorrências com prazo, iniciar análise, prorrogar, decidir procedente com devolução (crédito na fatura) ou improcedente, e encerrar. O cliente vê cada mudança.

### Etapa 8. Contestação de transação de conta e estorno automático
- Regras: contestação de transação de conta (RN2), bloqueio cautelar (RN5) e estorno automático (RN10), pela interface com a F2.
- O que você vê: depende da F2 existir. Se o Integrante 1 já tiver entregado, ligo de verdade e a tela permite contestar transferências. Se não, essas regras ficam provadas pelos cenários BDD com a interface simulada, e eu explico isso na entrega.

### Etapa 9. Fechamento
- Build completo e todos os testes verdes, roteiros dos slides 40 a 44 refeitos de ponta a ponta, conferência da tabela de requisitos, conversas com IA exportadas e PR para o `main`.

## Requisitos do enunciado e onde ficam atendidos

| Requisito | Etapa | Artefato |
|---|---|---|
| Sistema web com banco relacional | 2 em diante | PostgreSQL, backend Spring e telas React, já na Etapa 2 |
| 2 funcionalidades de complexidade alta, completas e não só leitura | 2 a 5 (F11) e 6 a 8 (F12) | Comandos: comprar, fechar, pagar, antecipar, contestar, decidir, devolver |
| Artefatos publicados no GitHub | 9 (e PRs parciais se você quiser) | PR no repositório do grupo |
| Java, Spring Boot, JPA | 2 em diante | Módulos do D5 |
| Descrição do domínio com linguagem onipresente | 1 | `docs/*/dominio.md` |
| Mapa da história do usuário | 1 | `docs/*/dominio.md` |
| Protótipos de alta fidelidade | 1, e telas a cada etapa | cesbank-front e telas React |
| Modelo do subdomínio no Context Mapper (CML) | cresce a cada etapa | `docs/cartoes/projeto.cml` e `docs/contestacoes/projeto.cml` |
| Cenários BDD | cresce a cada etapa | Arquivos `.feature` |
| Automação com Cucumber | cresce a cada etapa | Step definitions |
| DDD preliminar | 1 | Linguagem onipresente e modelos |
| DDD estratégico | 2 e 6 | Subdomínios e mapa de contextos no CML |
| DDD tático | cresce a cada etapa | Agregados, entidades, objetos de valor, serviços e repositórios |
| DDD operacional | cresce a cada etapa | Domínio, aplicação, infraestrutura e apresentação |
| Arquitetura limpa | cresce a cada etapa | Dependências só para dentro, `spi` para inverter dependências |
| 4 ou mais padrões de projeto | 4 (Strategy, Template), 6 (Observer), 7 (Iterator) | Ver seção de padrões |
| Persistência com mapeamento objeto-relacional | 2 em diante | Entidades JPA e repositórios |
| Camada de apresentação web | 2 em diante | REST e React |
| IA: declarar ou entregar as interações | 9 | Conversas exportadas |

## Decisões tomadas (sem depender do grupo)

- Numeração: `docs/cartoes/funcionalidades/F011.md` e `docs/contestacoes/funcionalidades/F012.md`. Segue o formato F001 do repo e mantém o número do consolidado.
- Documentos do nível preliminar ficam junto de cada subdomínio: `docs/cartoes/dominio.md` e `docs/contestacoes/dominio.md` (descrição, glossário, mapa de histórias e telas do protótipo).
- O cliente é identificado pelo login (`u`, `a`...), que é o que o projeto tem hoje. O `titular` do cartão do Rodrigo é tratado como esse login.
- Não altero as classes do Rodrigo. A F11 usa o `CartaoCredito` como está: calcula o valor utilizado em compras e chama `bloquear()`/`desbloquear()` na inadimplência. O conflito com o bloqueio voluntário é tratado do meu lado (a fatura registra que foi ela que bloqueou e só desbloqueia nesse caso).
- A passagem de autorização confirmada para compra fica no meu serviço de compra, que recebe a autorização.
- Dias úteis ficam em `contestacoes`, sem mexer no módulo compartilhado. Feriados: uma lista fixa dos nacionais.
- Conta e transação (F2) entram por uma interface em `contestacoes`, simulada nos testes. Quando a F2 existir, basta implementar a interface na infraestrutura.
- Prefixos de tabela: FAT_, LFT_, PGF_, CMP_, PCC_, CTS_, HCT_, DEV_ (conferidos contra os do resto do repo na etapa do banco).
- Conversas com IA: `docs/ia/integrante4/`.
- A fatura aberta não guarda lançamentos: eles são reunidos no fechamento (RN002). Até lá a tela mostra uma prévia calculada das compras do ciclo.
- O fechamento roda como rotina do sistema (responsável "sistema"), ao subir o backend, todo dia às 00h05 e a cada avanço do relógio da demonstração. Um salto de vários meses fecha cada ciclo separadamente.
- O relógio da demonstração não volta mais no tempo ("Voltar a hoje" saiu), porque uma fatura fechada não pode reabrir. Para recomeçar a demonstração, apago as faturas e o relógio no banco.
- RN008: o pagamento debita a conta do cliente na hora (integração de 04/12, abaixo) e continua em processamento até a liquidação no dia seguinte, como a compensação de um boleto, e só então libera limite.
- RN005: depois que os pagamentos alcançam o mínimo, o cliente complementa com qualquer valor até o total. Pagamento acima do devido é recusado.
- RN006: encargos em mês comercial de 30 dias, arredondados em centavos; do vencimento (dia 10) ao fechamento seguinte (dia 25) são 15 dias, ou 6% do saldo. Uma fatura sem nenhum pagamento também leva o saldo com rotativo; multa, mora e a situação "em atraso" entram na Etapa 5.
- Banco local: o Hibernate cria uma restrição com os valores de cada enum e o `ddl-auto=update` não a atualiza quando entra um valor novo. Recriei a de LFT_TIPO no meu banco. Para quem criar as tabelas do zero, não há problema.
- RN007: "em atraso" quando, no dia seguinte ao vencimento, os pagamentos registrados até o vencimento não cobrem o mínimo. Multa de 2% e mora de 1% ao mês sobre o que estava em aberto no vencimento, do vencimento até o pagamento que completa o mínimo (ou, sem ele, até o fechamento seguinte), lançadas na fatura seguinte; valem também para quem paga o total depois do vencimento.
- RN009: o desbloqueio vem com a liquidação do pagamento que regulariza. Se o saldo da fatura em atraso já foi para a seguinte, o cartão volta quando a seguinte recebe o seu mínimo.
- RN010: antecipa-se parcela por parcela, qualquer uma ainda não faturada (inclusive a da fatura aberta). O efeito é imediato e o principal é debitado da conta nesse momento.
- Integração com a F2 no cartão (04/12): interface `IContaCorrenteCliente` em `cartoes` e adaptador `ContaCorrenteClienteAdaptador` que chama `LancamentoContaServico.movimentar`, o mesmo caminho do empréstimo da F9. Conta usada: a corrente (CACC) mais antiga e ativa do cliente, ou a mais antiga ativa. O valor é calculado e validado antes do débito, então uma recusa da fatura não mexe na conta e uma recusa da conta não registra pagamento. Referências: `FATURA-<id>-<n>` e `ANTECIPACAO-<compra>-<parcela>`, para nunca debitar duas vezes. Tipo de lançamento `OUTROS`, porque o enum é da F2 e não tem um tipo de cartão.
- F12 em dois contextos: `contestacoes` não conhece `cartoes` por dentro. Usa três interfaces spi (`IObjetosContestaveis`, `ICobrancaCartao`, `INotificadorCliente`) implementadas por adaptadores na infraestrutura. A transação de conta devolve vazio até a F2 existir.
- Notificações (RN012): o módulo `notificacoes` está vazio e o mapa do grupo diz que ele só entrega o aviso. A F12 decide e grava os avisos numa tabela própria (NCL_); se o grupo definir `notificacoes`, troca-se o adaptador.
- Contestação de cartão é por compra (todas as parcelas): os lançamentos dela saem do total, do mínimo e do rotativo nas faturas ainda em cobrança, e as parcelas seguintes já entram suspensas. Faturas pagas ou com o saldo já levado ficam como estão; a devolução (Etapa 7) entra como crédito.
- Prazo de resposta: 10 dias úteis sem contar o dia da abertura; feriados nacionais da lei federal mais a Sexta-feira Santa (Carnaval e Corpus Christi são ponto facultativo e contam como dia útil).
- Decisão no cartão, regra única: o suspenso volta à cobrança na fatura aberta; procedente lança o crédito por estorno do valor devolvido, improcedente lança os encargos do rotativo sobre o suspenso (do vencimento de cada fatura até o fechamento seguinte). Total, parcial e improcedente caem na mesma conta. Fatura com total negativo fecha paga e o saldo credor vai para a seguinte. As parcelas futuras continuam sendo cobradas normalmente.
- Devolução no cartão é efetivada na própria decisão (crédito interno na fatura), dentro do prazo do motivo. Os prazos da Strategy ficam registrados e serão decisivos na devolução em conta, quando a F2 existir.
- Papéis: o menu "Contestações" aparece para quem pode abrir (cliente) e "Atendimento" para quem pode analisar (o ADMINISTRADOR, usuário `a`).
- Bloqueio cautelar na F2: a conta não tem operação de bloqueio, então a conta é regravada com o campo `bloqueado` ajustado, que a F2 já desconta do saldo disponível. Se a conta que recebeu já gastou o valor, o disponível fica zerado. Na procedente, o bloqueio é liberado no momento da devolução.
- Devolução em conta fica com uma rotina do sistema, não com o clique do analista, porque pode falhar por falta de saldo e precisa ser tentada de novo dentro do prazo do motivo. Tudo é validado em memória antes de gravar.
- Demonstração da F12 em conta: o serviço de transferência da F2 depende de `IClienteOperacoesConsulta` (associação usuário/cliente), que ninguém implementou, e as telas da F2 não estão nas rotas. Por isso os dados de demonstração criam as contas da Maria e da loja e duas transferências já efetivadas, pelo mesmo caminho da F2. Isso precisa ser dito ao Integrante 1.
- Enums novos gravados como varchar(20), sem a restrição que o Hibernate cria e não atualiza.
- RN012: a antecedência é 15 dias na maioria dos meses, 16 quando o mês do fechamento tem 31 dias e 13 ou 14 em fevereiro. Escrevi isso na regra.
