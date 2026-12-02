package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia.*;
import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia.spi.ITransferenciaAplicacaoRepositorio;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoAplicacaoRepositorioAbstrato;
import java.util.Objects;
import org.springframework.data.domain.*;

public final class TransferenciaAplicacaoRepositorio
    extends AgregadoAplicacaoRepositorioAbstrato<
        TransferenciaProjecao, ITransferenciaAplicacaoRepositorio.Ordenacao, TransferenciaConsulta>
    implements ITransferenciaAplicacaoRepositorio {
  private final ITransferenciaRepositorioJpa jpa;

  public TransferenciaAplicacaoRepositorio(ITransferenciaRepositorioJpa jpa) {
    this.jpa = Objects.requireNonNull(jpa);
  }

  @Override
  protected Page<TransferenciaProjecao> pesquisar(
      TransferenciaConsulta consulta, Pageable pageable) {
    return jpa.pesquisar(consulta.cliente(), pageable);
  }

  @Override
  protected String paraPropriedadeOrdenacao(Ordenacao ordenacao) {
    Objects.requireNonNull(ordenacao);
    return "criadaEm";
  }
}
