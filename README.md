# Cesbank

O Cesbank é um internet banking web desenvolvido como trabalho em grupo da disciplina de Requisitos de Software da Cesar School. A aplicação reúne abertura de conta, movimentações bancárias, cartões, crédito, investimentos e atendimento. O backend usa Java 25, Spring Boot e D5, a interface usa React e TypeScript, e a persistência usa PostgreSQL com JPA/Hibernate.

## Artefatos da entrega

| Artefato | Onde encontrar |
| --- | --- |
| Descrição do domínio e linguagem onipresente | [Contexto do Cesbank](docs/contexto-cesbank.md), [domínio de cartões](docs/cartoes/dominio.md) e [domínio de contestações](docs/contestacoes/dominio.md) |
| Mapa da história do usuário | [Mapa de histórias do Cesbank no FigJam](https://www.figma.com/board/f0EWGTNMrK0ndiGeyFRo9n/Cesbank-%E2%80%93-Mapa-de-Hist%C3%B3rias-do-Usu%C3%A1rio?node-id=0-1&t=nZluWskmpu5F6PLL-1) |
| Protótipo navegável de alta fidelidade | [Cesbank Front](https://github.com/avelinoandre/cesbank-front), com roteiros por funcionalidade e dados fictícios |
| Modelos de domínio e banco de dados | [Context Mapper (CML)](docs/projeto.cml) e [modelo relacional (DBML)](docs/projeto.dbml), com arquivos por subdomínio em [`docs/`](docs/) |
| Cenários BDD e automação | Arquivos `.feature` e suítes Cucumber em `dominio-*/src/test/`. Veja [agendamentos](dominio-agendamentos/src/test/resources/features/) e [operações bancárias](dominio-operacoesbancarias/src/test/resources/features/). |
| Evidências de integração | Integrante 1 ([F002](docs/operacoesbancarias/validacao-F002.md) e [F013](docs/investimentos/validacao-F013.md)) · [Integrante 2](docs/cadastro/integracao-integrante2.md) · [Integrante 3](docs/entrega/integrante-3/conclusao-integracao.md) · [Integrante 4](docs/entrega/integrante-4/conclusao-integracao.md) · [Integrante 5](docs/entrega/integrante-5/conclusao-integracao.md) · [Integrante 6](docs/integracao-integrante6.md) |
| Uso de IA | [Registros por integrante](#uso-de-ia) |

## Funcionalidades por integrante

| Integrante | Funcionalidades | Complexidade |
| --- | --- | --- |
| 1 · Rafael | [F002 Transferências](docs/operacoesbancarias/funcionalidades/F002.md) e [F013 Investimentos](docs/investimentos/funcionalidades/F013.md) | Duas altas |
| 2 · André | [F005 Abertura de conta](docs/cadastro/funcionalidades/F005.md) e [F009 Empréstimos](docs/credito/funcionalidades/F009.md) | Duas altas |
| 3 · Rodrigo | [F003 Boletos](docs/operacoesbancarias/funcionalidades/F003.md) e [F010 Emissão e gestão de cartão](docs/cartoes/funcionalidades/F010.md) | Duas altas |
| 4 · Vinícius | [F011 Compras e faturas](docs/cartoes/funcionalidades/F011.md) e [F012 Contestações, devoluções e estornos](docs/contestacoes/funcionalidades/F012.md) | Duas altas |
| 5 · Caio Mathews | [F004 Agendamentos e recorrências](docs/agendamentos/funcionalidades/F004.md), [F008 Favoritos](docs/favoritos/funcionalidades/F008.md) e [F014 Extratos e segunda via](docs/documentacaobancaria/funcionalidades/F014.md) | Uma média e duas baixas |
| 6 · Maju | [F001 Chaves Pix](docs/chavespix/funcionalidades/F001.md), [F006 Dados cadastrais e senha](docs/identidadeacesso/funcionalidades/F006.md) e [F007 Limites da conta](docs/operacoesbancarias/funcionalidades/F007.md) | Uma média e duas baixas |

As especificações detalham as regras e as condições de cada fluxo. A abertura de conta cobre contas individuais, conjuntas simples e conjuntas solidárias. Nas conjuntas, todos os titulares precisam de cadastro aprovado e aceitar a abertura autenticados em **Conta → Contas conjuntas**; na simples, todos aprovam cada débito, e na solidária qualquer titular movimenta. O cadastro de chaves Pix depende dos provedores de DICT, regularidade cadastral e confirmação de posse. A F014 exporta extratos e reemite comprovantes de Pix, transferências e boletos liquidados com o retrato histórico da conta pagadora. Consulte os relatórios por integrante para acompanhar as integrações.

## Arquitetura

O nível preliminar do DDD reúne a linguagem onipresente e o mapa de histórias. O nível estratégico organiza os subdomínios e suas relações no Context Mapper. O nível tático modela agregados, objetos de valor, serviços e repositórios. O nível operacional leva essas regras ao código, aos testes, à persistência e à interface.

A arquitetura limpa distribui o código entre `dominio-*` para regras de negócio, `aplicacao` para casos de uso, `infraestrutura` para adaptadores e persistência, `ui-backend` para a API REST e `ui-frontend` para a interface web. As interfaces dos repositórios ficam nas camadas de domínio ou aplicação. Os adaptadores JPA as implementam na infraestrutura.

| Padrão | Exemplo no Cesbank |
| --- | --- |
| Strategy | Estratégias de rentabilidade prefixada, CDI e IPCA em investimentos |
| Observer | Observadores de mudanças em contestações para avisos, conta e cartão |
| Decorator | Codificador de células de CSV que aplica proteção antes da exportação |
| Proxy | Encaminhamento das operações de DICT e de segundo fator por interfaces de domínio |
| Template Method | Sequência de cálculo dos encargos de fatura, com etapas específicas por encargo |

## Execução local

Use **JDK 25**, **Maven**, **Node.js 24 com npm** e **PostgreSQL 18**. Confirme a versão do Java usada pelo Maven com `mvn -v`. O script `iniciar.ps1` contém caminhos específicos da máquina onde foi criado. Os comandos abaixo usam o Maven e o npm disponíveis no terminal.

### PostgreSQL local

Cada integrante usa seu próprio PostgreSQL 18 e sua própria senha.
O banco e os dados de cada computador são independentes.

1. Instale o PostgreSQL com o servidor na porta `5432`. No Windows, o [instalador oficial](https://www.postgresql.org/download/windows/) também oferece o pgAdmin e o SQL Shell.
2. Abra o SQL Shell (`psql`), conecte ao banco `postgres` com o usuário administrador `postgres` e execute as linhas abaixo uma por vez. O comando `\password` solicita e confirma a senha do usuário da aplicação.

   ```text
   CREATE ROLE cesbank_app LOGIN;
   \password cesbank_app
   CREATE DATABASE cesbank OWNER cesbank_app;
   ```

3. Teste o acesso ao banco com `psql -h 127.0.0.1 -p 5432 -U cesbank_app -d cesbank -W`. No Windows, se o comando `psql` estiver fora do PATH, abra o SQL Shell pelo menu Iniciar ou use `C:\Program Files\PostgreSQL\18\bin\psql.exe`.

O perfil `local` usa `jdbc:postgresql://127.0.0.1:5432/cesbank` e o usuário
`cesbank_app` por padrão. Para outro endereço ou usuário, configure
`CESBANK_DB_URL` e `CESBANK_DB_USER`. O Hibernate atualiza o esquema local à
medida que as entidades JPA são adicionadas.

Na raiz do projeto, informe a senha de `cesbank_app` e inicie o backend no
mesmo PowerShell. A variável de senha vale apenas para essa sessão. O comando
abaixo também configura o catálogo de boletos de demonstração.

```powershell
$senha = Read-Host 'Senha de cesbank_app' -AsSecureString
$env:CESBANK_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $senha).Password
$catalogo = (Resolve-Path 'docs/operacoesbancarias/funcionalidades/F003-catalogo-demonstracao.csv').Path
$uriCatalogo = ([Uri]::new($catalogo)).AbsoluteUri
mvn -pl ui-backend -am install -DskipTests
mvn -pl ui-backend spring-boot:run '-Dspring-boot.run.profiles=local' "-Dspring-boot.run.arguments=--cesbank.boleto.registro-arquivo=$uriCatalogo"
```

### Frontend

Em outro terminal, a partir da raiz do repositório, instale as dependências e inicie o servidor de desenvolvimento.

```powershell
Set-Location ui-frontend/src/main/react
npm install
npm start
```

Abra [http://localhost:4200/](http://localhost:4200/). O Vite encaminha as chamadas a `/backend` para a porta `8080`. Quando os dados de demonstração estiverem ativos, use o usuário `u` e a senha `u` para acessar os fluxos de cliente.

### Diagnóstico local

- Se o backend falhar ao conectar, execute `pg_isready -h 127.0.0.1 -p 5432` para verificar se o servidor está aceitando conexões. Depois repita o teste com `psql` do passo 3 para validar o usuário, a senha e o banco `cesbank`. Use a porta de `CESBANK_DB_URL` se tiver configurado outra.
- Confira no log de inicialização se o perfil `local` está ativo e se a URL JDBC começa com `jdbc:postgresql:`. Se a URL for `jdbc:h2:mem:`, o backend está usando um banco temporário e os dados são descartados quando ele é encerrado.
- Se **Conta → Boletos** retornar `503`, confira se o backend recebeu a configuração do catálogo ao iniciar. [Configuração do registro de cobrança](docs/operacoesbancarias/funcionalidades/F003.md#fonte-do-registro-de-cobrança)

## Testes e demonstração

Na raiz, execute `mvn -pl ui-backend -am test` para compilar o backend e rodar os testes, incluindo BDD com Cucumber, integração HTTP e persistência. Em `ui-frontend/src/main/react`, execute `npm test` para rodar o Vitest e `npm run build` para verificar o TypeScript e gerar o build de produção.

O teste integrado F003 → F004 valida três tentativas de liquidação de um boleto agendado com saldo insuficiente, falha definitiva sem débito e um único aviso ao cliente. As suítes de contexto de agendamentos, favoritos e documentos passaram também em PostgreSQL 18 isolado. [Comandos e evidências do Integrante 5](docs/entrega/integrante-5/conclusao-integracao.md#como-executar-e-testar)

### Roteiros na interface

- **Revisão de abertura de conta.** Em uma sessão separada, entre como administrador de demonstração com usuário `a` e senha `a`. Abra **Serviços → Revisar cadastros** para examinar uma solicitação. [Roteiro da F005](docs/cadastro/integracao-integrante2.md#como-executar-e-testar)
- **Boletos e recurso.** Como `u`, abra **Conta → Boletos** para consultar, pagar, agendar ou rejeitar um título do catálogo. Para recorrer, entre como `maria` com a senha padrão `teste123` no perfil `local` e abra **Boletos rejeitados para recurso**. Envie a justificativa e, se necessário, anexe uma evidência de até 1 MB por arquivo. Volte à sessão de `u` para consultar o recurso. [Roteiro da F003](docs/operacoesbancarias/funcionalidades/F003.md#fonte-do-registro-de-cobrança)
- **Emissão e gestão de cartões.** Como cliente, abra **Cartões → Meus cartões**. Selecione uma conta elegível para analisar, emitir e ativar o cartão. No detalhe do cartão, gerencie limites e cartões virtuais ou simule uma compra. [Roteiro da F010](docs/cartoes/funcionalidades/F010.md#como-revisar-no-ambiente-local)
- **Agendamentos, favoritos e documentos.** Em **Meus agendamentos**, confira o estado da ocorrência e o histórico. Use **Favoritos** para cadastrar um destino de transferência e **Serviços → Extrato e comprovantes** para exportar o extrato em PDF/CSV ou solicitar segunda via. Para boletos, use a referência da linha do extrato. [Roteiro e evidências de F004, F008 e F014](docs/entrega/integrante-5/conclusao-integracao.md#como-executar-e-testar)

## Uso de IA

| Integrante | Registros |
| --- | --- |
| 1 · Rafael | [Registro de interações no Claude Code](https://claude.ai/code/cshk_019JEtfXxKWZYMrRJzG1pKkG7NUKfTAZYmcUTs3zeWVW7H) |
| 2 · André | [Conversa 1](https://chatgpt.com/s/cx_6b18f40b191481918d8e6053454c13c1) · [Conversa 2](https://chatgpt.com/s/cx_6b18f420539481919dce04513d9a5d2a) · [Conversa 3](https://chatgpt.com/s/cx_6b18f42b92248191952a00aec96c11ab) · [Conversa 4](https://chatgpt.com/s/cx_6b18f43766808191989038068e184903) · [Conversa 5](https://chatgpt.com/s/cx_6b18f441ebe48191b826f2d80bfebf55) |
| 3 · Rodrigo | [Conversa 1](https://chatgpt.com/s/cx_6b18f3d3f5b881919a74fed2a2efa99e) · [Conversa 2](https://chatgpt.com/s/cx_6b18f4252bd481919c4722766605988e) |
| 4 · Vinícius | [Declaração de uso de IA (PDF)](declaracao-uso-ia.pdf) · [Conversas exportadas e plano de trabalho](docs/ia/integrante4/README.md) |
| 5 · Caio Mathews | [Relatório de uso de IA](docs/ia/integrante5/README.md) |
| 6 · Maju | [Conversa 1](https://chatgpt.com/s/cx_6b18f40422c081919bb90da89702d926) · [Conversa 2](https://chatgpt.com/s/cx_6b18f4acfdac8191a7614ecadf860645) |
