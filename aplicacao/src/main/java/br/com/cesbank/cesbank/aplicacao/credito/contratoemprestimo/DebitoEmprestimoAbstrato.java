package br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.IOperacoesContaIntegracao;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.ContratoEmprestimo;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi.IContratoEmprestimoRepositorio;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

/** Sequência de débito exclusiva de F9; as regras de alteração do contrato ficam no domínio. */
abstract class DebitoEmprestimoAbstrato {
  private final IContratoEmprestimoRepositorio contratos;
  private final IOperacoesContaIntegracao operacoes;

  protected DebitoEmprestimoAbstrato(
      IContratoEmprestimoRepositorio contratos, IOperacoesContaIntegracao operacoes) {
    this.contratos = Objects.requireNonNull(contratos);
    this.operacoes = Objects.requireNonNull(operacoes);
  }

  protected record PedidoDebito(BigDecimal valor, String referencia) {
    protected PedidoDebito {
      Objects.requireNonNull(valor);
      Validate.notBlank(referencia, "Referência do débito obrigatória");
    }
  }

  final IOperacoesContaIntegracao.Resultado executar(
      ContratoEmprestimo contrato, Instant instante) {
    Objects.requireNonNull(contrato);
    Objects.requireNonNull(instante);
    var pedido = Objects.requireNonNull(preparar(contrato, instante));
    var resultado =
        Objects.requireNonNull(
            operacoes.debitar(contrato.getConta(), pedido.valor(), pedido.referencia()));
    registrarResultado(contrato, resultado, instante);
    contratos.alterar(contrato);
    return resultado;
  }

  protected abstract PedidoDebito preparar(ContratoEmprestimo contrato, Instant instante);

  protected abstract void registrarResultado(
      ContratoEmprestimo contrato, IOperacoesContaIntegracao.Resultado resultado, Instant instante);
}
