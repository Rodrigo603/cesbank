package br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.IOperacoesContaIntegracao;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.ContratoEmprestimo;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi.IContratoEmprestimoRepositorio;
import java.time.Instant;
import java.time.ZoneId;
import org.apache.commons.lang3.Validate;

final class CobrancaParcelaEmprestimo extends DebitoEmprestimoAbstrato {
  private final int numero;

  CobrancaParcelaEmprestimo(
      IContratoEmprestimoRepositorio contratos, IOperacoesContaIntegracao operacoes, int numero) {
    super(contratos, operacoes);
    Validate.isTrue(numero > 0, "Número da parcela deve ser positivo");
    this.numero = numero;
  }

  @Override
  protected PedidoDebito preparar(ContratoEmprestimo contrato, Instant instante) {
    var data = instante.atZone(ZoneId.of("America/Sao_Paulo")).toLocalDate();
    var parcela =
        contrato.getParcelas().stream().filter(p -> p.numero() == numero).findFirst().orElseThrow();
    return new PedidoDebito(
        contrato.valorCobranca(numero, data),
        "parcela:"
            + contrato.getIdentificador().orElseThrow()
            + ":"
            + numero
            + ":"
            + parcela.vencimento());
  }

  @Override
  protected void registrarResultado(
      ContratoEmprestimo contrato,
      IOperacoesContaIntegracao.Resultado resultado,
      Instant instante) {
    contrato.registrarCobranca(numero, resultado.situacao(), resultado.operacao(), instante);
  }
}
