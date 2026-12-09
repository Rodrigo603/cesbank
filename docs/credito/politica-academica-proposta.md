# Proposta de política acadêmica de F5/F9 — 08/12/2026

**Estado: aprovada pelo usuário em 08/12/2026; implementada nos arquivos próprios, com as dependências externas abaixo ainda pendentes.** Valores comerciais escolhidos para o exercício CESBank, não taxas consultadas de um banco real. Versão proposta: `academica-2026.12.1`. O plano de arquivos será aprovado antes da implementação.

## F9 — Empréstimo pessoal

| Parâmetro | Proposta |
|---|---|
| Valor mínimo/máximo | R$ 100,00 / R$ 50.000,00 |
| Prazo mínimo/máximo | 3 / 48 meses inteiros |
| Juros nominais | 1% ao mês |
| Comprometimento máximo | 30% da renda mensal, incluindo parcelas dos contratos ativos |
| Validade da simulação | 30 minutos |
| Carência mínima | 30 dias |
| Tarifa de contratação | R$ 0,00 |
| Multa por atraso | 2%, uma única vez por parcela |
| Mora | 1% ao mês, proporcional aos dias de atraso, com base de 30 dias |
| Tributo sobre crédito de pessoa física | Adicional de 0,38%; diário de 0,0082% sobre os principais amortizados e dias respectivos, limitados a 365 dias |
| Executor exclusivo F9 | Verificar vencimentos a cada minuto enquanto a aplicação estiver em execução; recuperar parcelas vencidas após reinício, respeitando referências idempotentes e transações |

Os parâmetros tributários foram conferidos no Decreto nº 6.306/2007, art. 7º, I, b, 2, §1º e §15, no texto atualizado consultado em 08/12/2026: [Câmara dos Deputados](https://www2.camara.leg.br/legin/fed/decret/2007/decreto-6306-14-dezembro-2007-566561-normaatualizada-pe.html). Não se aplicam indiscriminadamente a outras modalidades, pessoas jurídicas ou situações de isenção. A proposta cobre a modalidade acadêmica de empréstimo pessoal à pessoa física descrita em F9.

## Renda e movimentação

- Renda mensal equivalente: diária ×30; semanal ×52/12; quinzenal ×2; mensal ×1; bimestral ÷2; trimestral ÷3; semestral ÷6; anual ÷12. Arredondamento monetário HALF_EVEN a duas casas, mantendo precisão intermediária.
- Periodicidade `OUTROS`: preservar o cadastro e sua descrição, sem interpretar texto livre como frequência. Para crédito, informar ausência de conversão mensal confiável; não inventar uma renda.
- Histórico: média mensal de créditos BRL dos três meses civis completos anteriores, nas contas do próprio cliente. Excluir crédito de empréstimo e transferências entre contas do mesmo cliente. Dividir por três, incluindo meses sem movimento. Exigir média positiva, conforme a regra atual do domínio; não fabricar histórico para cliente novo.
- Qualificação: consultar o cadastro real vinculado ao CPF de F6, por meio dos contratos existentes. O login não se torna Cliente ID numérico por convenção.
- Restrições: depender de fonte real definida pelo grupo. Fonte ausente ou falha técnica significa indisponibilidade, não ausência de restrições. O grupo informou que não há provedor definido nesta data.

## F5 — Referências propostas

- CEP/município/UF/IBGE: consumir o [ViaCEP](https://viacep.com.br/), obtendo e validando município, UF e IBGE no servidor. Tratar CEP inexistente, inconsistência e indisponibilidade explicitamente. Não criar tabela geográfica nem fixar IBGE.
- Tabela institucional de ocupações para o exercício: `EMPREGADO`, `AUTONOMO`, `EMPRESARIO`, `APOSENTADO`, `ESTUDANTE`, `DESEMPREGADO`, `OUTROS`. Não apresentar esses códigos como CBO oficial.
- Documento obrigatório proposto: RG. A exigência, a validade e o conteúdo são verificados localmente; compatibilidade do número/anexo com CPF continua dependendo de evidência real. Não criar provedor que sempre aprove documentos.
- Termos e privacidade: versão acadêmica `academica-2026.12.1`, com textos próprios apresentados para leitura na tela antes do aceite. Não somente alterar a versão sem disponibilizar os textos correspondentes.
- Conta individual: disponível segundo o contrato de F2. Contas conjuntas: comunicar indisponibilidade do provedor, mantendo a RN11 registrada como não integralmente atendida. Não remover silenciosamente o requisito nem criar cotitularidade em F5.

| Renda mensal equivalente | Diário | Por transação | Noturno | Saque |
|---|---:|---:|---:|---:|
| Até R$ 2.000,00 | R$ 1.000,00 | R$ 500,00 | R$ 200,00 | R$ 300,00 |
| Acima de R$ 2.000,00 até R$ 5.000,00 | R$ 3.000,00 | R$ 1.500,00 | R$ 500,00 | R$ 700,00 |
| Acima de R$ 5.000,00 | R$ 6.000,00 | R$ 3.000,00 | R$ 1.000,00 | R$ 1.000,00 |
| `OUTROS`, sem conversão mensal definida | R$ 0,00 | R$ 0,00 | R$ 0,00 | R$ 0,00 |

## Limites que esta aprovação não resolve

Sem serviço documental/restrições, não há aprovação cadastral automática completa nem análise real de restrições de crédito. Também permanecem externos a F5/F9: suporte operacional a contas conjuntas, identidade canônica entre sessão e contas, segurança de abertura para novo cliente e navegação central. As permissões centrais foram entregues pelo responsável no commit b69e319 e incorporadas por fast-forward, sem edição local dos arquivos compartilhados.

Nenhuma política será usada como substituto dessas integrações. A implementação dos arquivos próprios não autoriza editar os arquivos dos responsáveis por elas.

## Decisões desta execução — autorização ampliada de 08/12/2026

O usuário delegou a escolha da fonte cadastral e do fluxo de acesso. Para o escopo acadêmico, adotou-se revisão interna por administrador: evidência vinculada aos anexos por hash, analista, instante, justificativa/fonte e restrições encontradas. A análise automática aguarda esse registro; sua ausência nunca equivale a regularidade. Essa fonte é um registro interno do banco, não uma consulta automática à Receita/Serasa ou um serviço de OCR contratado.

Após aprovação e conta confirmada, o solicitante cria login/senha na sessão que enviou a abertura. O vínculo persistido aponta para o ID cadastral; a credencial usa o agregado de F6 e sua política existente. Novas senhas usam PBKDF2, preservando conferência e histórico de resumos legados. Contas/contratos legados continuam com sua identidade anterior.

Contas conjuntas permanecem explicitamente indisponíveis: faltam regras de aceite dos cotitulares e autorização de movimentação da conjunta simples. O usuário delegou a decisão e foi escolhida a preservação do modelo operacional atual; não se declara a RN11 integralmente entregue. Isso não altera os tipos de conta individuais previstos no PDF.
