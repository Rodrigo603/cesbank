package br.com.cesbank.cesbank.infraestrutura.favoritos.favorito;

import br.com.cesbank.cesbank.aplicacao.favoritos.favorito.*;
import br.com.cesbank.cesbank.aplicacao.favoritos.favorito.spi.IFavoritoAplicacaoRepositorio;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoAplicacaoRepositorioAbstrato;
import java.util.Objects;
import org.springframework.data.domain.*;

public final class FavoritoAplicacaoRepositorio
    extends AgregadoAplicacaoRepositorioAbstrato<
        FavoritoProjecao, IFavoritoAplicacaoRepositorio.Ordenacao, FavoritoConsulta>
    implements IFavoritoAplicacaoRepositorio {
  private final IFavoritoRepositorioJpa jpa;

  public FavoritoAplicacaoRepositorio(IFavoritoRepositorioJpa jpa) {
    this.jpa = Objects.requireNonNull(jpa);
  }

  @Override
  protected Page<FavoritoProjecao> pesquisar(FavoritoConsulta consulta, Pageable pageable) {
    return jpa.pesquisar(consulta.cliente(), pageable);
  }

  @Override
  protected String paraPropriedadeOrdenacao(Ordenacao ordenacao) {
    Objects.requireNonNull(ordenacao);
    return "identificador";
  }
}
