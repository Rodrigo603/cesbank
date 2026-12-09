# Pendências externas da integração — Integrante 2 (F5/F9)

Registro de 06/12/2026. Base da análise: `72c3b9e9e41ed7aa0866b31448fb511d84b60dc8`. Criado antes da implementação por solicitação expressa do usuário de registrar imediatamente necessidades de alteração em arquivos dos colegas. Plano aprovado posteriormente, incluindo a exceção documental de acrescentar uma seção própria ao relatório `docs/agendamentos/integracao-integrante5.md`, sem modificar seu conteúdo anterior.

## P01 — Acesso de um novo cliente à abertura de conta

- **Responsável:** integrante 6 / responsável pela configuração compartilhada de segurança.
- **Arquivo e ponto:** `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/seguranca/SegurancaConfiguracao.java`, método `autorizar`, regra `requestMatchers(BACKEND).authenticated()`.
- **Ajuste necessário:** definir e publicar o acesso permitido às operações de F5 para abertura por novo cliente, preservando CSRF, validação, controles de abuso e proteção das demais rotas. A política concreta deve ser decidida pelo responsável; não liberar todo o backend.
- **Motivo e impacto:** a página de F5 pode existir fora da rota protegida do React, mas suas operações de referências e inclusão exigem sessão. Um novo cliente sem credencial não consegue abrir a conta.
- **Paliativo do meu lado:** testes com sessão autorizada ou APIs simuladas exclusivamente nos testes. Não equivalem à abertura anônima real. Nenhuma configuração de segurança será alterada por esta integração.

## P02 — Subtipo e titularidade de conta conjunta

- **Responsável:** integrante 1 (F2/operações bancárias).
- **Arquivos e pontos:** `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/contabancaria/AberturaContaAdaptador.java`, método `abrir`; `dominio-operacoesbancarias/src/main/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/contabancaria/ContaBancariaServico.java`, método `abrir`.
- **Ajuste necessário:** disponibilizar suporte operacional ao subtipo já enviado no contrato consumidor de F5, incluindo as regras de conta individual/conjunta simples/conjunta solidária e titulares. Preservar compatibilidade das entradas existentes.
- **Motivo e impacto:** `Pedido.subtipo()` não é utilizado pelo adaptador e a entrada operacional de abertura não o recebe. Confirmar uma conta conjunta sem representar esse subtipo operacionalmente não comprova a RN11 de F5; também afeta a titularidade consultada por F9.
- **Paliativo possível, não implementado nesta entrega:** impedir confirmação silenciosa dos subtipos não suportados e informar indisponibilidade. Exigiria complementar o plano aprovado para alterar o fluxo de aplicação de F5. A entrega atual não corrige a perda operacional do subtipo. Não criar entidade de conta ou mecanismo de cotitularidade em cadastro/crédito.

## P03 — Aplicação operacional do limite inicial de saque

- **Responsáveis:** integrante 1 (abertura operacional) e integrante 6 (F7/limites), conforme o contrato de integração que disponibilizarem.
- **Arquivo e ponto:** `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/contabancaria/AberturaContaAdaptador.java`, método `abrir`, conversão para `LimitesTransferencia` com apenas diário, por transação e noturno; entrada `ContaBancariaServico.abrir`.
- **Ajuste necessário:** disponibilizar uma operação existente ou complementar que inicialize o limite de saque fornecido por F5, atomicamente com a criação, sem tratar limite de saque como limite de transferência. Verificar primeiro se o contrato público de F7 já atende essa inicialização.
- **Motivo e impacto:** o pedido de F5 contém quatro limites, mas o adaptador operacional ignora `limites.saque()`. Sem aplicação operacional, a RN12 de F5 não está integralmente integrada.
- **Paliativo do meu lado:** a leitura de `LimitesContaServico` confirmou operações para consultar/solicitar/confirmar alterações, mas não uma entrada pública específica de inicialização na abertura. `LimitesConta` representa os quatro limites, porém gravar uma entidade diretamente por fora do fluxo não comprova que os mecanismos operacionais os aplicam. Não fazer essa substituição nem inventar confirmação.

## P04 — Navegação central para F5/F9

- **Responsável:** responsável pelo frontend compartilhado (`App.tsx`); autoria exclusiva não presumida.
- **Arquivo e ponto:** `ui-frontend/src/main/react/src/app/App.tsx`, componente `App`, lista central de navegação.
- **Ajuste necessário:** incluir os acessos adequados a F5 e F9, respeitando sessão e autorizações, por composição dos componentes próprios ou links das rotas já existentes. A eventual publicação de permissões centrais deve ser coordenada com identidade/acesso.
- **Motivo e impacto:** as rotas de F5/F9 já existem, mas não há acesso a elas pelo menu central. O fluxo permanece dependente de URL direta ou de navegação restrita às minhas próprias telas.
- **Paliativo do meu lado:** oferecer navegação contextual exclusivamente dentro de F5/F9 e documentar as URLs diretas. Não alterar `App.tsx`, layout ou autenticação compartilhada.

## P05 — Identidade canônica entre sessão, cadastro e conta

- **Responsáveis:** integrante 6 (vínculo da sessão ao cliente) e integrante 1 (contrato operacional de identidade/abertura).
- **Arquivos e pontos:** `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/contabancaria/ClienteOperacoesSessaoConsulta.java`, método `clienteAutenticado`; `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/contabancaria/AberturaContaAdaptador.java`, método `abrir`; `ContaBancariaServico.clienteAutenticado` e verificações de titularidade.
- **Ajuste necessário:** publicar o vínculo confiável entre login e identificador do cliente cadastrado, ou uma consulta que permita a tradução pelos adaptadores consumidores. Todos os fluxos precisam concordar sobre a identidade do titular, sem fabricar equivalência pelo texto do login.
- **Motivo e impacto:** a consulta operacional usa o usuário da sessão, enquanto o adaptador de abertura grava como titular operacional o identificador recebido do cadastro. Sem vínculo, uma conta recém-aberta pode não ser encontrada como própria na sessão do cliente e a análise de F9 não encontra os dados cadastrais corretos.
- **Paliativo do meu lado:** reutilizar `IClienteOperacoesConsulta`. Para obter a qualificação de F9, existe uma tradução consultável: `DadosClienteServico.consultar(login).getCpf()` (F6), seguida de `IClienteRepositorio.buscarPorCpf(new Cpf(cpf))` (F5). Essa tradução permite localizar dados cadastrais quando ambos os registros existem, mas não muda o proprietário gravado na conta nem corrige os filtros de titularidade de F2. Se faltar qualquer vínculo, bloquear a operação dependente com indisponibilidade explícita; não adotar um cliente arbitrário ou criar contas/credenciais de demonstração em produção.

## P06 — Autorizações no recurso central de autenticação

- **Responsável:** integrante 6 / mantenedor do recurso central de autenticação.
- **Arquivos e pontos:** `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/seguranca/AutenticacaoControlador.java`, método `recurso`; `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/seguranca/AutenticacaoRecurso.java`, atributos e getters.
- **Ajuste necessário:** disponibilizar as autorizações de acesso aos agregados de F5/F9 no JSON central, consumindo os serviços de domínio existentes sem mudar suas regras. Manter os campos dos demais integrantes.
- **Motivo e impacto:** hoje a resposta central inclui somente compras no cartão, fatura e contestação. As próprias pendências do relatório do integrante 5 reconhecem o mesmo problema para os agregados dele. A ausência dos campos de F5/F9 impede seguir literalmente o menu do professor baseado em `autorizacoesDe(agregado)`.
- **Paliativo possível, não implementado nesta entrega:** endpoints de autorizações em controladores próprios, usados exclusivamente por componentes próprios, com preferência pela permissão central quando publicada. Exigiria complementar a lista aprovada, que não inclui alterações nesses controladores de produção. Não alterar cache compartilhado nem conceder acesso por falha da consulta. Isso não modifica o menu central sem a entrega de P04.

## Entradas de negócio e fontes ainda não definidas — sem atribuição a um colega

A busca nas implementações de produção não encontrou provedores de `IReferenciasCadastrais`, `IValidacaoCadastral`, `IParametrosCredito` ou `IDadosAnaliseCredito`. Os testes possuem exemplos e mocks, que não são fontes de produção. As próprias documentações `docs/cadastro/validacao-F005.md` e `docs/credito/validacao-F009.md` já registram essas ausências.

- **F5:** definir a fonte adotada de CEP/IBGE, ocupações vigentes, textos/versões dos termos, limites iniciais e evidências de compatibilidade documental/restrições. Não equiparar CPF copiado do formulário a documento verificado.
- **F9:** definir a política vigente (faixas, taxas, encargos, tributos, validade e carência), fonte de restrições e critérios de apuração da movimentação. Os lançamentos existentes podem ser consultados sem criar tabelas, mas não definem por si mesmos janela, divisor ou operações elegíveis para a média.
- **Renda:** `RendaInformada` aceita várias periodicidades e não publica uma conversão mensal. Não multiplicar renda diária/semanal ou interpretar `OUTROS` por convenção inventada. Definir o critério antes de implementar essa parte da análise.

Esses pontos pertencem à definição das integrações de F5/F9; não foram atribuídos automaticamente a outro integrante. Nenhum dado fictício será usado para eliminar indisponibilidade em produção.

## Limites documentais e de execução

- O relatório confirmado, `docs/agendamentos/integracao-integrante5.md`, contém conteúdo de outro integrante. O usuário autorizou especificamente acrescentar somente uma seção de F5/F9. O conteúdo anterior deve permanecer integralmente preservado. Nenhuma exceção foi concedida para código, configuração, menu ou rotas de outros integrantes.
- O disparo automático de parcelas de F9 continua pendente por decisão anterior do usuário. Esta integração não autoriza registrar um executor nem implementar agendamento de F4.
- Os resultados e limites dos testes desta entrega constam de `integracao-integrante2.md`. Adaptadores de ligação e testes com colaboradores simulados não comprovam execução ponta a ponta com fontes reais ausentes.

## Reavaliação de 08/12/2026 — base b673423

Este adendo atualiza os registros de 06/12; os itens anteriores são históricos. O usuário solicitou novo pull e a conclusão do que for possível exclusivamente em seus arquivos de F5/F9. A nova lista de implementação ainda será apresentada para aprovação.

- **P02:** a entrega `b673423` do integrante 1 adicionou `AberturaContaAdaptador.exigirSubtipoSuportado` e `CONTA_CONJUNTA_INDISPONIVEL`. O subtipo não é mais ignorado: contas conjuntas agora são recusadas explicitamente antes da criação. Isso corrige o sucesso indevido, mas não entrega conta conjunta simples/solidária exigida na RN11. O responsável continua sendo o integrante 1; F5 deve consumir o limite do contrato e comunicar a indisponibilidade sem criar cotitularidade.
- **P03:** o adaptador já chama `LimitesContaIniciais.garantir`, incluindo `pedido.limites().saque()` no agregado de F7. A afirmação anterior de perda desse valor foi superada. Ainda falta definir a faixa de qualificação em F5; o relatório do integrante 6 registra que a abertura não utiliza `ILimitesContaInicializacao`.
- **P05:** o adaptador continua usando `pedido.cliente()` como proprietário, enquanto `ClienteOperacoesSessaoConsulta` usa o login. O pull não resolve o vínculo canônico. Traduzir dados por CPF não modifica a titularidade nem os filtros operacionais dos colegas.
- **P01/P04/P06:** não foram alterados no novo pull os arquivos compartilhados de segurança, menu e permissões. Essas dependências não podem ser corrigidas alterando apenas F5/F9.
- **Executor F9:** o usuário reviu expressamente a decisão anterior e autorizou incluir um executor automático exclusivo das parcelas de F9, sem configuração global ou implementação de F4. A autorização substitui a decisão antiga de deixar somente o serviço; o executor ainda não foi implementado.
- **Parâmetros e fontes:** o usuário solicitou uma proposta de política acadêmica para aprovar e confirmou que o grupo não definiu serviço de validação documental. Não há autorização para tratar anexos como comprovados sem uma fonte/evidência válida. A ausência documental/restrições continua explícita e não deve ser eliminada com aprovação fictícia.

## Resultado da implementação aprovada de 08/12/2026

Este estado substitui as pendências antigas quando indicado, sem apagar o histórico:

- **P01 — pendente, integrante 6/mantenedor da segurança:** `/backend/**` continua autenticado e o serviço de cadastro exige usuário autorizado. Arquivos: SegurancaConfiguracao.autorizar e política de inclusão dos serviços de cadastro. Sem alteração compartilhada, novo cliente não conclui abertura anônima. Não liberar globalmente o backend; definir fluxo seguro com o responsável.
- **P02 — pendente, integrante 1:** AberturaContaAdaptador.exigirSubtipoSuportado rejeita contas conjuntas. F5 agora comunica a capacidade real e desabilita as opções indisponíveis, sem substituir conjunta por individual. Para cumprir RN11 integralmente, F2 precisa suportar subtipo e cotitulares.
- **P03 — resolvida quanto aos quatro limites:** ReferenciasCadastraisAdaptador calcula as faixas aprovadas e encaminha diário/noturno/por transação/saque; F2 chama LimitesContaIniciais.garantir. Não consta mais como perda pendente do valor de saque. A identidade de acesso a esses dados ainda depende de P05.
- **P04 — pendente, frontend compartilhado:** F5 tem link no login, mas F9 não está no menu App.tsx. Rotas diretas próprias permanecem disponíveis; inclusão no menu depende de quem mantém esse arquivo.
- **P05 — pendente, integrantes 1/6:** ClienteOperacoesSessaoConsulta retorna login e AberturaContaAdaptador grava Cliente ID. DadosAnaliseCreditoAdaptador consegue consultar renda pela tradução F6 CPF→F5, mas não modifica a identidade proprietária nem os filtros de F2. Resolver o vínculo canônico nos contratos desses responsáveis.
- **P06 — pendente, identidade/acesso/mantenedor central:** AutenticacaoRecurso/AutenticacaoControlador ainda não publicam permissões de F5/F9. O novo GET informacoes não é um atalho de autenticação ou concessão de permissão.
- **P07 — pendente, fonte a definir pelo grupo:** o contrato `dominio-cadastro/.../solicitacaoaberturaconta/spi/IValidacaoCadastral.java`, métodos documentoCompativel e restricoes, não tem implementação real. Falta escolher/contratar uma fonte e definir o contrato de evidências. Impacto: F5 não confirma documentos/compliance; F9 não conclui análise/liberação com restrições reais. Não há paliativo legítimo de produção com lista vazia/sempre aprovado; mocks ficam nos testes.

**Resolvidos nos arquivos próprios:** referências CEP/IBGE/catálogo/consentimentos/faixas; política acadêmica F9 aprovada; renda e histórico de movimentação ligados às fontes disponíveis; ciclo auditável e cancelamento pré-liberação; executor automático exclusivo F9. Fontes ausentes continuam explícitas. O executor substitui a antiga decisão de disparo pendente.

## Atualização remota incorporada antes da publicação

O commit `b69e319` do responsável foi recebido por fast-forward após a implementação própria. Alterou somente LimitesContaServico, AutenticacaoControlador e AutenticacaoRecurso; nenhum deles foi editado ou formatado pelo integrante 2. A auditoria final usa esta base atualizada, com os três arquivos comparados aos bytes do commit remoto.

**P06 resolvida pelo responsável:** o recurso central agora publica solicitacaoAberturaConta, propostaCredito e contratoEmprestimo. Esta pendência não deve mais ser solicitada ao colega. P01/P02/P04/P05/P07 continuam pendentes. O menu central ainda não inclui F9; publicação de permissões não equivale à inclusão do menu.

## Passagem I1 → I2 sobre a base 778af7c — 08/12/2026

- **I1-INT-005 / P03 — parte do I2 implementada; integração parcial:** publicada `IQualificacaoClienteConsulta.consultar(ClienteIdentificador)` no Cadastro, com qualificação persistida e valores da faixa calculados pela política já usada na abertura. Ausência de cadastro lança indisponibilidade explícita. O identificador é o ID cadastral gravado por F5 em `Pedido.cliente`, nunca login. Assinatura entregue para avaliação da I6; ainda não houve confirmação do consumidor. Cabe à I6 implementar `ITetosLimitesConsulta` e definir a carência no seu domínio. Os valores publicados continuam sendo `LimitesIniciais`, não uma nova implementação de limites F7.
- **I1-INT-008 / P05 — fluxo decidido, implementação externa pendente:** o usuário confirmou `sessão/login → cliente cadastral → Pedido.cliente → ClienteLimites`. F5 já envia o ID cadastral no Pedido; mantida essa parte. Ainda faltam a fonte confiável da tradução login → cadastro e a obtenção de credenciais pelo novo cliente. Não implementar conversão por suposição. A tradução F6 login → CPF → Cadastro já usada em F9 não resolve provisionamento. I6/grupo devem definir fonte, unicidade, criação/ativação de credencial e comportamento sem vínculo; I1 deve alinhar a titularidade operacional com essa resolução.
- **I1-INT-009 / P02 — confirmação do grupo pendente:** a RN11 documenta contas conjuntas, mas ainda falta confirmar se a cotitularidade é exigida nesta entrega. Mantidas as opções desabilitadas e a recusa explícita da F2; nenhuma alteração nesses arquivos.

Contrato, exemplos, validação e roteiro para os consumidores estão em `passagem-i2-778af7c.md`. Nenhuma mensagem foi enviada aos colegas e nenhuma anuência deles é presumida.


## Estado atual — execução de 08–09/12/2026

P01/P04/P05 atendidas e validadas; P03 já implementada, agora comprovada com quatro limites no H2; P06 previamente entregue pelo responsável. P07 atendida pela fonte interna auditada escolhida por decisão delegada, sem alegação de serviço oficial. P02/I1-INT-009 permanece parcial: conjuntas indisponíveis. I1-INT-008 tem vínculo/provisionamento reais para novos clientes; I1-INT-005 preserva consulta de qualificação, sem assumir tetos/carência F7. A autorização atual substitui as antigas restrições de autoria. Não remeter aos colegas os ajustes técnicos já executados.

Resultado final: 643 testes Java/101 suítes, 99 testes React/26 arquivos, package/TypeScript/Vite aprovados. Comandos, critérios de fechamento, inventário e limitações estão na seção base 5bac93e do [relatório de integração](integracao-integrante2.md). Afirmações anteriores incompatíveis são históricas. Mantido o registro de TDD parcial; nenhum teste de colega removido ou enfraquecido.


## Atualização de 09/12/2026 — cotitularidade F005

RN11/P02/I1-INT-009 passou a ter suporte a contas individuais, conjuntas simples e conjuntas solidárias, com os titulares persistidos, aceites autenticados e o guardião de débitos da simples. A política foi aprovada pelo usuário. A situação antiga de conjuntas indisponíveis é histórica. Implementação, roteiro, testes HTTP/H2, evidências do navegador e limites estão na seção Conclusão da cotitularidade F005 do [relatório de integração](integracao-integrante2.md). O limite anterior de recuperação da sessão inicial e a ausência de homologação PostgreSQL não foram omitidos nem tratados como resolvidos.
