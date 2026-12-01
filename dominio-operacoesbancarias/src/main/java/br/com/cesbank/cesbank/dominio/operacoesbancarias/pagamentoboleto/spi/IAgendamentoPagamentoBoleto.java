package br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi;

import java.time.LocalDate;
import java.util.Optional;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;

/** Contrato que a F4 atende, inclusive tentativas, cancelamento e avisos. */
public interface IAgendamentoPagamentoBoleto {
    /** Usa a data efetiva já validada e reutiliza o registro de uma confirmação repetida. */
    String agendar(BoletoIdentificador boleto, String cliente, String conta, LocalDate dataExecucao,
            Optional<RejeicaoBoletoIdentificador> rejeicaoAceita);

    /** Verifica a titularidade e aceita o cancelamento até a véspera da execução. */
    void cancelar(String agendamento, String cliente);
}
