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
