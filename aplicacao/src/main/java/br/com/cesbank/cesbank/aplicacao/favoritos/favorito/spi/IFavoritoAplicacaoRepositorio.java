package br.com.cesbank.cesbank.aplicacao.favoritos.favorito.spi;

import br.com.cesbank.cesbank.aplicacao.favoritos.favorito.*;
import dev.sauloaraujo.d5.framework.aplicacao.IOrdenacao;
import dev.sauloaraujo.d5.framework.aplicacao.spi.IAgregadoAplicacaoRepositorio;

public interface IFavoritoAplicacaoRepositorio
    extends IAgregadoAplicacaoRepositorio<FavoritoProjecao, FavoritoConsulta> {
  enum Ordenacao implements IOrdenacao<FavoritoProjecao> {
    IDENTIFICADOR
  }
}
