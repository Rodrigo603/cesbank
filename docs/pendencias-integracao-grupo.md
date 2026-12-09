# Pendências de integração do grupo

Atualização: **08/12/2026**. Base consultada: **b69e319**.

Ponto central de acompanhamento das pendências dos **seis integrantes**, cobrindo F001 a F014 e suas dependências. Consolida os documentos existentes, distingue informações históricas de entregas recentes e não substitui especificações, contratos nem evidências de teste.

Esta atualização é documental. As situações resultam da leitura das fontes e dos pontos de código citados; não houve nova execução de testes funcionais. Ausência de uma pendência não comprova completude da funcionalidade. Os relatórios originais foram preservados, inclusive o do integrante 5, que também contém conteúdo do integrante 2.

## Responsabilidades

| Integrante | Funcionalidades |
|---|---|
| 1 | F002 — Transferências; F013 — Investimentos |
| 2 | F005 — Abertura de conta; F009 — Empréstimos |
| 3 | F003 — Boletos; F010 — Emissão e gestão de cartão |
| 4 | F011 — Compras e faturas; F012 — Contestações, devoluções e estornos |
| 5 | F004 — Agendamentos; F008 — Favoritos; F014 — Extratos e segunda via |
| 6 | F001 — Chaves Pix; F006 — Dados cadastrais e senha; F007 — Limites |

O responsável pelo consumidor adapta seus próprios arquivos ao contrato do provedor. Fontes externas e políticas ainda indefinidas exigem decisão do grupo; não foram atribuídas automaticamente a outro integrante.

### Situações

- **Pendente:** entrega ou ligação ausente.
- **Parcial:** existe implementação, mas falta uma parte ou o consumo completo.
- **Bloqueada:** depende dos itens identificados.
- **A definir:** falta fonte, política, formato ou atribuição.
- **A validar:** o fluxo precisa ser confirmado no ambiente integrado.
- **Implementada:** ligação identificada no código; seu alcance é explicitado.

## Identidade, segurança e navegação

| ID | Pendência / impacto | Responsável e envolvidos | Situação atual | Entrega necessária / conclusão | Fontes |
|---|---|---|---|---|---|
| G01 | Identidade canônica entre login, cadastro e titular da conta. Afeta todas as funcionalidades que consultam cliente/conta. | 6: vínculo de identidade; 1: contrato operacional; 2: consumidor da abertura. Demais integrantes adaptam os consumidores. | **Pendente.** A consulta operacional devolve o login; F005 envia o identificador do cadastro na abertura. A tradução F006 login → CPF → cadastro não está publicada como solução única de titularidade. | Publicar o vínculo confiável e validar abrir conta → entrar → consultar/usar a própria conta. Não presumir equivalência textual dos identificadores. | [P2], P05; [V2], P4; [R5]; [R6]. |
| G02 | Autorizações dos agregados do integrante 5 no recurso central. | 6 / mantenedor da autenticação; 5 consome. | **Parcial.** A resposta central já publica F005/F009 e F001/F006/F007, mas não `agendamento`, `favorito` e `solicitacaoEmissao`. O menu do 5 consulta os endpoints próprios enquanto faltam esses campos. | Acrescentar os três campos com os serviços existentes, preservando os demais. Conferir acesso permitido/negado e prioridade da autorização central. | [R5]; [R6]; `AutenticacaoControlador` e `AutenticacaoRecurso` atuais. |
| G03 | Acesso de novo cliente à abertura F005. | 6 / mantenedor da segurança, em acordo com 2. | **A definir / pendente.** O backend exige sessão; falta o fluxo seguro para quem ainda não possui credencial. | Definir o acesso inicial e as operações permitidas, preservando os controles do projeto. Testar com cliente realmente novo; não liberar todo o backend. | [P2], P01; `SegurancaConfiguracao.autorizar`. |
| G04 | Acesso pelo menu a F005/F009 e F001/F006/F007; confirmar também os acessos F003/F010. | Mantenedor do frontend compartilhado, a designar; 2, 3 e 6 fornecem rotas/permissões. | **Parcial.** Há rotas registradas, inclusive do 6, mas o `App.tsx` consultado não oferece os acessos de F005/F009 e F001/F006/F007. O fluxo de entrada de F003/F010 precisa ser confirmado com o 3. | Disponibilizar os acessos aprovados com autorização e testar navegação sem depender de URL direta. Não presumir autoria exclusiva dos arquivos centrais. | [P2], P04; [R6]; `App.tsx` e `rotas.tsx`. |
| G05 | Identidade para comandos de chaves Pix F001. | 6; depende do vínculo G01. | **Pendente.** A SPI `IIdentidadeChavesPixConsulta` existe; a busca em infraestrutura/backend não identificou provedor de produção. O adaptador de conta não substitui essa identidade. | Ligar a sessão ao cliente da F001 e validar isolamento, sem aceitar o titular do navegador como autoridade. | [V1]; [R6]. |

## Cadastro, crédito e limites

| ID | Pendência / impacto | Responsável e envolvidos | Situação atual | Entrega necessária / conclusão | Fontes |
|---|---|---|---|---|---|
| G06 | Referências da abertura: CEP/IBGE, ocupações, termos e limites por qualificação. | Grupo define fontes/políticas; 2 implementa `IReferenciasCadastrais`. | **A definir / pendente.** Contrato consumidor existe; provedor real não identificado em infraestrutura/backend. | Publicar referências e versões reais; resolver IBGE no servidor e fornecer os quatro limites sem valores fictícios. | [P2], entradas de negócio; [F5]. |
| G07 | Verificação documental e restrições da abertura. | Grupo define fonte; 2 implementa `IValidacaoCadastral`, em coordenação com 6 quando aplicável. | **A definir / pendente.** Provedor de produção não identificado. | Integrar comprovação documental, compatibilidade e restrições. CPF copiado do formulário não comprova documento verificado. | [P2], entradas de negócio; [F5]. |
| G08 | Suporte operacional a contas conjuntas. | 1: modelo/titularidade; 2: abertura; consumidores de titularidade acompanham o contrato. | **Parcial.** O adaptador já recusa conta conjunta antes de abrir indevidamente uma individual. A conta operacional ainda mantém um titular. | Entregar o contrato/modelo aprovado de cotitularidade e validar abertura, consulta e uso pelos titulares. A recusa explícita é paliativo. | [P2], P02; [V2]; [F2]. |
| G09 | Consistência da solicitação F005 quando a criação operacional falha. | 2; 1 fornece recusas/contrato da abertura. | **A validar.** [V2] aponta solicitação/cliente gravados antes da recusa. `incluir` não declara transação, mas isso isoladamente não prova ausência de transação externa do D5. | Testar recusa de conta conjunta e falha técnica pelo HTTP real. Garantir rollback ou estado coerente, sem aprovação silenciosa sem conta; ajustar após comprovar o comportamento. | [V2], observação após conta conjunta; `SolicitacaoAberturaContaAplicacaoServico.incluir`; [F3], transações D5. |
| G10 | Tetos e carência dos limites F007. | 6: `ITetosLimitesConsulta`; 2: qualificação; grupo define política. | **A definir / pendente.** SPI consumida, sem provedor de produção identificado. | Fornecer tetos/carência pela qualificação vigente, conciliados com os tetos operacionais F002. Validar solicitação aceita e recusada. | [V2], P1; [R6]; [V7]. |
| G11 | Inicialização dos quatro limites e adoção do contrato público F007. | 1 e 2: abertura; 6: `ILimitesContaInicializacao`. Depende de G10 para a política desse contrato. | **Parcial.** O saque já é encaminhado a `LimitesContaIniciais.garantir`, junto aos outros três limites. O caminho ainda não usa `ILimitesContaInicializacao`. | Conferir atomicidade/valores e alinhar o consumo do contrato com o responsável. Não solicitar novamente o envio do saque como se ele fosse ignorado. | [P2], P03 histórico; [R6]; `AberturaContaAdaptador` e `LimitesContaIniciais`. |
| G12 | Segundo fator da alteração de limites. | 6; envolver o responsável pelo canal de notificações, se utilizado. | **Pendente.** `ISegundoFatorLimites`/Proxy existem; provedor real não identificado. | Validar código, sessão, expiração e recusa; reduções e aumentos exigem a confirmação prevista na F007. | [V2], P2; [R6]; [V7]. |
| G13 | Vigência de aumentos após a carência em todos os consumidores. | 6: efetivação; 1: consumo financeiro; 3 e 5 validam os fluxos dependentes. | **Parcial / a validar.** A base atual chama `efetivar` e persiste em `LimitesContaServico.consultar`. `LimitesVigentesF7Adaptador` ainda lê o repositório diretamente. | Verificar aumento vencido usado em transferência/boleto sem exigir visita prévia à tela F007. Definir a ligação/rotina necessária sem duplicar a regra. | [V2], P3 histórico; [R6]; `LimitesContaServico` e `LimitesVigentesF7Adaptador`. |
| G14 | Política vigente de empréstimos: faixas, taxas, validade, carência, encargos e tributos. | Grupo define parâmetros/fontes; 2 conecta `IParametrosCredito`. | **A definir / pendente.** Contrato presente; provedor real não identificado. | Publicar a política aprovada e validar simulação/contratação. Não deduzir valores ausentes do PDF. | [R2]; [P2], entradas de negócio; [V9]. |
| G15 | Dados da análise de crédito e normalização da renda. | 2: `IDadosAnaliseCredito`; 1: movimentação; 6: identidade; grupo define critérios/fontes. | **A definir / bloqueada por G01.** Faltam fontes completas de qualificação/renda e restrições e critérios para média de movimentação. | Definir janela, divisor, operações elegíveis e conversão das periodicidades de renda; integrar os contratos sem inventar média ou usar o navegador como prova. | [R2]; [P2], entradas de negócio; [V9]. |
| G16 | Disparo automático da cobrança de parcelas F009. | 2 / responsável pelo ambiente de execução, a combinar. | **Pendente por decisão anterior.** Serviço e POST administrativo existem; não há executor automático entregue para esse fluxo. | Quando autorizado, conectar executor com transação, idempotência, encargos e reavaliação de saldo. Não está automaticamente atribuído à F004. | [R2]; [V9], disparo de cobrança. |

## Chaves Pix e dados cadastrais

| ID | Pendência / impacto | Responsável e envolvidos | Situação atual | Entrega necessária / conclusão | Fontes |
|---|---|---|---|---|---|
| G17 | DICT: disponibilidade, cadastro/exclusão e consulta de titularidade. | 6: adaptação F001; grupo define provedor externo. | **Pendente.** `IDictChavesPix` e Proxy existem; adaptador real não identificado. | Conectar provedor e validar unicidade, idempotência por requisição e falhas. Mock não comprova DICT em produção. | [R6]; [V1]. |
| G18 | Regularidade CPF/CNPJ e compatibilidade oficial de nome para chaves Pix. | 6: F001; 2: dados cadastrais, quando aplicáveis; grupo define fonte oficial. | **A definir / pendente.** `IRegularidadeCadastralChavesPix` sem provedor real identificado. | Publicar consulta confiável e tratar indisponibilidade sem aprovação fictícia. Consulta de conta não comprova regularidade cadastral. | [R6]; [V1]. |
| G19 | OTP real e entrega para posse de chave Pix e confirmação de contato. | 6: F001/F006; 4 / mantenedor de notificações apenas no canal acordado; grupo define provedor e-mail/SMS. | **Parcial.** Há contratos de posse F001 e geração/verificação local na F006; falta entrega real. Aviso interno não demonstra e-mail/SMS. | Conectar emissão, entrega, validação, expiração e reenvio conforme cada funcionalidade, sem expor código ou confirmar contato ficticiamente. | [R6]; [V1]; [V6]; `DadosCliente.solicitarContato`. |
| G20 | Correção documental de nome, CPF e nascimento solicitada pela F006. | 2: fluxo documental/cadastro; 6: solicitação e retorno. | **Parcial.** F006 registra a solicitação; processamento documental e ligação efetiva ao cadastro permanecem pendentes. | Definir análise documental e resultado consumível, preservando dados civis até a decisão apropriada. | [R6]; [V6]. |
| G21 | Coerência entre a senha alterada na F006 e a credencial usada no login. | 6 / mantenedor da autenticação. | **A validar.** F006 persiste sua `Credencial`; a segurança consultada usa `InMemoryUserDetailsManager`. Não foi identificada a ponte entre os registros. | Testar alteração → logout → login com nova senha e recusa da anterior. Definir a fonte comum conforme o resultado; persistir a credencial F006 não prova atualização do login. | [V6]; `DadosClienteServico.alterarSenha`; `SegurancaConfiguracao.usuarios`. |

## Execução financeira e documentos

| ID | Pendência / impacto | Responsável e envolvidos | Situação atual | Entrega necessária / conclusão | Fontes |
|---|---|---|---|---|---|
| G22 | Entrada financeira Pix/transferência para execução agendada sem sessão interativa. | 1: operação financeira; 5: consumidor; acordo com 3 sobre composição. | **Pendente.** A transferência atual exige sessão e devolve o registro anterior pelo UUID, inclusive rejeitado. | Publicar cliente/conta explícitos com autorização interna, transação do chamador, deduplicação de efeitos confirmados e recusa temporária reavaliável. Não fabricar sessão ou trocar UUID para contornar idempotência. | [R5]; [V2], P7; `IExecucaoPagamento`. |
| G23 | Registro de cobrança de boleto. | 3: `IRegistroCobrancaBoleto`; grupo define fonte e política. | **Pendente.** Provedor real não identificado; o débito de boleto já entregue não supre essa consulta. | Fornecer títulos/condições e validar pagador/beneficiário/vencimento. Testar prévia e liquidação com fonte válida. | [F3]; [V2], P5; [R5]. |
| G24 | Avisos específicos de rejeição de boleto. | 3: `IAvisoRejeicaoBoleto`; 4 / mantenedor do canal, conforme acordo. | **Pendente.** Provedor específico não identificado. Não confundir com aviso interno já ligado à F004. | Conectar avisos ao cliente/beneficiário e comprovar entrega pelo canal adotado. | [F3]; [R5]. |
| G25 | Provedor composto registrado no executor F004 e formato do destino. | 5: composição/despacho e consumo; 1: ramo Pix/transferência; 3: ramo boleto. | **Bloqueada por G22/G23.** Sem provedor de produção registrado de `IExecucaoPagamento`. `ExecucaoBoletoAgendado` existe, mas atende apenas boleto. | Acordar formatos e compor os três tipos nos arquivos dos responsáveis. Preservar tentativas, atomicidade e deduplicação. Testar vencimento, recusa temporária, repetição e aviso; não registrar boleto sozinho como suporte completo. | [R5]; [V2], P7; [F3]. |
| G26 | Tipo BOLETO no catálogo/filtro de extrato. | 1: enum e lançamento; 5: expectativa de catálogo no teste F014; 3 valida boleto. | **Parcial / depende de acordo.** O adaptador financeiro lança `OUTROS` com referência `BOLETO:...`. F014 consome o enum dinamicamente; seu teste ainda espera o conjunto atual de quatro tipos. | Se confirmado o tipo específico na integração, acrescentá-lo em F002 e atualizar a expectativa do teste F014 de forma coordenada. Não enfraquecer testes nem reclassificar por heurística. | [V2], P6; [F3]; [R5]; `TipoLancamento` e `DocumentoIntegracaoTest`. |
| G27 | Segunda via de boleto/outros tipos sem retrato histórico completo. | Responsável pela origem; para boleto, 3. 5 adapta F014 após receber o original. | **Bloqueada pela fonte histórica.** Transferências já fornecem o retrato. Boleto guarda data/valores, mas não todo o instante/retrato das partes necessário. | Publicar dados originais preservados e conectar F014; não reconstruir com cadastro atual, inventar horário ou alterar a operação. | [R5]; [F14]; `PagamentoBoleto` e `ComprovanteBoleto`. |

## Decisões e validação final

| ID | Pendência / impacto | Responsável e envolvidos | Situação atual | Entrega necessária / conclusão | Fontes |
|---|---|---|---|---|---|
| G28 | Feriados locais e calendário do pós-fixado. | Grupo define política; 1: F013; 3/5: boleto/agendamento; 4 preserva regras próprias F012. | **A definir.** F004 reutiliza a política F003; F013 registra decisão pendente de feriados, usando segunda a sexta. Não presumir uma regra única para todas as funcionalidades. | Confirmar calendários exigidos e dados locais; validar fronteiras sem inventar feriados. | [R5]; [V13]; [F12]. |
| G29 | Fontes de mercado e credenciais de ambiente F013. | 1 / responsável pelo ambiente. | **A validar no ambiente final.** Provedores Banco Central/brapi existem, com fontes de reserva explícitas; não é ausência de implementação. | Configurar token pelo mecanismo existente e conferir origem, atualização e indisponibilidade, distinguindo reserva de cotação real. | [V13]. |
| G30 | Fluxos completos e implantação. | Cada integrante valida seus consumidores; equipe coordena ambiente/demonstração. | **Parcial.** Há evidências anteriores Java/React e de três contextos do 5 em PostgreSQL isolado. Não comprovam todos os fluxos do grupo nem alterações posteriores. | Após as entregas, executar suíte completa, navegador com backend real e PostgreSQL do ambiente. Validar cliente novo, limites, boleto, agendamento, crédito e documentos. Aplicar migração F003 somente se existir esquema anterior. | [R2]; [R5]; [R6]; [F3], persistência. |
| G31 | Confirmação das dependências F010 e dos fluxos de cartão. | 3 confirma F010; 4 confirma conexões F011/F012. | **A confirmar.** Não há relatório específico de integração F010 nas fontes consultadas. Os registros recentes do 4 descrevem débito de fatura/antecipação e devoluções já conectados à F002. | Confirmar F010 → F011 no ambiente atual e registrar apenas lacunas encontradas. O modelo de cartão usado por F011 não comprova toda F010; ausência de relatório não comprova ausência de implementação. | [C]; [PL4]; [F11]; [F12]. |

## Ligações já identificadas e registros históricos corrigidos

“Implementada” abaixo identifica a ligação presente, sem declarar validação completa de todas as regras.

| Item | Situação e alcance | Evidência |
|---|---|---|
| Identidade operacional básica | **Implementada:** `ClienteOperacoesSessaoConsulta` fornece o login. Identidade canônica continua em G01. | [F2]; [V2]. |
| Conta/chave Pix para transferências | **Implementadas:** `ContaChavesPixAdaptador` fornece dados de conta à F001; `ChavePixVinculoAdaptador` resolve vínculos ativos para F002. As dependências F001 continuam listadas. | [R6]; [F2]. |
| Débito operacional de boleto | **Implementado:** `OperacoesContaBoletoAdaptador` atende `IOperacoesContaBoleto` com débito, limite diário e referência idempotente. G23/G25/G26 continuam abertos. | [V2]; [R5]. |
| Saque inicial na abertura | **Encaminhado:** quatro limites inicializados pelo caminho existente. Alinhamento com a SPI pública em G11. | [F2]; [V2]; [R6]. |
| Permissões centrais F005/F009 | **Implementadas em b69e319:** `solicitacaoAberturaConta`, `propostaCredito` e `contratoEmprestimo`. A P06 do integrante 2 foi atendida quanto à publicação; menu/identidade são itens distintos. | Autenticação atual; [P2], P06 histórico. |
| Permissões/rotas F001/F006/F007 | **Preparadas:** campos centrais e rotas registrados; menu em G04. | [R6]; autenticação/roteador atuais. |
| Efetivação por consulta F007 | **Implementada em b69e319:** consulta chama `efetivar` e persiste. Consumo direto fica em G13. | `LimitesContaServico.consultar`; [V2], P3 histórico. |
| Favoritos → transferência → segunda via | **Conectados às fontes disponíveis:** evidência anterior HTTP de transferência real, repetição sem débito duplicado e segunda via CSV. Outros comprovantes em G27. | [R5]. |
| Avisos F004 | **Conectados ao canal interno:** notificação/confirmação transacionais e deduplicadas. Não comprova e-mail/SMS nem execução financeira. | [R5]. |
| Faturas e devoluções | **Conexões registradas:** F011 usa movimentação pública F002; F012 usa conta/transferência existentes. Não foi identificada nova pendência específica do 4 nas fontes recentes. | [PL4]; [F11]; [F12]; [V2]. |

As antigas descrições “saque ignorado”, “ninguém chama efetivar” e “IOperacoesContaBoleto inteiramente ausente” não devem ser repetidas como situação atual. Consultar G11, G13 e G23–G26. Os registros históricos originais foram mantidos.

Requisitos acadêmicos, protótipos, declarações de IA e políticas operacionais adicionais continuam nas validações individuais. Este arquivo trata integração. Os anexos A.5/A.7 ausentes na entrega do 5 tiveram decisões complementares autorizadas para F014 e não foram reabertos como bloqueio sem nova exigência.

## Ordem sugerida

1. Acordar G01 e fontes/políticas de cadastro, crédito, limites e provedores externos.
2. Fechar acesso inicial, permissões faltantes e navegação (G02–G05).
3. Entregar tetos/segundo fator e validar vigência nos consumidores (G10–G13).
4. Entregar os ramos financeiros e compor F004 (G22–G25), com formato acordado entre 1/3/5.
5. Completar catálogo/comprovantes, análise/cobrança e fluxos documentais nos responsáveis.
6. Executar G30 e atualizar cada ID com contrato/commit e evidência de validação do consumidor.

Tarefas independentes podem avançar em paralelo. Este relatório não autoriza editar arquivos de outro integrante.

## Fontes preservadas

[C]: contexto-cesbank.md
[R2]: cadastro/integracao-integrante2.md
[P2]: cadastro/pendencias-integracao-integrante2.md
[R5]: agendamentos/integracao-integrante5.md
[R6]: integracao-integrante6.md
[F2]: operacoesbancarias/funcionalidades/F002.md
[V2]: operacoesbancarias/validacao-F002.md
[F3]: operacoesbancarias/funcionalidades/F003.md
[F5]: cadastro/funcionalidades/F005.md
[V1]: chavespix/validacao-F001.md
[V6]: identidadeacesso/validacao-F006.md
[V7]: operacoesbancarias/validacao-F007.md
[V9]: credito/validacao-F009.md
[V13]: investimentos/validacao-F013.md
[F11]: cartoes/funcionalidades/F011.md
[F12]: contestacoes/funcionalidades/F012.md
[F14]: documentacaobancaria/funcionalidades/F014.md
[PL4]: ia/integrante4/plano.md

- [Mapa de responsabilidades][C].
- [Relatório do integrante 2][R2] e [pendências detalhadas F005/F009][P2].
- [Relatório do integrante 5, incluindo a seção do integrante 2][R5].
- [Relatório do integrante 6][R6].
- Validações de [F002][V2], [F001][V1], [F006][V6], [F007][V7], [F009][V9] e [F013][V13].
- [Registro recente das integrações do integrante 4][PL4].

Quando uma fonte antiga diverge de uma entrega identificada no código atual, essa diferença está explícita acima. Mock ou fonte de reserva não deve ser apresentado como comprovação de provedor real.


## Atualização específica da F005 — 09/12/2026

G08/P02/I1-INT-009: a indisponibilidade descrita na base histórica foi substituída pelo suporte a cotitularidade aprovado pelo usuário. Conta persiste subtipo e titulares, abertura espera todos os aceites autenticados e débitos da simples exigem aprovação de todos para a operação exata. Os quatro limites continuam seguindo a qualificação do solicitante. A integração e seus níveis de validação estão na seção Conclusão da cotitularidade F005 de [integracao-integrante2.md](cadastro/integracao-integrante2.md). Esta atualização não encerra outras pendências deste documento nem afirma homologação PostgreSQL.
