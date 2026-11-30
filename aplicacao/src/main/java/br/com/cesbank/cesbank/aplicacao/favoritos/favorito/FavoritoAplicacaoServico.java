package br.com.cesbank.cesbank.aplicacao.favoritos.favorito;

import br.com.cesbank.cesbank.aplicacao.favoritos.favorito.spi.IFavoritoAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.*;
import dev.sauloaraujo.d5.framework.aplicacao.IConsultaResultado;
import dev.sauloaraujo.d5.framework.aplicacao.impl.AgregadoAplicacaoServicoAbstrato;
import java.util.Objects;

public final class FavoritoAplicacaoServico
    extends AgregadoAplicacaoServicoAbstrato<
        FavoritoIdentificador, Favorito, FavoritoAutorizacoes, FavoritoProjecao, FavoritoConsulta> {
  private final FavoritoServico dominio;

  public FavoritoAplicacaoServico(
      IFavoritoAplicacaoRepositorio repositorio, FavoritoServico dominio) {
    super(repositorio, dominio);
    this.dominio = Objects.requireNonNull(dominio);
  }

  @Override
  public IConsultaResultado<FavoritoProjecao> pesquisar(FavoritoConsulta consulta) {
    return super.pesquisar(
        Objects.requireNonNull(consulta).paraCliente(dominio.clienteAutenticado()));
  }
}
