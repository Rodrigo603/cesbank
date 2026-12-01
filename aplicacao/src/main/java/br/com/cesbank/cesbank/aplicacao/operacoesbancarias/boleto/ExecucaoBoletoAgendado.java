package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto;

import static java.util.Objects.requireNonNull;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.apache.commons.lang3.Validate;

import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi.IExecucaoPagamento;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.DadosPagamento;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.ResultadoExecucao;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.TipoPagamento;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;

/** Ramo BOLETO para o provedor financeiro compartilhado da F4. */
public final class ExecucaoBoletoAgendado implements IExecucaoPagamento {
    public static final String PREFIXO_DESTINO = "f3:";
    private final BoletoServico consulta;
    private final PagamentoBoletoServico pagamentos;

    public ExecucaoBoletoAgendado(BoletoServico consulta, PagamentoBoletoServico pagamentos) {
        this.consulta = requireNonNull(consulta);
        this.pagamentos = requireNonNull(pagamentos);
    }

    @Override
    public ResultadoExecucao executar(String cliente, String conta, DadosPagamento pagamento, String referencia,
            Instant instante) {
        requireNonNull(pagamento);
        Validate.isTrue(pagamento.tipo() == TipoPagamento.BOLETO, "Informe uma ocorrência de boleto.");
        var destino = interpretarDestino(pagamento.destino());
        var liquidado = pagamentos.executarAgendado(UUID.fromString(referencia), destino.boleto(), cliente, conta,
                destino.rejeicaoAceita(), pagamento.valor(), instante);
        return new ResultadoExecucao("CONFIRMADO", "Boleto liquidado.", liquidado.getIdentificador().map(Object::toString));
    }

    private Destino interpretarDestino(String destino) {
        if (!destino.startsWith(PREFIXO_DESTINO)) {
            return new Destino(consulta.buscarParaExecucao(destino).getIdentificador().orElseThrow(), Optional.empty());
        }
        var campos = destino.substring(PREFIXO_DESTINO.length()).split(":", -1);
        Validate.isTrue(campos.length == 1 || campos.length == 2, "Destino de boleto agendado inválido.");
        var boleto = new BoletoIdentificador(campos[0]);
        var rejeicao = campos.length == 2 ? Optional.of(new RejeicaoBoletoIdentificador(campos[1])) : Optional.<RejeicaoBoletoIdentificador>empty();
        return new Destino(boleto, rejeicao);
    }

    private record Destino(BoletoIdentificador boleto, Optional<RejeicaoBoletoIdentificador> rejeicaoAceita) {
    }
}
