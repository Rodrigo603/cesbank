# Passagem do I2 — consulta cadastral para integração F5/F7

Data: 08/12/2026. Base e HEAD conferidos antes da implementação: `778af7c`. Árvore inicialmente limpa. A entrega foi validada primeiro em alterações locais; posteriormente o usuário autorizou commit e push dos cinco arquivos desta passagem.

## Escopo e autoria conferidos antes de editar

Lidos AGENTS.md, P03/P05 do registro próprio, relatório da I6 e os quatro pontos de código solicitados. O inventário de `integracao-integrante2.md` e o histórico dos pacotes F5 identificam Cadastro como escopo do I2. Exemplos: `ClienteRepositorio` consta em `5bc3935` (F5); documentos próprios em `74a1e75`/`778af7c`. Isso foi combinado com o escopo funcional informado pelo usuário; nome de autor Git isolado não foi usado para atribuir responsabilidade.

Somente foram criados três arquivos Java em pacotes próprios de Cadastro e este relatório; o único arquivo existente editado é `docs/cadastro/pendencias-integracao-integrante2.md`, próprio do I2. Nenhum arquivo misto, compartilhado ou de colega foi editado. Não houve mudança em conta, limites F7, segurança, POM, repositórios, credenciais, frontend ou contratos existentes.

## IDs e decisões

| ID | Estado | Entrega / dependência |
|---|---|---|
| I1-INT-005 (I2) | Parte de publicação implementada; integração parcial | Fonte de leitura do Cadastro pronta. I6 ainda deve confirmar o consumo e implementar tetos/carência em F7. |
| I1-INT-008 | Parcial: fluxo decidido; ligação externa bloqueada | Usuário confirmou sessão/login → cliente cadastral → Pedido.cliente → ClienteLimites. F5 já cumpre o envio do ID cadastral. Fonte da tradução e provisionamento de login continuam pendentes da I6/grupo. |
| I1-INT-009 | Confirmação pendente | RN11 e exigência de cotitularidade nesta entrega precisam de resposta do grupo. Opções conjuntas continuam desabilitadas e F2 continua recusando. |

A decisão de identidade confirmada pelo usuário é **sessão/login → cliente cadastral → Pedido.cliente → ClienteLimites**. F5 já envia o ID persistido do Cadastro; a consulta nova usa esse mesmo identificador. Não se troca Pedido.cliente por login. A implementação de resolução da sessão depende da fonte confiável e do provisionamento que I6/grupo ainda precisam definir. A confirmação do usuário não foi apresentada como anuência recebida da I6.

## Arquivos entregues

Paths relativos à raiz `cesbank`:

- `dominio-cadastro/src/main/java/br/com/cesbank/cesbank/dominio/cadastro/cliente/spi/IQualificacaoClienteConsulta.java`: contrato aditivo, em pacote já anotado com NullMarked.
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/cadastro/cliente/QualificacaoClienteConsultaAdaptador.java`: componente de leitura que recebe `IClienteRepositorio` e `IReferenciasCadastrais`.
- `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/cadastro/cliente/QualificacaoClienteConsultaAdaptadorTest.java`: cenários de faixas, atualização e falhas.
- `docs/cadastro/pendencias-integracao-integrante2.md`: adendo sobre os três IDs, preservando o histórico.
- `docs/cadastro/passagem-i2-778af7c.md`: esta passagem.

## Contrato e exemplos para I6

```java
// br.com.cesbank.cesbank.dominio.cadastro.cliente.spi
public interface IQualificacaoClienteConsulta {
  QualificacaoVigente consultar(ClienteIdentificador cliente);
  record QualificacaoVigente(QualificacaoCliente qualificacao, LimitesIniciais limites) {}
}
```

`LimitesIniciais` é o record existente de `IReferenciasCadastrais`, na ordem diário, noturno, por transação, saque. Não se criou agregado, tabela ou regra financeira de F7. O adaptador relê o cliente por ID em cada chamada e delega à mesma política usada pela abertura, sem cache de renda/faixa, escrita ou consulta de sessão/CPF. Não oferece endpoint público de dados cadastrais; é um contrato Java interno para consumidor confiável. A transação do fluxo consumidor deve abranger as leituras necessárias.

```java
var vigente = consulta.consultar(new ClienteIdentificador("42"));
var qualificacao = vigente.qualificacao();
var valoresDaFaixa = vigente.limites();
```

O exemplo pressupõe que `42` exista no Cadastro. Para renda mensal de R$ 3.000,00 e ocupação EMPREGADO, a política acadêmica atual retorna diário 3000.00, noturno 500.00, por transação 1500.00 e saque 700.00. Renda ANUAL de 36000 tem o mesmo resultado. Para periodicidade OUTROS, os quatro zeros vêm da política explícita existente para cliente cadastrado; não são fallback por ausência.

Sem cadastro, `AgregadoInexistenteExcecao` é encapsulada em `IllegalStateException` com mensagem `Integração pendente: qualificação indisponível para cliente não cadastrado`, preservando a causa. Falhas da fonte/repositório e qualificação inválida não geram resultado substituto. Identificador nulo é rejeitado; texto de login não deve ser convertido em ID, mesmo quando numérico.

### Conexão necessária da I6

Confirmar a assinatura publicada e adaptar `ClienteLimites` para `ClienteIdentificador` **somente quando o valor for comprovadamente o ID cadastral**, como nas contas abertas pela F5. Definir o comportamento para contas antigas/identidade de outra origem; não inferir pelo formato numérico. Implementar `ITetosLimitesConsulta.consultar` convertendo os valores conforme as regras da F7 e `consultarCarenciaHoras` com a política própria aprovada. Cadastro não publicou número de carência, categoria de tetos nem alegou que limite inicial é automaticamente teto máximo. Confirmar essa interpretação antes de conectar. Preservar indisponibilidade no consumidor, sem fallback.

### Conexão necessária do I1 e decisão do grupo

I1: conferir que a abertura continua gravando o ID cadastral, alinhar com I6 o uso de `ILimitesContaInicializacao` na transação de criação e validar os quatro valores. A troca do caminho atual `LimitesContaIniciais.garantir` pertence aos responsáveis F2/F7.

I6/grupo: executar o fluxo de identidade confirmado pelo usuário, decidindo como o cliente aprovado obtém/ativa login e qual fonte liga unicamente login e cliente do Cadastro; definir ausência, duplicidade e titularidade. Depois dessa definição, I2 implementa eventual ajuste que couber em F5; o Pedido já leva o ID correto. Grupo: confirmar alcance da RN11 nesta entrega; I1 implementa cotitularidade se exigida. I2 não habilita as opções antes de haver suporte real.

## Validação

### Compilação e testes Java

Execução final em 08/12/2026, concluída às 21:53:37 (America/Sao_Paulo): **BUILD SUCCESS**, 17 projetos do reactor, **636 testes em 98 suítes**, zero falhas, erros ou ignorados. Inclui **11 testes novos** de `QualificacaoClienteConsultaAdaptadorTest`, aprovados. Totais apurados dos XMLs Surefire dos módulos do reactor; não reaproveitados do relatório histórico.

Comando PowerShell efetivamente utilizado, a partir da raiz `cesbank` (redirecionamento de saída para `../tmp/i2-qualificacao-install.log`):

```powershell
$env:JAVA_HOME = (Resolve-Path '../tmp/jdk25/jdk-25.0.5.1+2').Path
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
& 'C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2025.2\plugins\maven\lib\maven3\bin\mvn.cmd' -o -B '-DargLine=-javaagent:C:/Users/andre/.m2/repository/org/mockito/mockito-core/5.23.0/mockito-core-5.23.0.jar' install -pl '!ui-frontend'
```

É o `mvn -o -B install -pl '!ui-frontend'` solicitado, com caminho explícito do Maven e agente Mockito para Java 25. Nenhum teste foi desabilitado ou enfraquecido. Foram cobertos: fronteiras das três faixas, renda anual, OUTROS, releitura sem cache, cadastro ausente, falhas de repositório/política e argumentos/dependências nulos. Os testes novos usam repositório mockado e a política real dos recursos existentes, sem HTTP externo. As suítes de regressão incluem H2 e HTTP local. Não constituem validação ponta a ponta com F7 ou prova de provisionamento de login.

### Ambiente e tentativas anteriores

`mvn` não estava no PATH; foram usados Maven do IntelliJ e JDK 25 já disponíveis. O cache alternativo `../tmp/m2` estava incompleto; o repositório padrão também carecia de dependências dos plugins install e Spring Boot. Foi necessário completar esse cache com rede, fora de qualquer alteração de POM. As execuções Maven tiveram permissão ampliada para instalar artefatos no repositório local e permitir HTTP loopback nos testes existentes.

Durante o desenvolvimento, a compilação detectou um import incorreto do record aninhado e os testes novos detectaram preparação inadequada de mocks. Ambos foram corrigidos, mantendo as asserções; não se alega TDD integral. O preparo `install` sem `-o` ficou em `../tmp/i2-qualificacao-preparo.log`. Uma execução offline passou todos os testes, mas falhou no repackage por cache incompleto (`../tmp/i2-qualificacao-offline-cache-incompleto.log`). Para completar o cache restante, foi executado o mesmo Maven/JDK/agente com `-B package -pl ui-backend`, aprovado (`../tmp/i2-qualificacao-cache-boot.log`), seguido da repetição offline completa aprovada acima.

Frontend não foi alterado nem testado. Não houve validação em PostgreSQL, navegador ou com fontes documentais reais. Não se declara fluxo F5/F7 ponta a ponta concluído.

### Auditoria de escopo

`git diff --check` aprovado. `git status --short`/`git diff --name-only` conferidos: exatamente os cinco caminhos listados nesta passagem (quatro novos e um documento próprio alterado). Arquivos já rastreados dos colegas permanecem sem diff; arquivos novos estão somente nos pacotes/documentos próprios. A formatação Java foi aplicada exclusivamente aos três arquivos novos. Até o fechamento da implementação não houve operação de publicação. O pedido posterior do usuário autorizou git add, commit e push somente desta entrega, preservando a branch e o histórico. A referência de implementação é a base `778af7c` mais os cinco arquivos listados; o identificador real de publicação será informado após o commit.

## Roteiro de validação conjunta

1. Cadastrar cliente real por fluxo autorizado, após conectar a fonte documental pendente; obter seu ID persistido. Não usar credenciais ou aprovações fictícias em produção.
2. Consultar o contrato com esse ID; comparar qualificação persistida e os quatro valores com a política de Cadastro. Conferir fronteiras 2000/2000.01/5000/5000.01 e renda anual mensalizada.
3. Consultar ID inexistente: exigir indisponibilidade e nenhuma criação/alteração de conta, limite ou credencial.
4. I6 conectar a fonte, decidir interpretação dos tetos/carência e exercitar consulta/alteração da F7; confirmar propagação da indisponibilidade.
5. Após decisão de identidade, testar login autorizado → cliente cadastral → titular da conta; sessão diferente não pode acessar a conta. Novo cliente deve obter credencial pelo fluxo acordado.
6. Enquanto não houver confirmação/suporte RN11, verificar opções conjuntas desabilitadas e recusa 503 pela F2, sem conta criada.
