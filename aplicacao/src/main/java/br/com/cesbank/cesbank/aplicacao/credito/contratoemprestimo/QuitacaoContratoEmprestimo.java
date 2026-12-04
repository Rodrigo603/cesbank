package br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.IOperacoesContaIntegracao;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.ContratoEmprestimo;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.ContratoEmprestimoIdentificador;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.QuitacaoAntecipada;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi.IContratoEmprestimoRepositorio;
import java.time.Instant;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

final class QuitacaoContratoEmprestimo extends DebitoEmprestimoAbstrato {
  private final ContratoEmprestimoIdentificador identificador;
  private final QuitacaoAntecipada quitacao;
  private final String comando;

  QuitacaoContratoEmprestimo(
      IContratoEmprestimoRepositorio contratos,
      IOperacoesContaIntegracao operacoes,
      ContratoEmprestimoIdentificador identificador,
      QuitacaoAntecipada quitacao,
      String comando) {
    super(contratos, operacoes);
    this.identificador = Objects.requireNonNull(identificador);
    this.quitacao = Objects.requireNonNull(quitacao);
    this.comando = ContratoEmprestimo.normalizarComando(comando);
  }

  @Override
  protected PedidoDebito preparar(ContratoEmprestimo contrato, Instant instante) {
    return new PedidoDebito(quitacao.valorPagar(), "quitacao:" + identificador + ":" + comando);
  }

  @Override
  protected void registrarResultado(
      ContratoEmprestimo contrato,
      IOperacoesContaIntegracao.Resultado resultado,
      Instant instante) {
    Validate.validState(
        resultado.situacao().equals("EFETIVADO"),
        resultado.situacao().equals("SALDO_INSUFICIENTE")
            ? "SaldoInsuficiente"
            : "Integração financeira indisponível");
    contrato.quitar(quitacao, comando, instante);
  }
}
