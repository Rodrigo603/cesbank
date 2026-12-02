package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia.spi.ITransferenciaAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.*;
import dev.sauloaraujo.d5.framework.aplicacao.IConsultaResultado;
import dev.sauloaraujo.d5.framework.aplicacao.impl.AgregadoAplicacaoServicoAbstrato;
import java.util.Objects;

public final class TransferenciaAplicacaoServico
    extends AgregadoAplicacaoServicoAbstrato<
        IdentificadorPontaAPonta,
        Transferencia,
        TransferenciaAutorizacoes,
        TransferenciaProjecao,
        TransferenciaConsulta> {
  private final TransferenciaServico dominio;

  public TransferenciaAplicacaoServico(
      ITransferenciaAplicacaoRepositorio repositorio, TransferenciaServico dominio) {
    super(repositorio, dominio);
    this.dominio = Objects.requireNonNull(dominio);
  }

  @Override
  public IConsultaResultado<TransferenciaProjecao> pesquisar(TransferenciaConsulta consulta) {
    return super.pesquisar(
        Objects.requireNonNull(consulta).paraCliente(dominio.clienteAutenticado()));
  }
}
