# Cesbank — contexto, requisitos e mapa de entidades

Guia para o grupo e para agentes que vão implementar o projeto. Reúne as funcionalidades dos seis integrantes, os conceitos de negócio e as dependências entre módulos. Os números **F1 a F14** são os do consolidado. As complexidades vêm dos documentos dos integrantes.

**Como ler o mapa.** “Conceitos citados” reproduz a classificação ampla de cada documento. “Modelo proposto” sugere quais conceitos têm identidade e ciclo de vida próprios, quais podem ser objetos de valor e quais são consultas ou registros derivados. Essas sugestões precisam ser detalhadas no CML; o nome de uma tela ou de um campo do protótipo não determina uma entidade JPA.

## Visão para o grupo

| Integrante | Funcionalidades do consolidado | Módulos envolvidos |
|---|---|---|
| 1 | F2 Transferência (alta), F13 Investimentos (alta) | `operacoesbancarias`, `investimentos`, consulta a `chavespix` |
| 2 | F5 Abertura de conta (alta), F9 Empréstimo (alta) | `cadastro`, `credito`, integração com `operacoesbancarias` |
| 3 | F3 Pagamento e agendamento de boleto (alta), F10 Emissão e gestão do cartão (alta) | `operacoesbancarias`, `cartoes`, integração com `agendamentos` |
| 4 | F11 Compras, fechamento e pagamento de faturas (alta), F12 Disputas, devoluções e estornos (alta) | `cartoes`, `contestacoes`, integração com `operacoesbancarias` e `notificacoes` |
| 5 | F4 Agendamento e recorrência (média), F8 Favoritos (baixa), F14 Exportação de extrato e segunda via de comprovante (baixa) | `agendamentos`, `favoritos`, `documentacaobancaria` |
| 6 | F1 Chaves Pix (média), F7 Limites da conta (baixa), F6 Dados cadastrais e senha (baixa) | `chavespix`, `operacoesbancarias`, `cadastro`, `identidadeacesso` |

## Entidades por integrante e subdomínio

A coluna **Entidades do subdomínio** indica onde implementar cada entidade proposta. A coluna **Entidades compartilhadas no fluxo** mostra modelos que o integrante usa ou consulta e cuja implementação pertence ao subdomínio indicado. Quando dois integrantes trabalham no mesmo subdomínio, eles evoluem um único modelo em conjunto.

| Integrante e funcionalidade | Subdomínio | Entidades do subdomínio para a funcionalidade | Entidades compartilhadas no fluxo |
|---|---|---|---|
| 1 · F2 Transferência | `operacoesbancarias` | `ContaBancaria`, `LancamentoConta`, `Transferencia`¹ | `Cliente` de `cadastro` e `VinculoChavePix` de `chavespix`. F7 mantém a configuração de limites no mesmo subdomínio. |
| 1 · F13 Investimentos | `investimentos` | `ProdutoInvestimento`, `Aplicacao`, `Resgate` | `Cliente` de `cadastro`; `ContaBancaria` e `LancamentoConta` de `operacoesbancarias`. |
| 2 · F5 Abertura de conta | `cadastro` | `Cliente`, `SolicitacaoAberturaConta`, `DocumentoCadastral`, `AceiteTermos`² | A aprovação solicita a criação de `ContaBancaria` em `operacoesbancarias`. |
| 2 · F9 Empréstimo | `credito` | `PropostaCredito`, `ContratoEmprestimo`, `ParcelaEmprestimo` | `Cliente` de `cadastro`; `ContaBancaria` e `LancamentoConta` de `operacoesbancarias`. |
| 3 · F3 Boleto | `operacoesbancarias` | `Boleto`, `PagamentoBoleto`, `RejeicaoBoleto` | `ContaBancaria` e `LancamentoConta` do mesmo subdomínio; `Agendamento` e `OcorrenciaExecucao` de `agendamentos`. |
| 3 · F10 Gestão de cartão | `cartoes` | `CartaoCredito`, `CartaoVirtual`, `AutorizacaoCompra` | `Cliente` de `cadastro`; `ContaBancaria` e `LancamentoConta` de `operacoesbancarias`; `Fatura` de F11 no mesmo subdomínio. |
| 4 · F11 Compras e faturas | `cartoes` | `CompraCartao`, `ParcelaCompra`, `Fatura`, `LancamentoFatura`, `PagamentoFatura` | `CartaoCredito` e `AutorizacaoCompra` de F10 no mesmo subdomínio; `ContaBancaria` de `operacoesbancarias`, quando houver débito em conta. |
| 4 · F12 Disputas e devoluções | `contestacoes` | `Contestacao`, `Devolucao`³ | `Cliente` de `cadastro`; `ContaBancaria` e a transação original de `operacoesbancarias`; `Fatura` e `LancamentoFatura` de `cartoes`. |
| 5 · F4 Agendamento | `agendamentos` | `Agendamento`, `OcorrenciaExecucao` | `Cliente` de `cadastro`; `ContaBancaria`, `Transferencia`, `Boleto` e `PagamentoBoleto` de `operacoesbancarias`. |
| 5 · F8 Favoritos | `favoritos` | `Favorito` | `Cliente` de `cadastro`; `VinculoChavePix` de `chavespix`; `ContaBancaria` de `operacoesbancarias`. |
| 5 · F14 Documentos bancários | `documentacaobancaria` | `SolicitacaoEmissao`, `ArquivoGerado` | `Cliente` de `cadastro`; `ContaBancaria`, `LancamentoConta` e o registro original da operação de `operacoesbancarias`. |
| 6 · F1 Chaves Pix | `chavespix` | `VinculoChavePix`⁴ | `Cliente` de `cadastro` e `ContaBancaria` de `operacoesbancarias`. |
| 6 · F6 Dados cadastrais | `cadastro` | `AlteracaoContato`, `SolicitacaoCorrecaoCadastral` | `Cliente` e `DocumentoCadastral` de F5 no mesmo subdomínio. |
| 6 · F6 Senha | `identidadeacesso` | `CredencialAcesso` | `Cliente` de `cadastro`; entrega de código por `notificacoes` quando aplicável. |
| 6 · F7 Limites da conta | `operacoesbancarias` | `SolicitacaoAlteracaoLimite` | `ContaBancaria` do mesmo subdomínio; `Cliente` de `cadastro` para consultar a qualificação; confirmação por `identidadeacesso`. |

1. `Transferencia` pode ser uma especialização de `TransacaoBancaria`. Fechem essa escolha no CML antes de criar classes e tabelas.
2. `DocumentoCadastral` e `AceiteTermos` ficam vinculados à solicitação. O CML deve definir se precisam de identidade própria ou se bastam registros internos.
3. `Devolucao` acompanha a decisão e a efetivação em `contestacoes`. A movimentação financeira gerada, vinculada à operação original, pertence a `operacoesbancarias`.
4. `ChavePixCadastrada` é um nome alternativo para `VinculoChavePix`. O tipo e o valor normalizado da chave podem ser representados pelo objeto de valor `ChavePix`.

**Conceitos a detalhar no CML.** `RecursoBeneficiario` e anexos ficam ligados a `RejeicaoBoleto`. `TentativaExecucao` pode ser registro da ocorrência. Decisões, prorrogações e histórico podem ficar no agregado `Contestacao`. `LimitesConta` pode ser um conjunto de valores, `PosicaoInvestimento` uma projeção e `Extrato` uma consulta. `notificacoes` atende vários integrantes, mas os requisitos analisados ainda não definem uma entidade própria para o módulo.

## Integrante 1

### F2 — Iniciação de transferência

- **Conceitos citados:** cliente, conta, transação, limite e comprovante.
- **Modelo proposto:** `Transferencia` ou uma especialização de `TransacaoBancaria`, com identidade e estados. `ContaBancaria` e `LancamentoConta` pertencem ao mesmo contexto operacional. `DestinoTransferencia`, `Dinheiro`, `IdRequisicao` e o identificador de ponta a ponta são candidatos a objetos de valor. Guarde os dados da operação necessários para reemitir seu comprovante.
- **Fluxo:** resolver destino por chave Pix ou dados bancários → apresentar os dados previstos do recebedor → confirmar → validar saldo disponível, conta ativa e limites → efetivar débito e crédito → disponibilizar comprovante. Origem e destino devem ser contas distintas.
- **Regras (RN 1–14):** valide valor positivo, limite diário acumulado, limite por operação e limite noturno. Tentativas com o mesmo UUID não podem duplicar a movimentação. O identificador de ponta a ponta é único e imutável. O documento prevê estados em processamento, efetivada, rejeitada e devolvida. Use valores decimais exatos.
- **Integrações:** F1 resolve o vínculo da chave. F7 fornece os limites vigentes. F4 pode solicitar uma execução futura. F12 pode solicitar devolução e F14 reemitir comprovante.

### F13 — Aplicação e resgate em renda fixa e variável

- **Conceitos citados:** cliente, conta, produto de investimento, posição do cliente, aplicação e resgate.
- **Modelo proposto:** `ProdutoInvestimento`, `Aplicacao` e `Resgate`. `PosicaoInvestimento` pode começar como projeção consolidada das aplicações e dos rendimentos. `CondicoesContratadas`, `Rentabilidade`, `Liquidez` e `Cotacao` são candidatos a objetos de valor ou resultados de cálculo.
- **Fluxo:** oferecer produtos → validar valor mínimo e disponibilidade → aplicar com débito em conta → acompanhar posição → simular o resgate bruto, tributos e líquido → confirmar resgate total ou parcial.
- **Regras (RN 1–11):** renda fixa prefixada, pós-fixada ou híbrida; apuração diária conforme o produto e o indexador; liquidez ou carência; regras de IR/IOF do trabalho; resgate parcial preserva a data original. Compra e venda em renda variável usam cotação e corretagem, com acompanhamento de preço médio e sem garantia de rendimento. O documento cita dois CRUDs ligados a investimentos e aplicação. Validar com o grupo os comandos de cada CRUD, pois o protótipo organiza o catálogo administrativo de outro modo.
- **Integrações:** o contexto operacional registra débitos e créditos; Investimentos controla posições, carência e cálculo de resgate. Definam uma fórmula única para o saldo disponível para que uma aplicação não seja descontada duas vezes.

## Integrante 2

### F5 — Abertura de conta com validação de documentos

- **Conceitos citados:** cliente, documento, endereço, contato, conta e limite.
- **Modelo proposto:** `Cliente`, `SolicitacaoAberturaConta`, `DocumentoCadastral` e `AceiteTermos`. `Cpf`, `Endereco`, `Contato` e `QualificacaoCliente` são candidatos a objetos de valor. `ContaBancaria` e os limites vigentes são administrados em `operacoesbancarias`.
- **Fluxo:** preencher dados pessoais, endereço e contatos → informar qualificação, renda e tipo de conta → anexar documentos → revisar e aceitar termos → receber aprovação ou recusa → criar conta com saldo zero e limites iniciais se aprovada.
- **Regras (RN 1–12):** CPF válido e único, idade mínima de 18 anos, nome civil obrigatório e preferência de exibição pelo nome social informado. Validar CEP/município/UF, contatos principais e documentos; registrar versão, data e origem do consentimento. A análise considera restrições cadastrais e registra o motivo da recusa. Uma recusa exige nova solicitação. Tipo e subtipo da conta seguem os valores do documento. A qualificação define os limites iniciais.
- **Integrações:** F6 mantém contatos e trata pedidos de correção cadastral. F7 altera os limites depois da abertura; F9 e F10 usam dados cadastrais e financeiros para análise.

### F9 — Contratação de empréstimo

- **Conceitos citados:** cliente, conta, proposta de crédito, contrato de empréstimo e parcela.
- **Modelo proposto:** `PropostaCredito`, `ContratoEmprestimo` e `ParcelaEmprestimo`. Candidatos a valor: `CondicoesEmprestimo`, `TaxaJuros`, `CustoEfetivoTotal` e decisão com motivo.
- **Fluxo:** simular valor e prazo → mostrar CET, parcelas e cronograma → analisar → aprovar, oferecer valor reduzido ou recusar → obter aceite da oferta → liberar na conta própria → cobrar parcelas e permitir antecipação.
- **Regras (RN 1–12):** simulação obrigatória com validade; amortização francesa (Price), juros/principal por parcela, CET incluindo tributos/tarifas, limites de valor e prazo, comprometimento de renda e registro da decisão. Conta de liberação do próprio cliente; cronograma com vencimentos e carência inicial. Débito automático no vencimento; insuficiência de saldo gera atraso e encargos. Quitação total ou parcial reduz juros futuros; na parcial, pode-se reduzir valor da parcela ou prazo. Estados do contrato devem seguir as transições previstas.
- **Integrações:** consulta qualificação/renda de `cadastro` e movimentos de `operacoesbancarias`. `credito` decide se aprova, cobra ou quita. `operacoesbancarias` registra a movimentação correspondente.

## Integrante 3

### F3 — Pagamento e agendamento de boleto

- **Conceitos citados:** cliente, conta, boleto, beneficiário, transação de pagamento, agendamento, rejeição e recurso do beneficiário com evidências/anexos.
- **Modelo proposto:** `Boleto`, `PagamentoBoleto` e `RejeicaoBoleto`. `RecursoBeneficiario` e evidências podem ficar vinculados à rejeição. `LinhaDigitavel`, `CodigoBarras` e `EncargosBoleto` são candidatos a objetos de valor. `Beneficiario` pode ser referência ao cadastro ou um retrato dos dados associados ao boleto.
- **Fluxos:** entrar pela lista vinculada ao CPF ou pelo código → confirmar valores e datas → pagar ou agendar → consultar comprovante/estado. Na lista, o cliente pode rejeitar boleto ainda não pago por suspeita de fraude. O beneficiário pode recorrer com justificativa e anexos; o cliente examina as evidências e mantém a rejeição ou autoriza prosseguir com o pagamento.
- **Regras (RN 1–14):** validar dígitos, extrair valor e vencimento, impedir duplicidade, recalcular multa/juros/desconto na liquidação, respeitar prazo de vencido e horário limite. O agendamento é futuro e limitado ao vencimento; saldo e limite são verificados na execução. Há tentativas, cancelamento até a véspera e aviso na falha definitiva. Rejeição e recurso não congelam o vencimento. Pagamento efetivado gera lançamento e comprovante.
- **Integrações:** F4 administra execução programada e tentativas. F3 continua responsável por decidir se o boleto pode ser pago e qual valor liquidar. A rejeição de boleto ainda não pago fica em F3. F12 cobre disputas sobre operações já registradas.

### F10 — Emissão e gestão do cartão de crédito

- **Conceitos citados:** cliente, conta, cartão de crédito, cartão virtual, limite de crédito e autorização de compra.
- **Modelo proposto:** `CartaoCredito`, `CartaoVirtual` e `AutorizacaoCompra`. `LimiteCredito`, `LimitePorCanal` e `ValidadeCartao` podem ser valores do modelo. Política de senha do cartão pertence ao fluxo do cartão; a credencial do aplicativo pertence a F6.
- **Fluxo:** analisar relacionamento/movimentação → determinar elegibilidade e faixa do limite → emitir → ativar com senha → permitir cartão virtual, limites por canal, bloqueio reversível ou cancelamento definitivo.
- **Regras (RN 1–12):** registrar critério do limite; um cartão físico ativo por cliente e conta, conforme descrição da RN; ativação obrigatória; cartão virtual para uso não presencial; canais presencial, não presencial e aproximação respeitam teto do cartão, com regra de senha por aproximação. Autorização reserva limite, liberado se não confirmada no prazo. Compras já autorizadas seguem à fatura. Redução respeita o já utilizado, aumento passa por análise e renovação considera estado e atraso.
- **Integrações:** F11 confirma a compra, fatura parcelas e recompõe limite na liquidação. F12 suspende cobrança contestada e aplica o resultado da disputa no contexto de cartões.

## Integrante 4

### F11 — Compras, fechamento e pagamento de fatura

- **Conceitos citados:** cliente, cartão de crédito, fatura, lançamento, parcela de compra e pagamento de fatura.
- **Modelo proposto:** `CompraCartao`, `ParcelaCompra`, `Fatura`, `LancamentoFatura` e `PagamentoFatura`. Definir no CML se parcelas ficam subordinadas à compra e se lançamentos fazem parte do agregado Fatura. `CicloFaturamento` e `ValorMinimo` são candidatos a objetos de valor.
- **Fluxo:** simular e confirmar compra à vista ou parcelada → distribuir lançamentos pelo ciclo → fechar e disponibilizar fatura → receber pagamento total, mínimo ou parcial → recompor limite após liquidação.
- **Regras (RN 1–12):** corte pelo fechamento, composição com compras, parcelas, encargos, tarifas e créditos, limite comprometido por parcelas futuras, recusa abaixo do mínimo. Apurar rotativo no saldo remanescente e multa/juros no atraso; bloquear por inadimplência e desbloquear após regularização. Permitir antecipação com desconto de encargos futuros. Auditar os estados aberta, fechada, paga, paga parcialmente e em atraso. Disponibilizar a fatura detalhada com antecedência mínima ao vencimento.
- **Integrações:** compartilhar o modelo de cartão com F10, integrar a liquidação com operações de conta quando aplicável e ajustar a cobrança conforme F12.

### F12 — Disputas, devoluções e estornos

- **Conceitos citados:** cliente, conta, transação, lançamento de fatura, ocorrência de contestação e devolução.
- **Modelo proposto:** `Contestacao`, `Devolucao` e registros como `DecisaoContestacao`, `ProrrogacaoAnalise` e `HistoricoContestacao`. `Protocolo` e `MotivoDevolucao` podem ser valores. Bloqueio de saldo pertence a `operacoesbancarias`; suspensão e ajuste de faturamento pertencem a `cartoes`.
- **Fluxo:** contestar uma transação própria → receber protocolo → analisar, com bloqueio cautelar se aplicável → decidir → devolver total/parcial quando procedente ou tratar a improcedência → encerrar e notificar.
- **Regras (RN 1–12):** uma ocorrência aberta por operação, dentro do prazo de contestação. Análise em até 10 dias úteis com uma prorrogação justificada por igual período. Auditar transições aberta, em análise, procedente, improcedente e encerrada. Devolução gera operação vinculada à original. A RN9 prevê até 48 h para efetivação por falha operacional; nos demais casos, início em até 72 h da conclusão e efetivação em até 6 h da solicitação. A RN10 prevê estorno automático após falha com débito efetuado. Lançamento de cartão contestado fica fora da cobrança, do mínimo e do rotativo enquanto pendente; se improcedente, volta à fatura seguinte conforme a RN11. Notificar abertura, mudanças de estado e encerramento.
- **Integrações:** manter explícita a diferença entre desfazer uma transação atômica ainda não confirmada (F2) e compensar um débito já efetivado sem crédito confirmado (F12). Registrar a compensação uma única vez.

## Integrante 5

### F4 — Agendamento e recorrência de pagamentos

- **Conceitos citados:** cliente, conta, agendamento, ocorrência de execução e transação.
- **Modelo proposto:** `Agendamento` e `OcorrenciaExecucao`; `TentativaExecucao` pode ser registro interno da ocorrência. `RegraRecorrencia` guarda frequência, condição de término e ajuste de dia útil.
- **Fluxo e regras (RN 1–8):** programar data futura, avulsa ou recorrente. Em dia não útil, ajustar para o próximo útil ou para o anterior se solicitado. Recorrência exige data-limite ou número de ocorrências. Saldo e limite são verificados na execução. Tentativas esgotadas encerram a ocorrência e geram aviso sem interromper a série. Alterações afetam ocorrências ainda não executadas. Permitir cancelar ocorrência futura até a véspera ou encerrar a série. Registrar pendente, executada, falhada ou cancelada e vincular a transação quando executada.
- **Integrações:** F2/F3 efetivam a operação. A validade do boleto e os prazos específicos de F3 continuam aplicáveis. Execução repetida da mesma ocorrência não pode duplicar o débito.

### F8 — Cadastro e edição de favoritos

- **Conceitos citados:** cliente, favorito, chave Pix e conta de destino.
- **Modelo proposto:** `Favorito`, com `DestinoFavorito` e `ApelidoFavorito`. Pode guardar identificadores e metadados mínimos de exibição sem copiar as entidades de outros módulos.
- **Fluxo e regras (RN 1–7):** cadastrar por chave Pix ou dados bancários; exigir apelido; impedir apelido e destino duplicados por cliente; validar destino no cadastro e resolver o vínculo Pix quando aplicável. Editar/remover sem alterar movimentações passadas. Se uma transferência falhar por destino inexistente, invalidar o favorito até revalidação. Remoção lógica preserva histórico.
- **Integrações:** consulta `chavespix` e recebe o resultado de `operacoesbancarias` para saber se precisa invalidar um destino.

### F14 — Exportação de extrato e segunda via de comprovante

- **Conceitos citados:** cliente, conta, transação, solicitação de emissão e arquivo gerado.
- **Modelo proposto:** `SolicitacaoEmissao` e `ArquivoGerado` (metadados, conteúdo ou localização e expiração). `FiltroExtrato`, `PeriodoExtrato` e `FormatoArquivo` são candidatos a valores. `Extrato` é uma visão dos lançamentos da conta.
- **Fluxo e regras (RN 1–8):** validar par de datas e janela máxima dos últimos 12 meses, manter os filtros de tipo/natureza, registrar protocolo, horário, filtros e formato, gerar PDF/CSV conforme a solicitação, aplicar mascaramento de terceiros e persistir a emissão no histórico. Segunda via preserva dados da operação original e a identifica como segunda via. Após o prazo de disponibilidade, uma nova emissão é necessária.
- **Integrações:** consulta lançamentos e dados da operação no contexto que os gerou. Mantém o próprio histórico de emissões e arquivos.

## Integrante 6

### F1 — Cadastro e manutenção de chaves Pix

- **Conceitos citados:** cliente, conta, chave Pix e vínculo chave–conta–titular.
- **Modelo proposto:** `VinculoChavePix` ou `ChavePixCadastrada`, com `ChavePix` (tipo + valor normalizado) como objeto de valor. Preserve histórico e motivo da operação. `DesafioConfirmacao` pode ser uma referência ao fluxo de verificação.
- **Fluxo e regras (RN 1–9):** aceitar CPF, CNPJ, e-mail, telefone ou chave aleatória UUID v4 gerada pelo sistema. Validar formato, titularidade, unicidade global do vínculo ativo e limite simultâneo de **5 por conta PF e 20 por conta PJ** no documento. Confirmar posse de telefone/e-mail por código. Cadastro e exclusão exigem UUID e motivo; somente o titular pode excluir. Preservar o histórico, liberar a chave para novo cadastro e mascarar dados na consulta de terceiros, sem retornar o número completo da conta.
- **Integrações:** F2 e F8 consultam o vínculo. O serviço interno que resolve a conta de destino precisa de contrato próprio para que a consulta pública continue mascarada. Portabilidade/reivindicação aparece no protótipo e em anexos de outras versões, mas não compõe as nove RNs desta F1. Confirme antes de incluir.

### F7 — Configuração de limites da conta

- **Conceitos citados:** cliente, conta, limite e solicitação de alteração.
- **Modelo proposto:** `LimitesConta` como conjunto de valores vigentes da conta; `SolicitacaoAlteracaoLimite` como entidade com histórico e vigência se houver aumento pendente. Não confundir com `LimiteCredito` de cartão.
- **Fluxo e regras (RN 1–7):** consultar limites diário, por transação, noturno e de saque. Validar valores não negativos e tetos por qualificação. O noturno (20h–6h) é independente do diário e não supera o limite por transação diurno. Toda alteração exige segundo fator; redução vigora após confirmação, aumento aguarda carência. Registrar valores anterior/solicitado, pedido e vigência.
- **Integrações:** F5 informa a qualificação para limites iniciais; F2, F3 e F4 usam limites vigentes na execução. F7 controla a alteração e delega a verificação do segundo fator.

### F6 — Atualização de dados cadastrais e senha

- **Conceitos citados:** cliente, contato, credencial de acesso e registro de auditoria.
- **Modelo proposto:** `CredencialAcesso` e histórico de senhas em `identidadeacesso`; `AlteracaoContato` e `SolicitacaoCorrecaoCadastral` em `cadastro`. `RegistroAuditoria` pode ficar no contexto que produz o evento, com tipo, data, canal e dados anteriores mascarados.
- **Fluxo e regras (RN 1–7):** validar senha atual, aplicar política de composição e evitar reutilização conforme histórico. Armazenar resumo criptográfico com sal. Novo telefone/e-mail só entra em vigor após confirmação de posse; o contato anterior continua válido até lá. CPF, nascimento e nome civil exigem solicitação com novos documentos para correção. Auditar trocas de senha e contato sem armazenar a senha anterior em texto.
- **Integrações:** compartilhar o modelo cadastral de F5. `notificacoes` entrega o código, enquanto a validação e a decisão de efetivar a mudança ficam no fluxo responsável.

## Fonte oficial de cada conceito no código

| Subdomínio e tipo | Dados ou decisões sob sua responsabilidade |
|---|---|
| `operacoesbancarias` · principal | Conta bancária e seu estado operacional; saldo, lançamentos, transferências, boletos, limites de movimentação, bloqueios e liquidação dos débitos/créditos em conta. |
| `credito` · principal | Proposta, contrato de empréstimo, parcelas, análise da concessão e quitação. |
| `cartoes` · principal | Cartões, autorizações, compras, limite de crédito, faturas, ajustes de cobrança e parcelas de compra. |
| `investimentos` · principal | Produtos, aplicações, resgates, condições, apuração e posição. |
| `cadastro` · suporte | Cliente, dados cadastrais e de contato, documentos, qualificação e decisões de abertura/correção. |
| `chavespix` · suporte | Vínculo entre chave, conta e titular. |
| `agendamentos` · suporte | Série, ocorrência, tentativas e política de execução no tempo. |
| `favoritos` · suporte | Destinatários favoritos e sua validade. |
| `contestacoes` · suporte | Protocolo, análise, prazos e decisão da disputa; acompanhamento da devolução ou compensação. |
| `documentacaobancaria` · suporte | Solicitação de emissão, arquivos, expiração, histórico e segunda via. |
| `identidadeacesso` · genérico | Credenciais, autenticação, autorização e verificação de segundo fator. |
| `notificacoes` · genérico | Entrega do aviso pelo canal; a decisão de quando avisar vem do contexto de origem. |

`dominio-compartilhado` já contém `Autorizacao`. Referencie conceitos mantidos por outro módulo por identificador, consulta ou contrato conforme a necessidade. Um `ClienteId` em transferência, por exemplo, referencia o cliente de Cadastro. Não replique a entidade inteira em todos os módulos. Um detalhe histórico que precisa permanecer fiel à data da operação pode ser salvo como retrato dos dados exibidos.

## Decisões a fechar com o grupo

| Tema | O que precisa ser decidido |
|---|---|
| F1 e o front | O PDF do integrante 6 define teto de 5 PF/20 PJ e mascaramento sem número completo da conta. O [protótipo](https://github.com/avelinoandre/cesbank-front) usava regras inferidas para F1. Adotar o PDF como referência para esta revisão. Confirmar a atribuição se o grupo realocou a tarefa e confirmar o escopo do fluxo PJ, pois F5 documenta abertura por CPF. |
| F2/F5/F7 | F2 menciona teto fixo, F5 inicializa por qualificação e F7 regula carência e confirmação. Proposta: uma política bancária para tetos e parâmetros, uma configuração vigente por conta e uma única validação de consumo por operação. Definir se boletos consomem o mesmo limite diário ou outro e documentar o relógio/fuso de negócio. |
| F2/F3/F4/F12 | Acordar os contratos para agendar, liquidar, bloquear, desbloquear, devolver e compensar. Fechar a ordem entre ajuste de dia útil, vencimento e tentativas do boleto. Especificar a política de devolução em casos de saldo insuficiente na conta recebedora. |
| F10/F11/F12 | Acordar quando a autorização vira compra e lançamento, o tratamento do limite durante a contestação e a recomposição após liquidação ou estorno. |
| F3 e formato do boleto | A descrição e o Anexo A.8 têm referências potencialmente conflitantes sobre posição dos campos e fator de vencimento. Usar exemplos de teste aprovados pelo grupo antes de congelar o parser ou o calendário. |
| F13 e o front | Caixinhas e a divisão F13a/F13b aparecem no front e no mapa anterior. O PDF encaminhado do integrante 1 descreve aplicações e resgates de renda fixa/variável. Confirmar caixinhas, sua atribuição e a separação dos cadastros no consolidado antes de expandir o escopo. O mesmo vale para encerramento de conta e outros fluxos auxiliares do protótipo sem especificação formal nesses seis arquivos. |
| Parâmetros e serviços externos | Confirmar prazos, taxas, tetos, feriados, fontes de cotação e como simular verificação cadastral, Pix, boleto e mensagens. As fontes do trabalho descrevem um projeto acadêmico; os valores e simulações do front são referências de demonstração. |

## Como continuar a implementação

1. Leia [AGENTS.md](../AGENTS.md), o requisito da funcionalidade e as regras cruzadas acima. Mantenha a rastreabilidade `Fxx/RNxx` nas especificações, no BDD e nas decisões de modelagem. Use o português do Brasil e `@NullMarked` nos pacotes, conforme as orientações do repositório.
2. Escreva requisitos detalhados em `docs/<subdominio>/funcionalidades/` e cenários Gherkin em `dominio-<subdominio>/src/test/resources/features/`. Cubra fluxo feliz, recusa, reenvio, limites/prazos e estados quando aplicável. Extrato, saldo e consulta de chave são consultas de apoio. A emissão com histórico (F14) é um comando.
3. Modele agregados, valores, contratos e dependências em `docs/<subdominio>/projeto.cml`. Consulte [o mapa CML inicial](projeto.cml). Modele persistência em `docs/<subdominio>/projeto.dbml` conforme amadurecer o domínio.
4. Coloque regras no `dominio-*`, coordenação e consultas em `aplicacao`, implementações de repositórios e mapeamento em `infraestrutura`, REST em `ui-backend` e telas em `ui-frontend/src/main/react`. Preserve a arquitetura do D5 e evite ciclos Maven.
5. Trate dinheiro com `BigDecimal` ou representação inteira em centavos, com moeda e arredondamento explícitos. Use operações atômicas para lançamentos relacionados. Proteja unicidade e idempotência também na persistência. Use identificadores e estados específicos para `TransacaoBancaria`, `AutorizacaoCompra`, `OcorrenciaExecucao` e `Contestacao`.
6. Comece pelo contrato entre F5, F2 e F7 para cadastrar, abrir conta, configurar limites e movimentar saldo. Em paralelo, modelem F1, F3/F4, F9, F10/F11, F12, F13 e F14 com as fronteiras acima. Implementem e testem um fluxo de ponta a ponta antes de multiplicar telas.

O checkout analisado contém os módulos, CML inicial, DBML inicial, base de segurança, frontend React e executores Cucumber. Os agregados e as funcionalidades listadas são trabalho de implementação. O backend usa **PostgreSQL** no perfil `local`. Consulte o [README](../README.md) para criar o banco de desenvolvimento e iniciar o backend.

O enunciado também exige linguagem onipresente, mapa de histórias, protótipos de alta fidelidade, Context Mapper, BDD automatizado com Cucumber, arquitetura limpa, aplicação web com banco relacional e ao menos quatro dos padrões enumerados pelo professor. Registrem a declaração de não uso de IA ou as interações com IA, conforme a exigência do trabalho.

## Fontes

As referências abaixo identificam as versões enviadas no chat. Outros arquivos com nomes parecidos podem corresponder a revisões diferentes.

1. `Atividade 2026 02 - Integrante 1.docx.pdf` — F2 e F13, pp. 1–7.
2. `Atividade_2026_02_-_Integrante_2_com_prints.pdf` — F5 e F9, pp. 1–24.
3. `Cesbank_Atividade_2026.02_Integrante_3_desktop (1) (1).pdf` — F3 e F10, pp. 1–17.
4. `Atividade Requisitos - Vinícius Spósito.docx (1).pdf` — F11 e F12, pp. 1–26.
5. `Atividade 2026 02 - Integrante 5 (1).docx` — F4, F8 e F14.
6. `Atividade_2026_02_-_Integrante_6_telas_v2.docx.pdf` — F1, F7 e F6, pp. 1–19.
7. `Trabalho em grupo.pdf` — requisitos gerais da disciplina, pp. 2–7.
8. [Protótipo do Cesbank](https://github.com/avelinoandre/cesbank-front) e [repositório do projeto](https://github.com/Rodrigo603/cesbank) — referências de interface e estrutura.
