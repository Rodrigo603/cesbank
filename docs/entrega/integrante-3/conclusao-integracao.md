# Conclusão da integração do Integrante 3

Rodrigo Dantas · F003 e F010 · Base de trabalho `57f0a68`

O checkout isolado começou limpo. O checkout original da `main` tinha alterações anteriores em `README.md` e `infraestrutura/pom.xml`, além de arquivos não rastreados. A implementação e a validação foram feitas em `ent3`. Os commits locais foram autorizados depois da validação.

## Fontes e critérios

O AGENTS.md, a documentação de divisão do grupo, as especificações F003/F010, as passagens da F2 e F4, a auditoria do grupo e os modelos dos subdomínios orientaram a integração. O PDF nominal de Rodrigo Dantas identifica F3 e F10. A versão desktop do Integrante 3 inclui as 14 regras da F3, as 12 da F10 e os protótipos detalhados. Foram revisadas as telas do protótipo e os fluxos equivalentes do aplicativo. Os protótipos são ilustrativos. A implementação usa o layout e a identidade visual compartilhados do projeto. Para o conflito de posições do Anexo A.8, foi preservada a interpretação já aprovada na especificação F003 e coberta por testes de código de barras e linha digitável.

## F003 — pagamento e agendamento de boletos

| PDF e F003 | Implementação e evidência | Situação |
| --- | --- | --- |
| RN001 e RN002 · códigos, valor e vencimento | `LinhaDigitavel` e catálogo validam os dígitos e o título, incluindo valores e vencimento omitidos no código. Testes unitários, BDD e título vindo do catálogo no fluxo HTTP. | Validado |
| RN003 · liquidação única | `PagamentoBoletoServico` bloqueia o título e a F2 deduplica pela referência. A repetição HTTP retornou conflito sem segundo débito. | Validado |
| RN004, RN005 e RN006 · encargos, vencido e corte | `CondicoesCobrancaBoleto` e `PoliticaLiquidacaoBoleto` calculam a prévia para a liquidação efetiva. Cenários BDD e prévia no navegador. Feriados locais adicionais permanecem sujeitos à política do grupo. | Validado nas condições documentadas |
| RN007 · saldo e limite da execução | A F3 usa `IOperacoesContaBoleto` e o limite vigente da F2/F7. Teste HTTP comprova consumo e rollback em recusa. | Validado |
| RN008 · agendamento | `AgendamentoBoletoIntegracao` agenda na F4. Teste HTTP e varredura real da F4 verificam ausência de débito na programação e débito único na data. | Validado |
| RN009 · retentativas, aviso final e cancelamento | Despachante único integra F2, F3 e F4. A F4 controla a transação das tentativas e o aviso. O boleto pode ser cancelado pelas telas conectadas de agendamento. Casos de política e cancelamento cobertos pela regressão da F4. | Implementado. O cenário completo de saldo insuficiente até o aviso final de um boleto específico não foi repetido pelo navegador |
| RN010 · extrato e comprovante | A F2 grava tipo `BOLETO`. O comprovante teve fluxo real no Chrome e pode ser reaberto pelo código após pagamento. | Validado para o comprovante F3. Segunda via F14 com retrato histórico completo é G27 |
| RN011 · lista e entrada manual | Menu protegido, catálogo de vínculos da sessão e leitura manual convergem para a prévia. O catálogo atual associa logins operacionais. | Validado com catálogo configurado. Consulta direta por CPF depende do vínculo canônico e da fonte de cobrança |
| RN012 · rejeição e aviso | O Observer grava aviso interno para o beneficiário do catálogo na transação da rejeição. O teste verifica a gravação e a autorização. | Validado para o canal interno |
| RN013 · recurso e prazo | O beneficiário vê os recursos pendentes. A API valida o papel e o prazo e recebe evidências em multipart. A rotina diária finaliza recursos não apresentados. O padrão do Cesbank é de cinco dias corridos após a rejeição e admite configuração. | Upload, autenticação, autorização e transição após o quinto dia verificados nos testes de contexto |
| RN014 · evidência e decisão | O pagador autorizado consegue baixar os bytes persistidos. A F3 mantém a rejeição ou liquida após recurso conforme o estado do título. | Download íntegro e rejeição mantida no Chrome com PostgreSQL. Titularidade e aceite do recurso cobertos pela suíte Java |

## F010 — emissão e gestão de cartão

| PDF e F010 | Implementação e evidência | Situação |
| --- | --- | --- |
| RN001 e RN002 · análise e faixa | `PerfilCartaoConsulta` busca a conta da sessão, o cadastro pelo CPF e as movimentações da F2. Usa a mensalização da F5. `PoliticaCartao` aplica o critério e o teto existentes. | BDD, contexto H2 e Chrome com PostgreSQL |
| RN003 · cartão físico por conta | Emissão trava a conta e verifica cartão vigente no repositório partilhado. O teste tenta duas emissões concorrentes. | Validado em H2 |
| RN004 e RN005 · ativação e senha | Só o titular opera sobre o cartão. O backend valida a política e persiste o hash da senha. | BDD e contexto de ativação |
| RN006 · cartão virtual | Persistência de número próprio e descarte individual. O domínio recusa seu uso presencial. | BDD, contexto e criação no Chrome |
| RN007 e RN008 · limites de canal e aproximação | O agregado aplica tetos e verifica a senha acima do limite de aproximação. | BDD e contexto |
| RN009 · reserva, expiração e limite | A F10 e a F11 leem reservas do mesmo cartão e identificam compras já incorporadas. Compras e reservas usam o mesmo bloqueio por cartão. | BDD dos dois lados, contexto e confirmação sem dupla contagem no Chrome |
| RN010 · bloqueio e cancelamento | Estado do agregado, bloqueio por inadimplência da F11 e confirmação de reserva válida. Na tela, a confirmação à vista pede o estabelecimento e grava a compra na F11 na mesma transação. | BDD e contexto, compra à vista visível na F11 e gravada no PostgreSQL |
| RN011 · limite total | Redução aplica o comprometimento integrado e aumento passa novamente pela análise. | Validado por cenários e pela ligação ao cálculo integrado |
| RN012 · renovação | Rotina de renovação consulta validade, atraso e estado, preservando bloqueio da F11. | Regra verificada por BDD. A execução em data real de vencimento não foi aguardada |

## Integração e pendências identificadas

- **I1-INT-004 / G23 / P5** — o catálogo e o débito real da F2 foram exercitados juntos. A demonstração usa configuração explícita. A fonte operacional precisa fornecer um catálogo válido no ambiente final.
- **I1-INT-002 / G25 / P7** — o despachante único é registrado no backend e usa os executores existentes da F2 e da F3. O teste criou e liquidou uma ocorrência real de boleto. A suíte da F2 verifica Pix e transferência agendada.
- **G04 e G31** — rotas, menu e autorizações aditivas da F3 e F10 foram ligados. Os contratos de compra e fatura foram preservados e o cálculo foi conciliado.
- **G24** — rejeição entregue ao canal interno persistente, com registro verificado. A tela oferece ao beneficiário os recursos pendentes. A entrega em outro canal requer um canal e política definidos pelo grupo.
- **G13 e G26** — a base atual já efetiva a leitura de limites e classifica o lançamento como `BOLETO`. Os fluxos da F3 exercitam esses contratos. Nenhum enum foi substituído.
- **G27** — o comprovante da F3 preserva autenticação, linha digitável, valores e data. A segunda via da F14 exige retrato histórico completo e instante original. A fonte atual não traz todos os dados desse retrato. A implantação precisa definir os campos e a fonte autoritativa antes de ampliar a persistência e validar a segunda via. Pagamentos antigos não podem recuperar dados que não foram gravados.
- **G28** — feriados locais adicionais dependem da política do grupo. Para o recurso, Rodrigo autorizou adotar um prazo razoável. Cinco dias corridos são a decisão do Cesbank para este fluxo, em datas civis, sem mover o vencimento. As referências bancárias consultadas no F003.md tratam de procedimentos diferentes.
- **G30** — o aceite final precisa ser repetido com o catálogo e o ambiente da implantação. Nenhum banco compartilhado foi utilizado.
- **Compatibilidade F010** — a confirmação HTTP só com identificador permanece disponível para clientes antigos. Para gravar a compra na F11 sem inventar o estabelecimento, os clientes devem enviar também `estabelecimento`, como faz a interface atual. O aceite de qualquer cliente adicional deve conferir a compra na F11 e a manutenção do limite disponível.

O Integrante 1 pode repetir o roteiro F003 e conferir a redução do saldo, a referência idempotente e a soma no limite diário. O ramo do Integrante 5 já está conectado no despachante único. No ambiente de entrega, repita uma execução da F4 com cada tipo de destino e habilite suas tarefas agendadas. Para fechar G23 e G30, quem mantiver o catálogo deve fornecer a fonte de implantação e validar titularidade com identidades reais. Para fechar G27, quem mantiver a fonte de cobrança deve fornecer os dados históricos faltantes para que a F3 os preserve no pagamento e a F14 os consuma. Para fechar G28, o grupo deve definir e testar o calendário local quando aplicável.

## Roteiro de execução

1. Use um banco isolado e configure `CESBANK_DB_URL`, `CESBANK_DB_USER` e `CESBANK_DB_PASSWORD` conforme o README. Na raiz, execute `mvn -pl ui-backend -am install -DskipTests` e `mvn -pl ui-backend spring-boot:run "-Dspring-boot.run.profiles=local"`. Em `ui-frontend/src/main/react`, inicie o Vite com `npm run dev`. Para a demonstração da F3, configure `CESBANK_BOLETO_REGISTRO_ARQUIVO` com a URI do catálogo F003 antes de iniciar o backend. O prazo padrão é de cinco dias corridos.
2. Entre com `u/u` na demonstração e use **Conta → Boletos**. Selecione o título, confira a prévia e escolha a conta pelo número exibido. Em dia útil após o corte, a confirmação programa a liquidação. Abra **Meus agendamentos** para acompanhar ou cancelar. Com a demonstração ativa, use `CESBANK_DEMONSTRACAO_SENHA_BENEFICIARIO` para habilitar o login `maria` com uma senha definida por quem executa. O beneficiário do título encontra o recurso pendente em Boletos. O pagador consulta e baixa os anexos pelo detalhe do título.
3. Em **Cartões → Meus cartões**, use uma conta ativa em reais cujo CPF tenha cadastro, renda e movimentação elegíveis. Analise, emita e ative. Reserve uma compra, confirme à vista informando o estabelecimento e verifique a compra e o limite nas telas da F11.
4. Entre pela sessão do titular e envie o identificador interno da conta selecionada. Em boletos, comece por `GET /backend/operacoesbancarias/boleto/pesquisa` e consulte a prévia em `GET /backend/operacoesbancarias/boleto/{id}/confirmacao` antes de enviar `POST /backend/operacoesbancarias/boleto/{id}/confirmar`. Em cartões, comece por `GET /backend/cartoes/cartao-credito/pesquisa`, passe por `analise` com a conta selecionada e use `emitir`. Os demais corpos e rotas estão nas [especificações da F003](../../operacoesbancarias/funcionalidades/F003.md) e da [F010](../../cartoes/funcionalidades/F010.md).

## Validação desta execução

| Camada | Comando executado e resultado |
| --- | --- |
| Java 25 · compilação, testes e empacotamento | `mvn -o -B -ntp install -pl '!ui-frontend' -DargLine=-javaagent:<cache-maven>/org/mockito/mockito-core/5.23.0/mockito-core-5.23.0.jar`. O Maven do wrapper usou o Mockito já presente no cache. O reator terminou com `BUILD SUCCESS` em 17 módulos, com 692 testes executados, sem falhas, erros ou ignorados. A primeira rodada revelou CPF repetido no cenário F10, resolvido com CPF separado na preparação do teste. |
| React · compilação | `npm.cmd run build` em `ui-frontend/src/main/react`. TypeScript e Vite passaram. |
| React · testes | `npm.cmd test -- --maxWorkers=1 --testTimeout=20000`. Passaram 95 testes em 24 arquivos. A primeira execução concorrente teve três falhas de tempo ou sequência nas telas F8/F9. As suítes passaram com um único worker, sem edição dos testes dessas funcionalidades. Após os ajustes finais na F3, passou `npm.cmd test -- src/app/boleto/Boletos.test.tsx --maxWorkers=1 --testTimeout=20000`, com dois cenários, incluindo a regressão para autorização do formulário via HTTP 204. |
| Modelo | `mvn -o -q exec:java -f .agents/skills/validar-modelo/scripts/pom.xml "-Dexec.args=validate --input docs/cartoes/projeto.cml"` passou. |
| Ponta a ponta e visual | `node target/validar-entrega.cjs f3`, `node target/validar-entrega.cjs f3reabrir`, `node target/validar-entrega.cjs f10` e `node target/validar-recurso.cjs manter` com a senha de demonstração definida no ambiente. Chrome, Vite, Spring e PostgreSQL 18.7 isolado. Foram inspecionadas as capturas da prévia, do comprovante e do recurso F3, do painel e detalhe F10 e da compra F11. No recurso, o Chrome autenticou as duas partes, enviou o arquivo, comparou nome e bytes do download e confirmou a decisão. O PDF orientou a conferência de campos, ações e fluxo no desktop. Layout responsivo e cada estado visual não foram exercitados no navegador. |
| Persistência real | Consultas `psql` confirmaram um pagamento e um lançamento `BOLETO` de R$ 100,00 na conta 1000000001, com saldo final de R$ 9.900,00. Também confirmaram um cartão ativo e uma compra de R$ 100,00 vinculada à autorização. Na F11, o limite disponível da compra passou de R$ 5.000,00 para R$ 4.900,00 uma única vez. |

Nos testes de contexto, o MockMvc usa controlador, segurança e banco H2 reais. O relógio das simulações de agendamento e expiração é controlado, e pagador e beneficiário usam a autenticação HTTP Basic nos testes de evidência. A demonstração no Chrome fez login pela interface. Para a F10, o cadastro e a movimentação foram preparados somente no banco descartável para satisfazer a carência e a política de crédito. A análise de um cadastro recente recusou a emissão antes desse preparo.

`git status --short --untracked-files=all`, `git diff`, `git diff --cached` e `git diff --check` foram conferidos. Os 93 caminhos modificados ou criados correspondem ao inventário abaixo. O stage está vazio e o checkout original manteve as mudanças anteriores.

## Inventário de arquivos

### F3 própria · aplicação, domínio e contratos do registro, da rejeição e das evidências

- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/operacoesbancarias/boleto/BoletoAplicacaoServico.java`
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/operacoesbancarias/boleto/spi/IArquivosRecursoBoleto.java`
- `dominio-operacoesbancarias/src/main/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/boleto/spi/IRegistroCobrancaBoleto.java`
- `dominio-operacoesbancarias/src/main/java/br/com/cesbank/cesbank/dominio/operacoesbancarias/rejeicaoboleto/RejeicaoBoletoServico.java`

### F3 própria · catálogo, Observer, expiração e persistência de evidências

- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/boleto/AvisoRejeicaoBoletoInterno.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/boleto/ExpiracaoRecursoBoleto.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/boleto/IBoletoRepositorioJpa.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/boleto/RegistroCobrancaBoletoArquivo.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/rejeicaoboleto/ArquivoRecursoBoletoJpa.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/rejeicaoboleto/ArquivosRecursoBoleto.java`

### F3 própria · composição local, API compatível e verificação de integração

- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/operacoesbancarias/boleto/BoletoConfiguracao.java`
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/operacoesbancarias/boleto/BoletoControlador.java`
- `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/operacoesbancarias/boleto/BoletoControladorTest.java`
- `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/operacoesbancarias/boleto/BoletoIntegracaoContextoTest.java`
- `ui-backend/src/test/resources/f003-integracao.csv`

### F3 própria · consulta, pagamento, recibo, recurso e regressão de tela

- `ui-frontend/src/main/react/src/app/boleto/boleto-api.ts`
- `ui-frontend/src/main/react/src/app/boleto/Boletos.test.tsx`
- `ui-frontend/src/main/react/src/app/boleto/Boletos.tsx`
- `ui-frontend/src/main/react/src/app/boleto/InterposicaoRecurso.tsx`
- `ui-frontend/src/main/react/src/app/boleto/PagamentoBoleto.tsx`

### F10 própria · operações, consultas e contratos da aplicação

- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/cartoes/cartaocredito/CartaoCreditoAplicacaoServico.java`
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/cartoes/cartaocredito/CartaoCreditoConsulta.java`
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/cartoes/cartaocredito/CartaoCreditoProjecao.java`
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/cartoes/cartaocredito/CartaoCreditoResumo.java`
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/cartoes/cartaocredito/package-info.java`
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/cartoes/cartaocredito/spi/ICartaoCreditoAplicacaoRepositorio.java`
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/cartoes/cartaocredito/spi/ITransacaoCartao.java`
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/cartoes/cartaocredito/spi/package-info.java`

### F10 própria · cartão, elegibilidade, senha, virtual, autorização e critérios BDD

- `dominio-cartoes/src/main/java/br/com/cesbank/cesbank/dominio/cartoes/autorizacaocompra/AutorizacaoCompra.java`
- `dominio-cartoes/src/main/java/br/com/cesbank/cesbank/dominio/cartoes/autorizacaocompra/spi/IAutorizacaoCompraRepositorio.java`
- `dominio-cartoes/src/main/java/br/com/cesbank/cesbank/dominio/cartoes/autorizacaocompra/spi/package-info.java`
- `dominio-cartoes/src/main/java/br/com/cesbank/cesbank/dominio/cartoes/cartaocredito/CartaoCredito.java`
- `dominio-cartoes/src/main/java/br/com/cesbank/cesbank/dominio/cartoes/cartaocredito/CartaoCreditoServico.java`
- `dominio-cartoes/src/main/java/br/com/cesbank/cesbank/dominio/cartoes/cartaocredito/PoliticaCartao.java`
- `dominio-cartoes/src/main/java/br/com/cesbank/cesbank/dominio/cartoes/cartaocredito/spi/IFaturaCartaoConsulta.java`
- `dominio-cartoes/src/main/java/br/com/cesbank/cesbank/dominio/cartoes/cartaocredito/spi/IPerfilCartaoConsulta.java`
- `dominio-cartoes/src/main/java/br/com/cesbank/cesbank/dominio/cartoes/cartaocredito/spi/ISenhaCartao.java`
- `dominio-cartoes/src/main/java/br/com/cesbank/cesbank/dominio/cartoes/cartaovirtual/CartaoVirtual.java`
- `dominio-cartoes/src/main/java/br/com/cesbank/cesbank/dominio/cartoes/cartaovirtual/spi/ICartaoVirtualRepositorio.java`
- `dominio-cartoes/src/main/java/br/com/cesbank/cesbank/dominio/cartoes/cartaovirtual/spi/package-info.java`
- `dominio-cartoes/src/test/java/br/com/cesbank/cesbank/dominio/cartoes/cartaocredito/CartaoCreditoStepDefinitions.java`
- `dominio-cartoes/src/test/resources/features/cartao-credito.feature`

### F10 própria · persistência e adaptadores da F2, F5 e F11

- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/autorizacaocompra/AutorizacaoCompraJpa.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/autorizacaocompra/AutorizacaoCompraRepositorio.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/autorizacaocompra/IAutorizacaoCompraRepositorioJpa.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/autorizacaocompra/package-info.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/cartaocredito/CartaoCreditoAplicacaoRepositorio.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/cartaocredito/CartaoInfraestruturaConfiguracao.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/cartaocredito/PerfilCartaoConsulta.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/cartaocredito/PosicaoFaturaCartaoConsulta.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/cartaocredito/SenhaCartaoArmazenamento.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/cartaocredito/SenhaCartaoJpa.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/cartaovirtual/CartaoVirtualJpa.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/cartaovirtual/CartaoVirtualRepositorio.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/cartaovirtual/ICartaoVirtualRepositorioJpa.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/cartaovirtual/package-info.java`

### F10 própria · API, titularidade, renovação e contexto integrado

- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/cartoes/cartaocredito/CartaoBackendConfiguracao.java`
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/cartoes/cartaocredito/CartaoCreditoControlador.java`
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/cartoes/cartaocredito/package-info.java`
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/cartoes/cartaocredito/RenovacaoCartaoAgendada.java`
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/cartoes/cartaocredito/TitularCartaoAutenticado.java`
- `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/cartoes/cartaocredito/CartaoCreditoContextoTest.java`

### F10 própria · painel, detalhe, chamadas e eventos de atualização

- `ui-frontend/src/main/react/src/app/cartoes/cartaocredito/cartao-api.ts`
- `ui-frontend/src/main/react/src/app/cartoes/cartaocredito/Cartoes.test.tsx`
- `ui-frontend/src/main/react/src/app/cartoes/cartaocredito/Cartoes.tsx`
- `ui-frontend/src/main/react/src/app/cartoes/cartaocredito/DetalheCartao.tsx`
- `ui-frontend/src/main/react/src/app/cartoes/cartaocredito/eventos-cartao.ts`
- `ui-frontend/src/main/react/src/app/cartoes/cartaocredito/rotas-cartao-credito.ts`

### Próprios · especificações F003 e F010 e relatório desta execução

- `docs/cartoes/funcionalidades/F010.md`
- `docs/entrega/integrante-3/conclusao-integracao.md`
- `docs/operacoesbancarias/funcionalidades/F003.md`

### Compartilhados · autorização e entrada por menu e rota, credencial optativa para beneficiário de demonstração e suporte multipart no cliente HTTP

- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/seguranca/AutenticacaoControlador.java`
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/seguranca/AutenticacaoRecurso.java`
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/seguranca/SegurancaConfiguracao.java`
- `ui-frontend/src/main/react/src/app/App.tsx`
- `ui-frontend/src/main/react/src/app/rotas.tsx`
- `ui-frontend/src/main/react/src/d5/api.ts`

### Compartilhados · persistência do cartão da F10 com a F11 e modelos afetados

- `docs/cartoes/projeto.cml`
- `docs/cartoes/projeto.dbml`
- `docs/operacoesbancarias/projeto.dbml`
- `dominio-cartoes/src/main/java/br/com/cesbank/cesbank/dominio/cartoes/cartaocredito/spi/ICartaoCreditoRepositorio.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/cartaocredito/CartaoCreditoJpa.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/cartaocredito/CartaoCreditoRepositorio.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/cartaocredito/ICartaoCreditoRepositorioJpa.java`

### Colega · F4, composição no despachante único com os ramos F2 e F3

- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/agendamentos/agendamento/AgendamentoConfiguracao.java`

### Colega · F11, exposição e deduplicação no cartão compartilhado, reserva expirada, cenários e documentação

- `docs/cartoes/funcionalidades/F011.md`
- `dominio-cartoes/src/main/java/br/com/cesbank/cesbank/dominio/cartoes/compracartao/CompraCartaoServico.java`
- `dominio-cartoes/src/main/java/br/com/cesbank/cesbank/dominio/cartoes/compracartao/spi/ICompraCartaoRepositorio.java`
- `dominio-cartoes/src/test/java/br/com/cesbank/cesbank/dominio/cartoes/compracartao/CompraCartaoStepDefinitions.java`
- `dominio-cartoes/src/test/java/br/com/cesbank/cesbank/dominio/cartoes/fatura/FaturaStepDefinitions.java`
- `dominio-cartoes/src/test/resources/features/compra-cartao.feature`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/compracartao/CompraCartaoRepositorio.java`
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cartoes/compracartao/ICompraCartaoRepositorioJpa.java`
