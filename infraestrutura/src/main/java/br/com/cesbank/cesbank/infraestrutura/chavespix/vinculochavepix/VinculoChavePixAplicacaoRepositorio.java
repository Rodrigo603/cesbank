package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import br.com.cesbank.cesbank.aplicacao.chavespix.vinculochavepix.*;
import br.com.cesbank.cesbank.aplicacao.chavespix.vinculochavepix.spi.IVinculoChavePixAplicacaoRepositorio;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoAplicacaoRepositorioAbstrato;
import java.util.Objects;
import org.springframework.data.domain.*;

public final class VinculoChavePixAplicacaoRepositorio
    extends AgregadoAplicacaoRepositorioAbstrato<
        VinculoChavePixProjecao, IVinculoChavePixAplicacaoRepositorio.Ordenacao, VinculoChavePixConsulta>
    implements IVinculoChavePixAplicacaoRepositorio {
  private final IVinculoChavePixRepositorioJpa jpa;

  public VinculoChavePixAplicacaoRepositorio(IVinculoChavePixRepositorioJpa jpa) {
    this.jpa = Objects.requireNonNull(jpa);
  }

  @Override
  protected Page<VinculoChavePixProjecao> pesquisar(
      VinculoChavePixConsulta consulta, Pageable pageable) {
    return jpa.pesquisar(
        consulta.cliente(),
        consulta.conta().orElse(null),
        consulta.situacao().orElse(null),
        pageable);
  }

  @Override
  protected String paraPropriedadeOrdenacao(Ordenacao ordenacao) {
    Objects.requireNonNull(ordenacao);
    return "criadoEm";
  }
}