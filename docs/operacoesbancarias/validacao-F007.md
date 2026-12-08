# F007 — Implementação, validação e pendências

## Escopo

Validação exclusiva da Funcionalidade 7 do Integrante 6, no subdomínio `operacoesbancarias`. A funcionalidade consulta, solicita, confirma e consulta o histórico de alterações dos limites da conta. Não altera saldo, lançamentos, transferências ou pagamentos. Nenhum arquivo de outro integrante, POM, configuração global, menu ou rota central foi alterado por esta documentação.

## Artefatos

- Requisitos: `docs/operacoesbancarias/funcionalidades/F007.md`.
- Cenários Gherkin: `dominio-operacoesbancarias/src/test/resources/features/limites-conta.feature`.
- Modelo e banco: `docs/operacoesbancarias/projeto.cml` e `docs/operacoesbancarias/projeto.dbml`.
- Domínio: agregado de limites da conta, valores de limites, tetos por qualificação, carência, solicitações, confirmação por segundo fator e histórico.
- Padrão Proxy: `SegundoFatorLimitesProxy` valida cliente, código e instante antes de delegar a verificação ao contrato `ISegundoFatorLimites`.
- Persistência: repositório e entidade JPA em `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/operacoesbancarias/limitesconta`.
- REST: controlador em `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/operacoesbancarias/limitesconta`.
- React: consulta e alteração em `ui-frontend/src/main/react/src/app/operacoesbancarias/limitesconta`.

## Regras de negócio e evidências

| Regra | Implementação/evidência local | Integração real pendente |
|---|---|---|
| RN001 — Limites independentes | O agregado mantém os quatro valores separados e considera o período noturno no fuso de negócio. | Conta real e consumidores dos limites. |
| RN002 — Valores e tetos | Valores não negativos e tetos são validados por contrato de política, sem presumir valores de protótipo. | Qualificação vigente fornecida pelo cadastro. |
| RN003 — Reduções imediatas | Solicitações homogêneas de redução ficam aptas a vigorar após confirmação adicional; a entidade registra a confirmação e preserva datas no histórico. | Persistência e política operacional reais. |
| RN004 — Aumentos com carência | Aumentos permanecem pendentes até a data calculada a partir do instante de confirmação; solicitação posterior substitui a pendente. | Política bancária de carência e relógio de produção. |
| RN005 — Solicitações homogêneas | A combinação de aumentos/reduções e a relação entre limite noturno e limite diurno são verificadas antes da confirmação. | Nenhuma regra externa deve ser inferida pelo navegador. |
| RN006 — Segundo fator | O serviço consulta o provedor de segundo fator antes de aplicar a solicitação; código inválido, expirado ou provedor indisponível não deve aplicar alteração. | Provedor de segundo fator ligado à sessão autenticada. |
| RN007 — Histórico | O agregado mantém valores anteriores, solicitados, situação, confirmação, instante de pedido e vigência, incluindo substituição de solicitação pendente; o REST expõe consulta paginada. | Autorização pelo cliente autenticado e consumidores externos. |

## Simplicidade e limites de responsabilidade

Foi mantido um agregado específico para limites e SPIs mínimas para tetos, segundo fator e persistência. Não foram criadas entidades duplicadas de conta, cliente, saldo, transferência ou boleto. A funcionalidade não realiza débitos nem consumo de limites; os consumidores devem consultar os valores efetivos por contrato.

## Preservação das partes dos colegas

Os arquivos da funcionalidade ficam restritos aos pacotes `operacoesbancarias/limitesconta`, à especificação F007 e aos modelos próprios do subdomínio. Não foram alterados os agregados de conta, transferência, boleto ou lançamentos, nem o registro central de rotas, autenticação, POMs ou módulos compartilhados.

## Testes executados

- Java direcionado a F001, F006 e F007: **111 testes aprovados**, sem falhas ou erros; F007 contribuiu com os testes do agregado e seus cenários Cucumber.
- Frontend: não foi localizado arquivo Vitest específico de F007; portanto, não se declara cobertura automatizada de React para esta funcionalidade.
- TypeScript: `tsc -b` terminou com código 0.
- Context Mapper: `docs/operacoesbancarias/projeto.cml` foi validado sem erros (`has been validated without errors`).

## Pendências de integração

| Contrato | Integração necessária |
|---|---|
| Identidade da sessão | Resolver cliente e conta autenticados no servidor; parâmetros enviados pelo navegador não podem autorizar outra conta. |
| Cadastro | Fornecer a qualificação vigente para resolver os tetos. |
| Segundo fator | Verificar código, validade, vínculo ao cliente e disponibilidade do provedor. |
| Consumidores de limites | Consultar limites efetivos sem duplicar a regra em transferências, saques ou pagamentos. |
| Frontend compartilhado | Registrar a rota dentro da área protegida e no menu pelo responsável pelo arquivo central. |

Sem esses adaptadores, a aplicação deve informar a indisponibilidade da integração, sem aceitar confirmação ou aplicar alteração fictícia.

## Contratos para integração

- `GET /backend/operacoesbancarias/limites-conta/{conta}/visualizacao` consulta os limites vigentes.
- `POST /backend/operacoesbancarias/limites-conta/{conta}/solicitar` recebe os quatro valores de limite.
- `POST /backend/operacoesbancarias/limites-conta/{identificador}/confirmar` recebe o código do segundo fator.
- `GET /backend/operacoesbancarias/limites-conta/{conta}/historico` consulta o histórico paginado com `indicePagina` e `tamanhoPagina`.
- `ILimitesContaConsulta.consultar(conta, cliente)` é o contrato de leitura de domínio para consumidores bancários; ele devolve o agregado com os limites efetivos e valida a titularidade.
- `ILimitesContaInicializacao.inicializar(conta, cliente, valores)` cria os quatro limites iniciais dentro da transação do consumidor, valida os tetos disponíveis e rejeita uma conta já inicializada.

O servidor resolve o cliente autenticado pela sessão e valida a titularidade da conta. O contrato de tetos, carência e segundo fator deve ser implementado pelos respectivos provedores; a ausência deles interrompe a operação sem aplicar alteração fictícia.

## Como validar

Na raiz do projeto, com Java 25 e Maven:

```text
mvn -pl dominio-operacoesbancarias -am test
```

Para a suíte direcionada dos três subdomínios do Integrante 6:

```text
mvn -pl dominio-chavespix,dominio-identidadeacesso,dominio-operacoesbancarias -am test
```

No frontend:

```text
cd ui-frontend/src/main/react
node node_modules/typescript/bin/tsc -b
node node_modules/vitest/vitest.mjs run src/app/operacoesbancarias/limitesconta
```

**Situação:** implementação, compilação, persistência e testes locais de F007 foram validados. Permanecem pendentes somente os adaptadores externos de identidade, segundo fator, qualificação e consumidores, conforme o escopo dos contratos.
