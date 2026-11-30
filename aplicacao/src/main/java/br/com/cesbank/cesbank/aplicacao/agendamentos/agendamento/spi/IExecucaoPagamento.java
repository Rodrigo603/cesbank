package br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi;

import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.*;
import java.time.Instant;

/**
 * Provedor F002/F003: validar destino, boleto, vencimento, horário, titularidade, saldo e limites
 * atomicamente. Participar da transação do chamador. A referência identifica a ocorrência e deve
 * deduplicar efeitos confirmados em todas as tentativas. TEMPORARIO não confirma nem reserva
 * débito. Provedor remoto com confirmação independente exige outro protocolo; não atende este
 * contrato.
 */
public interface IExecucaoPagamento {
  ResultadoExecucao executar(
      String cliente, String conta, DadosPagamento pagamento, String referencia, Instant instante);
}
