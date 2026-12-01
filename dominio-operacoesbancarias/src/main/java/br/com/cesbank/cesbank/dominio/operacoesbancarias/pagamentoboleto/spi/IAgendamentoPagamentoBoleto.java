package br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi;

import java.time.LocalDate;
import java.util.Optional;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;

/** Contrato que a F4 atende, inclusive tentativas, cancelamento e avisos. */
public interface IAgendamentoPagamentoBoleto {
    String agendar(BoletoIdentificador boleto, String cliente, String conta, LocalDate dataExecucao,
            Optional<RejeicaoBoletoIdentificador> rejeicaoAceita);

    void cancelar(String agendamento, String cliente);
}
