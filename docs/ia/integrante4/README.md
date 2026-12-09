# Uso de IA na parte do Integrante 4 (F11 e F12)

Vinícius Spósito, Integrante 4. Funcionalidades F11 (compras, fechamento e pagamento de fatura, subdomínio `cartoes`) e F12 (contestação, devolução e estorno, subdomínio `contestacoes`).

## Declaração

Usei o Claude Code (modelo Claude Opus 5.5, da Anthropic), no aplicativo desktop, de 20/11 a 02/12/2026, como assistente de programação em toda a minha parte.

As regras de negócio vieram do meu documento da atividade individual, validado com o professor antes da implementação. Com ele e com o site do D5, a IA montou um plano em nove etapas, cada uma uma fatia vertical: regra no `F011.md` ou `F012.md`, cenários `.feature`, modelo CML validado, domínio, automação no Cucumber, banco (DBML, JPA e teste de repositório), REST e tela React. Em cada etapa a IA escreveu o código e os documentos, rodou os testes e percorreu a tela no navegador; eu acompanhei, tirei dúvidas sobre o domínio (rotativo, encargos, limite) e só liberei a etapa seguinte depois de ver a anterior funcionando.

Os detalhes que o documento não fixava (por exemplo, como o pagamento é liquidado sem a conta da F2, ou como a devolução em conta é feita) foram decididos pela IA a meu pedido e ficaram registrados na seção de decisões do plano, com o motivo de cada um.

## Arquivos

- [Declaração de uso de IA (PDF)](../../../declaracao-uso-ia.pdf).
- `conversa-principal.md`: a conversa inteira, em ordem. Tem as minhas mensagens e as respostas da IA na íntegra. Cada ação da IA (comando, leitura ou edição de arquivo, passo no navegador) aparece numa linha começando com `>`, sem a saída, para o arquivo continuar legível.
- `subagente-01.md` a `subagente-03.md`: pesquisas que a IA delegou a subagentes no começo (o site do D5 e o que o professor espera dos projetos).
- `plano.md`: o plano em etapas, com o andamento e as decisões, como estava no fim do trabalho.

## Como a exportação foi feita

Os arquivos saíram do histórico local do Claude Code por um script. Ficaram de fora as saídas das ferramentas, o raciocínio interno do modelo e as mensagens automáticas do aplicativo. E-mails, senhas e caminhos de pastas temporárias foram trocados por marcações como `[removido]`. A conversa ficou longa e foi resumida automaticamente algumas vezes; esses pontos estão marcados no texto. Os horários estão no fuso de Recife.
