package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.contabancaria.spi.IContaBancariaAplicacaoRepositorio;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoAplicacaoRepositorioAbstrato;
import java.util.Objects;
import org.springframework.data.domain.*;

public final class ContaBancariaAplicacaoRepositorio
    extends AgregadoAplicacaoRepositorioAbstrato<
        ContaBancariaProjecao, IContaBancariaAplicacaoRepositorio.Ordenacao, ContaBancariaConsulta>
    implements IContaBancariaAplicacaoRepositorio {
  private final IContaBancariaRepositorioJpa jpa;

  public ContaBancariaAplicacaoRepositorio(IContaBancariaRepositorioJpa jpa) {
    this.jpa = Objects.requireNonNull(jpa);
  }

  @Override
  protected Page<ContaBancariaProjecao> pesquisar(
      ContaBancariaConsulta consulta, Pageable pageable) {
    return jpa.pesquisar(consulta.cliente(), pageable);
  }

  @Override
  protected String paraPropriedadeOrdenacao(Ordenacao ordenacao) {
    Objects.requireNonNull(ordenacao);
    return "identificador";
  }
}
