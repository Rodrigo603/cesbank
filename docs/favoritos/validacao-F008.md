# F008 — Implementação, testes e pendências

## Validação adicional — 08/12/2026

Os três testes próprios de contexto (FavoritoContextoTest, AgendamentoContextoTest e DocumentoContextoTest) mantêm H2 como padrão e permitem configurar um banco descartável com `cesbank.test.datasource.url`, `cesbank.test.datasource.username` e `cesbank.test.datasource.password`. Reutilizam os cenários existentes, sem novos testes ou alteração das regras. O cenário HTTP de favoritos cobre transferência real, repetição sem débito duplicado e emissão/download de segunda via CSV. O contexto de agendamentos cobre persistência e avisos transacionais; isso não equivale à execução financeira automática pendente.

Usar somente banco isolado e descartável: esses testes utilizam `create-drop` e dados fictícios. Não apontar para o banco da equipe. Execução aprovada no PostgreSQL 18.6 temporário: 11 testes dos três contextos, sem falhas ou erros. O fluxo financeiro agendado continua dependente dos contratos externos; resultados completos e limites estão no relatório de integração.

## Atualização de integração — 05/12/2026

Estado atual, alterações por arquivo, validações e dependências estão no [relatório de integração do integrante 5](../agendamentos/integracao-integrante5.md). As seções anteriores à integração, preservadas abaixo, registram o estado histórico da entrega original; as pendências já resolvidas nesta integração são discriminadas no relatório atualizado.

## Escopo

Funcionalidade 2 do Integrante 5: cadastro e edição de favoritos. Implementação assistida por IA nesta conversa, orientada pelo PDF, páginas 5–7, AGENTS.md e docs/. A Funcionalidade 1 foi preservada no commit d9b14c8. A Funcionalidade 3 não foi iniciada. Não foram alterados arquivos dos colegas, POMs, configuração global, autenticação, menu ou rotas centrais. Não houve commit nem push desta funcionalidade.

## 1 — Requisitos do professor e PDF

As nove etapas possuem artefatos: F008.md; favorito.feature; projeto.cml validado; domínio; Cucumber/Mockito; projeto.dbml; JPA e seus testes; aplicação/REST; React e seus testes. Testes foram desenvolvidos após o domínio, na ordem do AGENTS.md; não se declara TDD integral.

Código em português, @NullMarked, DDD, CQRS, SPIs e bases D5. Um agregado com uma entidade raiz, Favorito; destinos são valores imutáveis. Domínio sem Spring/JPA. Pesquisa herda Consulta e usa projeções JPQL, filtro obrigatório pelo cliente autenticado e paginação. Escritas genéricas ficam negadas; comandos específicos recebem somente apelido e destino, sem permitir forjar cliente, titular ou validade. Remoção física não é disponibilizada pela API.

| Regra do PDF | Implementação e evidência |
|---|---|
| RN1 — Dados mínimos | PedidoFavorito e DestinoFavorito exigem apelido e exatamente uma forma de destino; conta exige instituição, agência, número e documento. BDD, domínio e formulário testam ausência/mistura; zeros são preservados. |
| RN2 — Apelido único | FavoritoServico verifica por cliente, ignorando o próprio registro e removidos. Chave normalizada também tem restrição única no banco. BDD, testes JPA e de edição. |
| RN3 — Validação do destino | SPI valida formato e retorna dados normalizados e identidade canônica da conta. Pix também exige vínculo existente e nome do titular resolvido. Não se acrescenta existência confirmada de conta bancária como regra de cadastro; a revalidação de destino inválido usa consulta específica que confirma validade para uso. Domínio e HTTP conferem que o nome vem do provedor. Ausência de integração não gera sucesso fictício. |
| RN4 — Destino único | Comparação pela identidade canônica da conta resolvida, mesmo entre chaves diferentes. Validação no serviço e restrição no banco por cliente. BDD e testes JPA. |
| RN5 — Transações independentes | paraUso retorna retrato imutável; edição/remoção não chama nem modifica transação. BDD preserva o retrato anterior. O colega deve persistir o retrato na transferência. |
| RN6 — Invalidade/revalidação | registrarResultadoUso consulta resultado confiável; falha por destino inexistente invalida. paraUso recusa inválido. Revalidação explícita libera somente após consulta bem-sucedida. Retorno antigo/destino anterior é ignorado; indisponibilidade não vira inexistência. BDD, domínio, HTTP e interface. |
| RN7 — Remoção lógica | Marcação removido preserva registro, oculta pesquisa, impede uso/edição/revalidação e libera chaves. BDD, JPA, HTTP e confirmação na interface. |

Decisões confirmadas pelo usuário: comparar apelidos ignorando caixa e espaços nas pontas; permitir novo cadastro de destino removido; validar novamente ao trocar destino. Apenas mudar o apelido preserva a invalidade. Limites de tamanho são técnicos de armazenamento, não tetos de quantidade de favoritos.

O protótipo orientou campos de Pix/conta, titular, lista, teste/revalidação e remoção. Criação e edição ficam em rotas próprias, no mesmo estilo de F004. Não se afirma reprodução visual idêntica nem integração completa com transferências.

## 2 — Simplicidade

Um agregado, uma tabela, valores de destino e três contratos externos mínimos. Não foram implementados Pix, conta, cliente ou transferência. Não há executor, fila, microsserviço, camada de eventos ou processamento financeiro em favoritos. A entrada de resultado é um método interno que o colega chamará; o navegador não pode fabricar um resultado de transferência.

Chaves ativas derivadas ficam nulas na remoção para liberar unicidade sem apagar registros, de forma compatível com PostgreSQL e H2. Bloqueio pessimista serializa edição, remoção, revalidação e uso; uma versão do registro protege atualizações. paraUso deve ser chamado dentro da transação local da transferência. Metadados de validação impedem retorno antigo de invalidar uma revalidação recente.

## 3 — Preservação dos colegas

Comparação com d9b14c8: apenas docs/favoritos/projeto.cml foi modificado entre os arquivos existentes. Os novos arquivos pertencem exclusivamente a favoritos nos módulos já existentes. Nenhum arquivo de agendamentos, inclusive sua documentação, foi modificado. Os testes preexistentes passaram na suíte completa. Isso verifica o escopo dos arquivos e os testes executados; não comprova integrações ainda ausentes.

## Testes executados

- Java completo: **173 testes aprovados**, sem falhas, erros ou ignorados, sendo **32 de F008**: 16 de domínio (9 cenários Cucumber e 7 testes adicionais), 2 de aplicação, 5 de persistência/pesquisa e 9 de backend/inicialização.
- Interface completa: **41 testes aprovados**, sendo **8 de F008**. Cadastro por Pix/conta, dados obrigatórios, campos ocultos, edição, titular, confirmação de remoção, revalidação e recurso de pesquisa D5.
- TypeScript aprovado. Build de validação com entrada principal e favoritos: **436 módulos e 20 arquivos**. Alternativa WebAssembly já existente foi reutilizada devido ao bloqueio da biblioteca nativa pelo Windows; minificação desativada somente na configuração temporária.
- Context Mapper confirmou `has been validated without errors` para projeto.cml de favoritos. DBML e mapeamento relacional conferidos; testes de persistência usam H2. PostgreSQL com os provedores reais ainda não foi validado.
- Navegador com APIs simuladas: lista/titular, recusa de revalidação, cadastro Pix, edição para conta, teste de destino, remoção confirmada, recarga e largura móvel de 390 px passaram. Sem erros de página ou rolagem horizontal da página. As imagens foram inspecionadas.

Logs locais fora do repositório: ../tmp/f008-dominio.log, f008-infraestrutura.log, f008-java.log, f008-http-final.log, f008-frontend.log, f008-build.log e f008-navegador.log. Capturas em ../tmp/qa-f008. Somente dependências já disponíveis foram usadas nesta funcionalidade.

## Pendências com outros integrantes

| Contrato/exportação | Integração necessária |
|---|---|
| IClienteFavoritoConsulta | Cliente associado à sessão pelo módulo de identidade; não usar nome de login como identificador de cliente por suposição. |
| IDestinoFavoritoConsulta | validar verifica formatos/documento e resolve vínculo/titular no Pix; devolve identidade canônica comum à mesma conta, inclusive calculada a partir de dados bancários normalizados. revalidar confirma validade para uso de qualquer destino; também é usado ao trocar destino de um favorito já inválido. Inexistência usa DestinoFavoritoInexistenteExcecao; indisponibilidade é erro distinto. |
| FavoritoServico.paraUso | Módulo de transferências consome o retrato dentro da transação e o preserva em sua operação; inválidos/removidos são recusados. |
| IResultadoUsoFavoritoConsulta e registrarResultadoUso | Módulo de transferências fornece resultado persistido confiável e chama o registro após o resultado, na transação local ou em nova transação após confirmação. Sem essa chamada, invalidação automática entre módulos ainda não ocorre. |
| rotasFavoritos e FavoritoAutorizacoes | Responsáveis pelos arquivos compartilhados registram rotas em RotaProtegida, menu e autorizações no recurso de autenticação. |

Portanto, a implementação local e os testes estão concluídos; **o fluxo real integrado ainda depende desses adaptadores e registros**. Não se declara 100% do sistema integrado. Sem identidade/provedor, o backend informa a dependência pendente; não usa dados fictícios em produção.

## Como validar

Com Java 25 e Maven, na raiz: `mvn -pl ui-backend -am test`. Neste Windows, usou-se o Java já instalado com o IntelliJ, Maven e cache em .m2, modo offline e o agente Mockito já disponível. Não houve alteração dos POMs.

No diretório ui-frontend/src/main/react: `node node_modules/typescript/bin/tsc -b` e `node node_modules/vitest/vitest.mjs run`. Neste computador, os testes usaram ../tmp/f004-ferramentas/vitest-windows.mjs e a biblioteca WebAssembly já existente, sem mudar configurações do projeto.

### Prévia manual isolada

O apoio de validação fica **fora do código do projeto**, em ../tmp/f008-ferramentas. A entrada mostra aviso permanente de dados fictícios e APIs simuladas. Serve para revisar as telas; não valida o backend integrado, formatos reais de documentos, saldo ou transferências. Dados ficam somente em memória e reiniciam quando o servidor é reiniciado.

Depois da compilação de apoio, iniciar na raiz: `node ../tmp/f008-ferramentas/revisar-f008.cjs`. Abrir http://127.0.0.1:4208/. Encerrar com Ctrl+C quando iniciado no próprio terminal.

1. Conferir João válido e Ana inválida na lista; testar Ana e observar que continua inválida.
2. Cadastrar um favorito Pix, selecionando tipo de chave e valor fictício.
3. Editar para dados bancários e conferir preservação dos zeros de agência/conta.
4. Testar/revalidar e remover após confirmação; conferir lista e recarregar.

No provedor de demonstração, conta 99999-9 e chave inexistente@exemplo.com representam destino inexistente; são condições fixas de teste, sem consulta real. As regras de negócio reais são verificadas nos testes Java. A prévia não faz parte do commit da funcionalidade.

Repetir o teste de navegador: `node ../tmp/f008-ferramentas/navegador-f008.cjs`. A compilação de apoio usa compilar-f008.mjs e os mesmos recursos locais reaproveitados de F004. Registrar as rotas centrais e conectar os adaptadores continua necessário para usar as telas com o backend real.

A Funcionalidade 3 permanece parada para revisão e confirmação do usuário.

## Arquivos desta entrega

51 arquivos: 50 novos e um existente alterado, em comparação com d9b14c8.

- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/favoritos/favorito/FavoritoAplicacaoServico.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/favoritos/favorito/FavoritoConsulta.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/favoritos/favorito/FavoritoProjecao.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/favoritos/favorito/package-info.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/favoritos/favorito/spi/IFavoritoAplicacaoRepositorio.java` — novo
- `aplicacao/src/main/java/br/com/cesbank/cesbank/aplicacao/favoritos/favorito/spi/package-info.java` — novo
- `aplicacao/src/test/java/br/com/cesbank/cesbank/aplicacao/favoritos/favorito/FavoritoAplicacaoServicoTest.java` — novo
- `docs/favoritos/funcionalidades/F008.md` — novo
- `docs/favoritos/projeto.cml` — existente alterado
- `docs/favoritos/projeto.dbml` — novo
- `docs/favoritos/validacao-F008.md` — novo
- `dominio-favoritos/src/main/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/DestinoFavorito.java` — novo
- `dominio-favoritos/src/main/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/DestinoValidado.java` — novo
- `dominio-favoritos/src/main/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/Favorito.java` — novo
- `dominio-favoritos/src/main/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/FavoritoAutorizacoes.java` — novo
- `dominio-favoritos/src/main/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/FavoritoIdentificador.java` — novo
- `dominio-favoritos/src/main/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/FavoritoServico.java` — novo
- `dominio-favoritos/src/main/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/PedidoFavorito.java` — novo
- `dominio-favoritos/src/main/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/ResultadoUsoFavorito.java` — novo
- `dominio-favoritos/src/main/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/TipoDestinoFavorito.java` — novo
- `dominio-favoritos/src/main/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/package-info.java` — novo
- `dominio-favoritos/src/main/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/spi/DestinoFavoritoInexistenteExcecao.java` — novo
- `dominio-favoritos/src/main/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/spi/IClienteFavoritoConsulta.java` — novo
- `dominio-favoritos/src/main/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/spi/IDestinoFavoritoConsulta.java` — novo
- `dominio-favoritos/src/main/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/spi/IFavoritoRepositorio.java` — novo
- `dominio-favoritos/src/main/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/spi/IResultadoUsoFavoritoConsulta.java` — novo
- `dominio-favoritos/src/main/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/spi/package-info.java` — novo
- `dominio-favoritos/src/test/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/FavoritoServicoTest.java` — novo
- `dominio-favoritos/src/test/java/br/com/cesbank/cesbank/dominio/favoritos/favorito/FavoritoStepDefinitions.java` — novo
- `dominio-favoritos/src/test/resources/features/favorito.feature` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/favoritos/favorito/FavoritoAplicacaoRepositorio.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/favoritos/favorito/FavoritoJpa.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/favoritos/favorito/FavoritoRepositorio.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/favoritos/favorito/IFavoritoRepositorioJpa.java` — novo
- `infraestrutura/src/main/java/br/com/cesbank/cesbank/infraestrutura/favoritos/favorito/package-info.java` — novo
- `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/favoritos/favorito/FavoritoAplicacaoRepositorioTest.java` — novo
- `infraestrutura/src/test/java/br/com/cesbank/cesbank/infraestrutura/favoritos/favorito/FavoritoRepositorioTest.java` — novo
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/favoritos/favorito/FavoritoControlador.java` — novo
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/favoritos/favorito/FavoritoErroManipulador.java` — novo
- `ui-backend/src/main/java/br/com/cesbank/cesbank/ui/backend/favoritos/favorito/package-info.java` — novo
- `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/favoritos/favorito/FavoritoContextoTest.java` — novo
- `ui-backend/src/test/java/br/com/cesbank/cesbank/ui/backend/favoritos/favorito/FavoritoControladorTest.java` — novo
- `ui-frontend/src/main/react/src/app/favoritos/favorito/EditarFavorito.tsx` — novo
- `ui-frontend/src/main/react/src/app/favoritos/favorito/ErroFavorito.tsx` — novo
- `ui-frontend/src/main/react/src/app/favoritos/favorito/Favorito.test.tsx` — novo
- `ui-frontend/src/main/react/src/app/favoritos/favorito/FormularioFavorito.tsx` — novo
- `ui-frontend/src/main/react/src/app/favoritos/favorito/ListaFavoritos.tsx` — novo
- `ui-frontend/src/main/react/src/app/favoritos/favorito/NovoFavorito.tsx` — novo
- `ui-frontend/src/main/react/src/app/favoritos/favorito/favorito.api.ts` — novo
- `ui-frontend/src/main/react/src/app/favoritos/favorito/favorito.module.css` — novo
- `ui-frontend/src/main/react/src/app/favoritos/favorito/rotas-favoritos.ts` — novo
