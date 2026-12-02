package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.contabancaria.spi.IContaBancariaAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import dev.sauloaraujo.d5.framework.aplicacao.IConsultaResultado;
import dev.sauloaraujo.d5.framework.aplicacao.impl.AgregadoAplicacaoServicoAbstrato;
import java.util.Objects;

public final class ContaBancariaAplicacaoServico
    extends AgregadoAplicacaoServicoAbstrato<
        ContaBancariaIdentificador,
        ContaBancaria,
        ContaBancariaAutorizacoes,
        ContaBancariaProjecao,
        ContaBancariaConsulta> {
  private final ContaBancariaServico dominio;

  public ContaBancariaAplicacaoServico(
      IContaBancariaAplicacaoRepositorio repositorio, ContaBancariaServico dominio) {
    super(repositorio, dominio);
    this.dominio = Objects.requireNonNull(dominio);
  }

  @Override
  public IConsultaResultado<ContaBancariaProjecao> pesquisar(ContaBancariaConsulta consulta) {
    return super.pesquisar(
        Objects.requireNonNull(consulta).paraCliente(dominio.clienteAutenticado()));
  }
}
