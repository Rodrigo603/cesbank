# F006 — Implementação, validação e pendências

## Escopo

Validação exclusiva da Funcionalidade 6 do Integrante 6, no subdomínio `identidadeacesso`. A funcionalidade consulta dados cadastrais, altera senha e solicita a alteração de e-mail ou telefone. F001 e F007 são funcionalidades do mesmo integrante, mas seus arquivos permanecem separados. Nenhum arquivo de outro integrante, POM, configuração global, menu ou rota central foi alterado por esta documentação.

## Artefatos

- Requisitos: `docs/identidadeacesso/funcionalidades/F006.md`.
- Cenários Gherkin: `dominio-identidadeacesso/src/test/resources/features/dados-cliente.feature`.
- Modelo: `docs/identidadeacesso/projeto.cml`.
- Domínio: agregado de dados do cliente, credencial com resumo e sal individual, histórico de senhas, contato pendente e auditoria.
- Padrão Proxy: `DadosClienteRepositorioProxy` valida o acesso ao repositório cadastral e delega as operações ao contrato `IDadosClienteRepositorio`.
- Persistência: repositórios do agregado em `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/identidadeacesso/dadoscliente`.
- REST: controlador de dados cadastrais em `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/identidadeacesso/dadoscliente`.
- React: consulta e alteração de dados em `ui-frontend/src/main/react/src/app/identidadeacesso/dadoscliente`.

## Regras de negócio e evidências

| Regra | Implementação/evidência local | Integração real pendente |
|---|---|---|
| RN001 — Senha atual obrigatória | O domínio confere a senha atual antes de alterar a credencial; cenários de senha ausente/incorreta cobrem a recusa. | Associação da sessão autenticada ao cliente real. |
| RN002 — Composição da nova senha | O domínio exige tamanho mínimo, letras, números, ausência de repetições consecutivas, rejeita sequências crescentes/decrescentes e impede o uso do CPF ou da data de nascimento. | Política de senha corporativa, se houver regra adicional. |
| RN003 — Proibição de reuso | Resumos anteriores são comparados sem recuperar senha em texto claro. | Persistência definitiva do histórico e política de retenção do ambiente produtivo. |
| RN004 — Armazenamento irreversível | A credencial persiste resumo criptográfico com sal individual; respostas e auditoria não expõem a senha. | Escolha operacional de algoritmo, rotação e gestão de segredos. |
| RN005 — Confirmação de novo contato | E-mail/telefone novo é mantido pendente até o código de confirmação e o contato vigente não é substituído antes da confirmação. | Provedor real de OTP e entrega por e-mail/SMS. |
| RN006 — Dados civis imutáveis | CPF, nascimento e nome não são comandos de alteração desta funcionalidade. | Fluxo cadastral próprio para correção documental. |
| RN007 — Auditoria | Alterações registram instante, canal, tipo e valor anterior mascarado, sem senha em texto claro. | Retenção, consulta autorizada e exportação do log de auditoria. |

## Simplicidade e limites de responsabilidade

Foi mantido um agregado de dados do cliente e contratos SPI para persistência. Não foram criadas entidades duplicadas de cliente, sessão, notificação ou cadastro. O domínio não depende de Spring ou JPA; a infraestrutura concentra o mapeamento persistente e o controlador expõe apenas comandos específicos.

## Preservação das partes dos colegas

Os arquivos da funcionalidade ficam restritos aos pacotes `identidadeacesso/dadoscliente`, à especificação F006 e ao seu modelo. Não foram alterados arquivos de `chavespix`, `operacoesbancarias`, módulos compartilhados, POMs ou registros centrais de autenticação e rotas.

## Testes executados

- Java direcionado a F001, F006 e F007: **111 testes aprovados**, sem falhas ou erros; F006 contribuiu com os testes do agregado e seus cenários Cucumber.
- Frontend: a suíte Vitest existente não possui arquivo de teste específico de F006; portanto, não se declara cobertura automatizada de React para esta funcionalidade.
- TypeScript: `tsc -b` terminou com código 0.
- Context Mapper: `docs/identidadeacesso/projeto.cml` foi validado sem erros (`has been validated without errors`).

## Pendências de integração

| Contrato | Integração necessária |
|---|---|
| Identidade da sessão | Associar a requisição ao cliente autenticado no servidor; o identificador enviado pelo navegador não deve ser autoridade. |
| Notificações/OTP | Entregar, expirar, validar e reenviar códigos de uso único por e-mail/SMS. |
| Cadastro | Encaminhar correções de nome, CPF e nascimento para o fluxo documental apropriado. |
| Frontend compartilhado | Registrar a rota dentro da área protegida e no menu pelo responsável pelo arquivo central. |

Sem esses adaptadores, a aplicação deve informar a indisponibilidade da integração, sem confirmar contato ou alteração de senha fictícia.

## Contratos para integração

- `GET /backend/identidadeacesso/dados-cliente/me` consulta os dados do cliente da sessão.
- `POST /backend/identidadeacesso/dados-cliente/me/senha` altera a senha com `senhaAtual`, `novaSenha` e `canal`.
- `POST /backend/identidadeacesso/dados-cliente/me/contato` solicita contato com `tipo`, `valor` e `canal`.
- `POST /backend/identidadeacesso/dados-cliente/me/contato/confirmacao` confirma o código recebido.
- `POST /backend/identidadeacesso/dados-cliente/me/correcao` registra a solicitação documental.

Os endpoints não recebem o identificador do cliente no caminho. A implementação usa a identidade fornecida pela sessão; o provedor de autenticação continua responsável por associar essa identidade ao cliente real.

## Como validar

Na raiz do projeto, com Java 25 e Maven:

```text
mvn -pl dominio-identidadeacesso -am test
```

Para a suíte direcionada dos três subdomínios do Integrante 6:

```text
mvn -pl dominio-chavespix,dominio-identidadeacesso,dominio-operacoesbancarias -am test
```

No frontend:

```text
cd ui-frontend/src/main/react
node node_modules/typescript/bin/tsc -b
node node_modules/vitest/vitest.mjs run src/app/identidadeacesso/dadoscliente
```

**Situação:** implementação, compilação e testes locais de F006 foram validados. Permanecem pendentes somente os adaptadores externos de sessão, OTP, cadastro e registro de rota central, conforme o escopo dos contratos.
