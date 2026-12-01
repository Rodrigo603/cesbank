# Contestações: disputas, devoluções e estorno (F012)

## Descrição do domínio

O cliente pode **contestar** uma **transação** da sua conta ou uma **compra** do seu cartão quando não a reconhece ou suspeita de **fraude**. A contestação abre uma **ocorrência**, identificada por um **protocolo** (ano e sequencial, por exemplo 2026-0000000001), que o cliente recebe na hora e que acompanha a ocorrência até o fim.

Só é possível contestar uma transação ou compra que existe e pertence ao cliente, dentro do **prazo para contestar** de 80 dias contados da data dela. Uma mesma transação não pode ter duas ocorrências em aberto ao mesmo tempo.

Quando o cliente informa **indício de fraude** numa transação de conta, o valor é **bloqueado cautelarmente** na conta que o recebeu. Ele deixa de compor o saldo disponível dessa conta e assim fica até a decisão. Quando a contestação é sobre uma compra do cartão, a compra fica **suspensa**: não entra no total, no mínimo nem no rotativo da fatura enquanto a ocorrência estiver pendente.

O **analista** tem um **prazo de análise e resposta** de 10 **dias úteis** contados da abertura. Ele pode pedir uma única **prorrogação**, justificada, por mais 10 dias úteis.

A ocorrência percorre as **situações** **aberta**, **em análise**, **procedente**, **improcedente** e **encerrada**, só pelas transições previstas. Cada mudança registra data, hora e responsável no **histórico**, e o cliente é **notificado** na abertura, em cada mudança e no encerramento.

Se a contestação é **procedente**, o valor volta ao cliente por uma **devolução**, total ou parcial. A devolução é uma nova transação ligada à original e tem um **motivo da devolução**: **MD06** (pedida pelo usuário recebedor), **BE08** (falha operacional da instituição) ou **FR01** (fundada suspeita de fraude). Os **prazos de efetivação** dependem do motivo: por falha operacional, até 48 horas a partir da identificação da falha. Nos demais casos, a devolução é iniciada em até 72 horas depois da decisão e efetivada em até 6 horas depois de iniciada. Numa compra do cartão, a devolução vira um crédito por estorno na fatura.

Se a contestação é **improcedente**, o bloqueio cautelar é liberado, e a compra suspensa volta para a fatura seguinte com os encargos devidos.

Independentemente de contestação, quando uma operação falha depois de debitar a conta de origem, o sistema faz um **estorno automático**: devolve o valor à conta de origem com o motivo BE08, sem o cliente precisar abrir ocorrência.

## Linguagem onipresente

| Termo | Significado |
|---|---|
| Contestação | Pedido do cliente para rever uma transação ou compra que ele não reconhece. |
| Ocorrência | Registro da contestação, com protocolo, situação, prazos e histórico. |
| Protocolo | Identificação da ocorrência entregue ao cliente: ano e sequencial de 10 dígitos (AAAA-NNNNNNNNNN). |
| Transação contestada | Transação da conta (F002) ou compra do cartão (F011) objeto da ocorrência. |
| Prazo para contestar | 80 dias contados da data da transação. |
| Indício de fraude | Marcação do cliente de que suspeita de fraude. Numa transação de conta, gera o bloqueio cautelar. |
| Bloqueio cautelar | Retenção do valor contestado na conta que o recebeu, até a decisão. |
| Compra suspensa | Compra do cartão em contestação, fora do total, do mínimo e do rotativo. |
| Analista | Funcionário do Cesbank que analisa e decide as ocorrências. |
| Prazo de análise | 10 dias úteis contados da abertura. |
| Prorrogação | Extensão única e justificada do prazo de análise por mais 10 dias úteis. |
| Dia útil | Dia que não é sábado, domingo nem feriado nacional. |
| Situação da ocorrência | Aberta, em análise, procedente, improcedente ou encerrada. |
| Histórico | Lista das mudanças de situação, com data, hora e responsável. |
| Procedente / improcedente | Decisão do analista a favor ou contra o cliente. |
| Devolução | Nova transação que devolve ao cliente o valor contestado, total ou parcialmente. |
| Motivo da devolução | MD06, BE08 ou FR01. |
| Prazo de efetivação | Tempo máximo para a devolução acontecer, conforme o motivo. |
| Estorno automático | Devolução feita pelo sistema quando uma operação falha depois do débito, com motivo BE08. |
| Notificação | Aviso ao cliente na abertura, nas mudanças de situação e no encerramento. |

## Mapa de histórias

| Contestar | Acompanhar | Analisar (analista) | Decidir e devolver (analista) | Encerrar | Corrigir falhas (sistema) |
|---|---|---|---|---|---|
| Como cliente, eu gostaria de contestar uma compra do meu cartão | Como cliente, eu gostaria de receber o protocolo na abertura | Como analista, eu gostaria de ver as ocorrências abertas com o prazo de resposta | Como analista, eu gostaria de registrar a decisão procedente ou improcedente | Como analista, eu gostaria de encerrar a ocorrência depois da devolução | Como banco, eu gostaria de estornar automaticamente o débito de uma operação que falhou |
| Como cliente, eu gostaria de contestar uma transação da minha conta | Como cliente, eu gostaria de ser notificado a cada mudança de situação | Como analista, eu gostaria de iniciar a análise de uma ocorrência | Como analista, eu gostaria de devolver o valor total ou parcial com o motivo | | |
| Como cliente, eu gostaria de marcar indício de fraude para bloquear o valor | Como cliente, eu gostaria de ver o histórico das minhas contestações | | Como banco, eu gostaria de efetivar a devolução dentro do prazo do motivo | | |
| **— primeira entrega —** | | | | | |
| | | Como analista, eu gostaria de prorrogar o prazo uma vez, com justificativa | | | |

## Protótipo de alta fidelidade

As telas da F012 estão no protótipo navegável do grupo ([cesbank-front](https://github.com/avelinoandre/cesbank-front), arquivos `integrante4/contestacao.js` e `integrante4/contestacao.css`) e nos slides 42 a 44 da apresentação: o cliente escolhe a transação e abre a ocorrência, o analista inicia a análise no atendimento simulado e registra a decisão com a devolução. As telas React da etapa de frontend seguem esse visual.
