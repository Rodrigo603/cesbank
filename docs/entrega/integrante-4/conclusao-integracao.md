# Conclusão da integração do Integrante 4

Vinícius Spósito · F011 e F012 · Base de trabalho `4245eb7` (`origin/main` em 09/12/2026)

O checkout começou limpo no branch local `vinicius/versao-final`, com `docs/entrega/integrante-4/auditoria.md` não rastreado. O trabalho passou para o `main` atualizado, por pedido do integrante, sem PR. O commit dos avisos compactos da F012 (PR #2, ainda não mesclado) foi reaplicado no `main` como `fc66664`. O branch `vinicius/versao-final` e o PR #1 ficaram obsoletos, porque o `main` já contém a integração da F010 com a F011 feita pelo Integrante 3, com o meu trabalho incorporado.

## Fontes

PDF nominal do Integrante 4 (F011 RN1 a RN12, F012 RN1 a RN12, anexo A), AGENTS.md, `docs/cartoes/funcionalidades/F011.md`, `docs/contestacoes/funcionalidades/F012.md`, `docs/pendencias-integracao-grupo.md`, as conclusões dos Integrantes 3 e 5, `docs/cadastro/integracao-integrante2.md` e a minha auditoria (`auditoria.md`, mesma pasta). A matriz completa por RN, com as evidências de código e de teste, continua na auditoria e não é repetida aqui. Abaixo fica só o que mudou de situação.

## Situação das funcionalidades

| Funcionalidade | Situação | Observação |
| --- | --- | --- |
| F011 · compras, fatura e pagamento | Validado | As 12 RNs têm BDD. Compra, recusa por limite, antecipação, fechamento, mínimo e rotativo foram percorridos no navegador com PostgreSQL. RN7 e RN9 (atraso e bloqueio) estão validadas só por BDD. RN2 não gera tarifa porque a especificação não define nenhuma |
| F012 · contestação, devolução e estorno | Validado, exceto RN10 | RN10 (estorno automático) está pronta no domínio, mas não tem fonte real: a F002 debita e credita na mesma transação |
| Integração F010 → F011 | Validado pelo Integrante 3 | O limite da F011 considera as autorizações da F010, e a compra à vista confirmada na F010 vira compra faturada (`confirmarAvista`). Resolve I4-INT-001 e I4-DEC-004 |
| Identidade F005/F006 → F011 e F012 | Implementado e testado nesta execução | Ver a seção seguinte. Resolve a parte do Integrante 4 em I4-INT-007 (G01 do grupo) |
| Aviso interno F012 → F004 | Consumido pelo Integrante 5 | A F004 grava o aviso final das retentativas pelo notificador da F012 |

## Integração feita nesta execução

**Problema.** A abertura de conta da F005 agora cria um vínculo login → cliente (`IVinculoAcessoCadastro`), e as contas e transferências de um cliente novo ficam gravadas com o identificador do cadastro, não com o login. A F011 e a F012 procuravam as contas pelo login do titular do cartão ou da sessão. Para esse cliente, o pagamento da fatura e a antecipação respondiam "sem conta", e as transferências dele não apareciam para contestar.

**Correção.** Usei o mesmo contrato e a mesma regra do `ClienteOperacoesSessaoConsulta` (Integrante 1): um vínculo provisionado troca o login pelo cliente, e sem vínculo continua valendo o login, como nas contas que já existiam.

- `ContaCorrenteClienteAdaptador` traduz o titular do cartão antes de escolher a conta a debitar.
- `ContestacaoAplicacaoRepositorio` traduz o login da sessão antes de listar as transferências contestáveis.
- `ObjetosContestaveisAdaptador` devolve o titular da transferência pelo login quando ela é do usuário da sessão, porque a contestação identifica o dono pelo login. Assim a regra RN002 (só o próprio cliente contesta) continua no domínio, sem mudança.

Os construtores antigos continuam existindo, sem vínculo, para os testes e para quem já os usava.

## Arquivos criados ou alterados

| Arquivo | Autoria | Motivo |
| --- | --- | --- |
| `infraestrutura/.../contestacoes/contestacao/ClienteOperacional.java` (novo) | Meu | Tradução login → cliente da F012, numa classe só do pacote |
| `infraestrutura/.../contestacoes/contestacao/ObjetosContestaveisAdaptador.java` | Meu | Titular da transferência pelo login do usuário vinculado |
| `infraestrutura/.../contestacoes/contestacao/ContestacaoAplicacaoRepositorio.java` | Meu | Transferências contestáveis do cliente vinculado |
| `infraestrutura/.../cartoes/cartaocredito/ContaCorrenteClienteAdaptador.java` | Meu | Débito da fatura e da antecipação na conta do cliente vinculado |
| `infraestrutura/src/test/.../cartaocredito/ContaCorrenteClienteAdaptadorTest.java` | Meu | Novo caso: débito na conta de um cliente aberto pela F005 |
| `ui-frontend/.../contestacoes/contestacao/Contestacoes.tsx`, `Contestacoes.test.tsx`, `contestacoes.module.css` | Meus (CSS com a Rafa) | Avisos compactos, reaplicados do PR #2 |
| `docs/entrega/integrante-4/auditoria.md`, `conclusao-integracao.md` | Meus | Relatórios |
| `declaracao-uso-ia.pdf` (raiz) | Comum da equipe | Declaração de uso de IA, pedida pelo integrante |

Nenhum arquivo de colega foi alterado. Os conflitos do merge com a F010 foram resolvidos ficando com a versão do Integrante 3 que está no `main`.

## Testes e compilações

| Comando | Resultado |
| --- | --- |
| `mvn verify -Dskip.npm -Dskip.installnodenpm` | BUILD SUCCESS, 704 testes, 0 falhas (dominio-cartoes 85, dominio-contestacoes 43, infraestrutura 148, ui-backend 77) |
| `tsc -b` | Sem erros |
| `vitest run compracartao fatura contestacoes cartaocredito App --maxWorkers=2` | 25 arquivos, 95 testes, todos passaram |
| `vitest run` (todo o front, junto com o Maven) | 5 arquivos e 16 testes passaram; 22 arquivos não rodaram por tempo esgotado do worker, limitação do ambiente com o Maven rodando ao mesmo tempo |

O teste novo de identidade é de integração com banco (`@DataJpaTest`, H2) e usa um vínculo de teste no lugar do adaptador da F005. Os BDD da F011 e da F012 usam dublês. Os percursos de navegador foram feitos com PostgreSQL local na rodada de 08/12, antes desta mudança. Nesta execução não repeti o navegador, para ganhar tempo, e não testei de ponta a ponta um cliente aberto pela F005 pagando a fatura: isso está coberto só pelo teste com banco.

## Pendências da auditoria

| ID | Situação |
| --- | --- |
| I4-INT-001 | Resolvida. A integração da F010 está no `main` (`b18723f`) |
| I4-LOC-002 | Resolvida. Avisos compactos no `main` |
| I4-INT-003 | Aberta (Integrante 3). A F010 lê a hora real em `CartaoCreditoAplicacaoServico.agora()`, e a F011 usa o relógio da demonstração. Só afeta a demonstração com o relógio avançado |
| I4-DEC-004 | Resolvida pelo Integrante 3 com `confirmarAvista` |
| I4-INT-005 | Resolvida. `rotas-cartao-credito` está ligado em `rotas.tsx` |
| I4-INT-006 | Aberta, sem impacto. A consulta de contas segue no arquivo JPA do Integrante 3 |
| I4-INT-007 | Resolvida do meu lado. Depende do vínculo da F005 estar provisionado, que é responsabilidade do Integrante 2 |
| I4-INT-008 | Aberta (Integrantes 1 e 4). Duas contas de demonstração para `u` |
| I4-INT-009 | Aberta (Integrante 1). Não incluí `CARTAO` em `TipoLancamento`: a coluna é enum e o banco local já existente rejeitaria o valor novo sem migração. Pagamentos de fatura seguem como `OUTROS` no extrato |
| I4-LOC-009, I4-LOC-010 | Abertas. Testes de `AplicacaoRepositorio` e dos adaptadores de integração ainda faltam. Não bloqueiam regra nenhuma |
| I4-INT-011 | Aberta sem solução local (RN10 da F012) |
| I4-DEC-012 a I4-DEC-016 | Abertas, de decisão do grupo (tarifa, códigos de erro do A.6, formatos do A.7, prévia do rotativo, relógio do lançamento) |

## Como testar

**Interface.** Suba o backend (`mvn -pl ui-backend spring-boot:run -Dspring-boot.run.profiles=local`) e o front na porta 4200. Entre como `u`/`u`:

1. Em **Compras no cartão**, simule e confirme uma compra parcelada. Uma compra acima do limite é recusada.
2. Em **Faturas**, veja a fatura aberta, antecipe uma parcela e, depois de avançar o relógio da demonstração 30 dias, pague o mínimo. A fatura seguinte mostra o saldo levado e os encargos.
3. Em **Contestações**, conteste uma compra ou transferência. A cobrança da compra fica suspensa.
4. Entre como `a`/`a`, em **Atendimento**, inicie a análise e decida. Procedente gera o estorno na fatura ou a devolução na conta.

**API** (relativa a `/backend`, com o cookie de sessão e o token CSRF do cliente D5): `cartoes/compra-cartao/{simular,comprar,antecipar}`, `cartoes/fatura/{faturas,pagar}`, `contestacoes/contestacao/{abrir,iniciar-analise,prorrogar,decidir,encerrar}`, `demonstracao/relogio/avancar`.
