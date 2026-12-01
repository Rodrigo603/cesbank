package br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;

/** Contrato que a F4 atende, inclusive tentativas, cancelamento e avisos. */
public interface IAgendamentoPagamentoBoleto {
    /** Usa a data efetiva já validada e reutiliza o registro de uma confirmação repetida. */
    String agendar(UUID requisicao, BoletoIdentificador boleto, String cliente, String conta, LocalDate dataExecucao, BigDecimal valor,
            Optional<RejeicaoBoletoIdentificador> rejeicaoAceita, Instant solicitacao);

    /** Verifica a titularidade e aceita o cancelamento até a véspera da execução. */
    void cancelar(String agendamento, String cliente);
}
