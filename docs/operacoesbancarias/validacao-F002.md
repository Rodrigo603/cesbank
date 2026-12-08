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
| Cenários BDD | Atendido | `dominio-operacoesbancarias/src/test/resources/features/transferencia.feature` (28 cenários) e `dominio-investimentos/src/test/resources/features/aplicacao.feature` (22 cenários) |
| Automação BDD com Cucumber | Atendido | `TransferenciaStepDefinitions` e `AplicacaoStepDefinitions`; todos passando |
| Níveis preliminar, estratégico, tático e operacional do DDD | Atendido | Preliminar: descrição e regras; estratégico: subdomínios principais e `ContextMap` (investimentos Downstream-Upstream operacoesbancarias); tático: agregados, objetos de valor, serviços, repositórios; operacional: código D5 |
| Arquitetura limpa | Atendido | Domínio em Java puro com SPIs; infraestrutura implementa as SPIs; dependências apontam para o domínio |
| Padrões de projeto (4 ou mais no grupo) | Contribuição: Strategy | Seção "Padrão de projeto" abaixo |
| Persistência com mapeamento objeto-relacional | Atendido | Entidades JPA `ContaBancariaJpa`, `TransferenciaJpa`, `LancamentoContaJpa`, `ProdutoInvestimentoJpa`, `AplicacaoJpa`; modelo em [projeto.dbml](projeto.dbml) |
| Camada de apresentação web | Atendido | Telas em `ui-frontend/src/main/react/src/app/operacoesbancarias` e `.../investimentos`, ligadas em `rotas.tsx` e no menu |
| Declaração de uso de IA | **Pendente** | Houve uso de IA (Claude Code): entregar as interações exportadas |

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
| RN016 Abertura pelo cadastro | `ContaBancariaServico.abrir`, `AberturaContaAdaptador`, `LimitesContaIniciais` | abertura, abertura repetida |
| RN017 Movimentação por integração | `LancamentoContaServico.movimentar`, `OperacoesContaAdaptador` | sem saldo, mesma referência, crédito |
| RN018 Consulta de conta para chaves | `ContaChavesPixAdaptador` | coberto pelo F001 |
| RN019 Débito do boleto | `OperacoesContaBoletoAdaptador`, `TransferenciaServico.avaliarDebitoDiario`, `LancamentoConta.PREFIXO_REFERENCIA_BOLETO` | débito de boleto acima do limite diário; `OperacoesContaBoletoAdaptadorTest` |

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
