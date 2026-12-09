package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia;

import static java.util.Objects.requireNonNull;

import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi.IExecucaoPagamento;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.DadosPagamento;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.ResultadoExecucao;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.TipoPagamento;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DadosBancarios;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.DestinoTransferencia;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.IdRequisicao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.PedidoTransferencia;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.SituacaoTransacao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.TipoChavePix;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.TransferenciaServico;
import java.time.Instant;
import java.util.Optional;
import org.apache.commons.lang3.Validate;

public final class ExecucaoTransferenciaAgendada implements IExecucaoPagamento {
  public static final String PREFIXO_PIX = "f2:pix:";
  public static final String PREFIXO_CONTA = "f2:conta:";
  public static final String DESTINO_INVALIDO = "Destino de transferência agendada inválido";

  private final TransferenciaServico transferencias;

  public ExecucaoTransferenciaAgendada(TransferenciaServico transferencias) {
    this.transferencias = requireNonNull(transferencias);
  }

  @Override
  public ResultadoExecucao executar(
      String cliente,
      String conta,
      DadosPagamento pagamento,
      String referencia,
      Instant instante) {
    requireNonNull(pagamento);
    Validate.notBlank(conta, "Conta obrigatória");
    Validate.notBlank(referencia, "Referência obrigatória");
    var pedido =
        new PedidoTransferencia(
            new IdRequisicao(referencia),
            new ContaBancariaIdentificador(conta),
            destino(pagamento.tipo(), pagamento.destino()),
            new Dinheiro(pagamento.valor(), Dinheiro.REAL),
            true);
    var transferencia = transferencias.transferirAgendada(cliente, pedido, requireNonNull(instante));
    if (transferencia.getSituacao() == SituacaoTransacao.REJEITADA) {
      var recusa = transferencia.getRecusa().orElseThrow();
      return new ResultadoExecucao(
          "TEMPORARIO", recusa.getCodigo() + ": " + recusa.getDescricao(), Optional.empty());
    }
    return new ResultadoExecucao(
        "CONFIRMADO",
        "Transferência efetivada.",
        Optional.of(transferencia.getIdentificador().orElseThrow().toString()));
  }

  public static DestinoTransferencia destino(TipoPagamento tipo, String destino) {
    requireNonNull(tipo);
    requireNonNull(destino);
    return switch (tipo) {
      case PIX -> {
        Validate.isTrue(destino.startsWith(PREFIXO_PIX), DESTINO_INVALIDO);
        var campos = destino.substring(PREFIXO_PIX.length()).split(":", 2);
        Validate.isTrue(campos.length == 2 && !campos[1].isBlank(), DESTINO_INVALIDO);
        yield DestinoTransferencia.porChave(TipoChavePix.valueOf(campos[0]), campos[1]);
      }
      case TRANSFERENCIA -> {
        Validate.isTrue(destino.startsWith(PREFIXO_CONTA), DESTINO_INVALIDO);
        var campos = destino.substring(PREFIXO_CONTA.length()).split(":", -1);
        Validate.isTrue(campos.length == 3, DESTINO_INVALIDO);
        yield DestinoTransferencia.porDadosBancarios(
            new DadosBancarios(campos[0], campos[1], campos[2]));
      }
      case BOLETO -> throw new IllegalArgumentException(DESTINO_INVALIDO);
    };
  }
}
