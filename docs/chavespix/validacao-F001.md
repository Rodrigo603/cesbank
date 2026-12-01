# F001 — Implementação, validação e dependências

## Escopo

Implementação exclusiva de F001 do Integrante 6, no subdomínio `chavespix`. F6 e F7 não foram iniciadas. Nenhum POM, arquivo de autenticação, menu, rota central ou artefato de outro integrante foi alterado.

## Artefatos

- Requisitos: `docs/chavespix/funcionalidades/F001.md`.
- Cenários Gherkin: `dominio-chavespix/src/test/resources/features/vinculo-chave-pix.feature`.
- Modelo e banco: `docs/chavespix/projeto.cml` e `docs/chavespix/projeto.dbml`.
- Domínio: validação/canonicalização CPF, CNPJ alfanumérico, e-mail, E.164 e UUID v4; estados pendente/ativo/excluído; auditoria, motivos, quotas PF/PJ e diário idempotente.
- Persistência: repositórios D5/JPA, unicidade de chave vigente, histórico de auditoria, diário de requisições e bloqueios técnicos por conta e requestId.
- Aplicação e REST: projeção paginada filtrada pelo titular autenticado e comandos específicos para cadastro, confirmação, reenvio, exclusão e consulta mascarada.
- React: lista, histórico, cadastro, confirmação/reenvio de OTP e consulta de terceiro; rotas exportadas em `rotas-chaves-pix.ts`.

## Cobertura automatizada adicionada

- Testes JUnit de formato, normalização, titularidade, estado do vínculo, auditoria, limites e mascaramento em `dominio-chavespix`.
- Cenários Cucumber F001 para cadastro, recusas, OTP, idempotência, limite, exclusão e consulta de terceiro.
- Testes `@DataJpaTest` de unicidade, histórico, isolamento por cliente/conta e diário idempotente.
- Testes de aplicação para imposição do cliente autenticado, testes HTTP para contratos específicos e testes React para payloads e mascaramento.

## Validação executada

A análise estática do VS Code não reportou erros nos diretórios F001 de domínio, aplicação, infraestrutura, backend ou frontend. Isso não substitui compilação nem execução dos testes.

Não foi possível confirmar a execução do Context Mapper, Maven, TypeScript ou Vitest: o terminal PowerShell do ambiente falhou ao iniciar alguns comandos e, nas tentativas subsequentes, não retornou saída nem código de saída. Portanto, **os testes adicionados ainda precisam ser executados**. Com Java 25 e Maven, os comandos esperados são:

```text
mvn -q exec:java -f .agents/skills/validar-modelo/scripts/pom.xml "-Dexec.args=validate --input docs/chavespix/projeto.cml"
mvn -pl ui-backend -am test
```

A confirmação do Context Mapper deve incluir `has been validated without errors`; saída silenciosa não foi tratada como evidência.

No diretório `ui-frontend/src/main/react`, validar TypeScript e executar somente os testes F001:

```text
node node_modules/typescript/bin/tsc -b
node node_modules/vitest/vitest.mjs run src/app/chavespix/vinculochavepix
```

## Dependências pendentes

Os contratos foram criados localmente, mas os adaptadores reais continuam necessários:

- Identidade/acesso: associar a sessão autenticada ao cliente e entregar autorizações/rotas compartilhadas.
- Operações bancárias: consultar titularidade, estado, conclusão de abertura, identificação e tipo PF/PJ da conta.
- Fonte cadastral/Receita Federal: regularidade do CPF/CNPJ e correspondência oficial de nome.
- DICT: disponibilidade e unicidade global, cadastro/exclusão atômicos e consulta de titular; chamadas devem ser idempotentes pelo `requestId`.
- Notificações/OTP: entrega do código numérico, validação, expiração e reenvio, devolvendo nova expiração.
- Frontend compartilhado: incluir `rotasChavesPix` dentro da rota protegida e no menu; esse registro central foi preservado por escopo.

Sem esses adaptadores, a aplicação responde indisponibilidade e não cria chaves, validações ou sucessos fictícios. A integração financeira/DICT real ainda não está concluída.
