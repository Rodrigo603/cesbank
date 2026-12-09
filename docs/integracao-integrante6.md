# Integração do Integrante 6

Registro da preparação das funcionalidades F1, F6 e F7 para consumo pelos demais módulos. Este relatório descreve o que foi preparado nos arquivos do Integrante 6 e o que continua dependendo de outros responsáveis.

## Funcionalidades preparadas

### F1 — Chaves Pix

Os contratos do domínio estão disponíveis para os adaptadores de identidade, contas, regularidade cadastral, DICT e confirmação de posse:

- `IIdentidadeChavesPixConsulta` para o cliente autenticado;
- `IContaChavesPixConsulta` para titularidade, situação, tipo de pessoa e elegibilidade;
- `IRegularidadeCadastralChavesPix` para regularidade documental e compatibilidade do nome;
- `IDictChavesPix` para disponibilidade, cadastro, exclusão e consulta de titularidade;
- `IConfirmacaoPosseChavePix` para emissão, validação e reenvio de OTP.

Quando um provedor não existe, a F1 informa integração pendente e não confirma uma operação fictícia. A consulta de chave ativa já pode ser consumida pelo adaptador de transferências existente.

### F6 — Dados do cliente

Os endpoints autenticados estão disponíveis para o frontend e para clientes HTTP:

- `GET /backend/identidadeacesso/dados-cliente/me`;
- `POST /backend/identidadeacesso/dados-cliente/me/senha`;
- `POST /backend/identidadeacesso/dados-cliente/me/contato`;
- `POST /backend/identidadeacesso/dados-cliente/me/contato/confirmacao`;
- `POST /backend/identidadeacesso/dados-cliente/me/correcao`.

O cliente não é recebido como autoridade no caminho da operação. O serviço usa a identidade da sessão e mantém os endpoints antigos por compatibilidade.

### F7 — Limites da conta

Além das rotas de consulta, solicitação, confirmação e histórico, o módulo publica `ILimitesContaConsulta`. O contrato permite que transferências, pagamentos e agendamentos consultem o agregado de limites sem duplicar a regra de negócio.

O contrato recebe a conta e o cliente já resolvidos pelo consumidor confiável; a titularidade é verificada pelo serviço de limites. `ILimitesContaInicializacao` também está disponível para a abertura criar os quatro limites na mesma transação, sem que a F7 invoque o fluxo de contas.

## Autorizações centrais preparadas

O recurso de autenticação central agora publica as autorizações de:

- `vinculoChavePix`;
- `dadosCliente`;
- `limitesConta`;
- `solicitacaoAberturaConta`;
- `propostaCredito`;
- `contratoEmprestimo`;
- `agendamento`;
- `favorito`;
- `solicitacaoEmissao`.

As rotas protegidas de F1, F6 e F7 já estão registradas em `ui-frontend/src/main/react/src/app/rotas.tsx`.

## Pendências que continuam externas

| Pendência | Responsável ou dependência | Situação |
|---|---|---|
| DICT, regularidade cadastral e OTP da F1 | Provedores de chaves Pix, Cadastro e Notificações | Contratos prontos; adaptadores reais ausentes. |
| Identidade canônica | Identidade/Acesso e Operações Bancárias | A sessão ainda precisa traduzir login, cliente cadastrado e cliente da conta sem equivalência textual presumida. |
| Qualificação e tetos da F7 | Cadastro | O contrato `ITetosLimitesConsulta` está pronto; a fonte de qualificação vigente ainda precisa ser fornecida. |
| Segundo fator da F7 | Identidade/Acesso ou Notificações | `ISegundoFatorLimites` e Proxy estão prontos; o provedor real ainda não está conectado. |
| Inicialização dos quatro limites na abertura | Cadastro e Operações Bancárias | O contrato `ILimitesContaInicializacao` está pronto; a abertura operacional já grava os quatro limites atomicamente, mas ainda usa o adaptador local de infraestrutura em vez do contrato público e depende de qualificação/tetos válidos. |
| Consumo dos limites | Transferências, boletos e agendamentos | Os consumidores devem usar `ILimitesContaConsulta`; a F7 não implementa débito nem consumo financeiro. |
| Acesso de novo cliente à abertura | Cadastro e política de segurança compartilhada | Não foi liberado artificialmente: o serviço de Cadastro ainda exige autorização. É necessário definir o fluxo seguro e alterar o responsável pela abertura. |
| Menu central | Frontend compartilhado | `App.tsx` ainda precisa incluir os acessos conforme as autorizações publicadas. |
| Correção documental | Cadastro | F6 registra a solicitação; o fluxo documental efetivo permanece no Cadastro. |

### Caminhos ja conectados

- F1 ja e consumida pelas transferencias: `ChavePixVinculoAdaptador` implementa `IChavePixConsulta` e e usado por `TransferenciaServico` para resolver destinos Pix.
- F6 ja usa o caminho `/me`: `DadosClienteControlador` chama `DadosClienteServico.clienteAutenticado()` antes das operacoes de consulta, senha, contato e correcao.
- F7 ja e consumida pelas transferencias: `LimitesVigentesF7Adaptador` implementa `ILimitesVigentesConsulta` e e consultado por `TransferenciaServico` antes do debito.
- A abertura de conta já grava os quatro limites atomicamente; a substituição do adaptador local por `ILimitesContaInicializacao` continua dependendo do arquivo operacional de outro integrante.

### Atualização após o commit b69e319

- Aumentos de limite aprovados são efetivados automaticamente durante a consulta quando a carência terminou.
- O recurso central de autenticação publica as autorizações de F5/F9 e também de `agendamento`, `favorito` e `solicitacaoEmissao`.
- Permanecem externas apenas as fontes reais de identidade, qualificação/tetos, segundo fator, DICT, regularidade cadastral, OTP, notificações e correção documental.

## Limites desta entrega

Não foram alterados controladores, serviços, adaptadores, entidades, testes ou rotas pertencentes aos Integrantes 1, 2, 3, 4 ou 5. Também não foram criados mocks de produção para DICT, OTP, qualificação ou segundo fator.

## Validação

- Compilação Maven até `ui-backend`: aprovada.
- Contexto Spring `AgendamentoContextoTest`: 4 testes aprovados.
- Suíte de domínio de Operações Bancárias: 74 testes aprovados na validação do contrato F7.
- TypeScript e Vitest das funcionalidades do Integrante 6: aprovados na validação anterior.
- Os proxies de DICT e segundo fator também têm testes de contrato para validar entradas e delegação:
  `DictChavesPixProxyTest` e `SegundoFatorLimitesProxyTest`.

As funcionalidades F1, F6 e F7 estão preparadas para integração por contrato. A conclusão ponta a ponta depende das pendências externas listadas acima.
