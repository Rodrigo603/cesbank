package br.com.cesbank.cesbank.dominio.favoritos.favorito.spi;

import br.com.cesbank.cesbank.dominio.favoritos.favorito.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;
import java.util.Optional;

public interface IFavoritoRepositorio
    extends IAgregadoRepositorio<FavoritoIdentificador, Favorito> {
  boolean existePorApelido(
      String cliente, String apelido, Optional<FavoritoIdentificador> ignorado);

  boolean existePorDestino(
      String cliente, String destino, Optional<FavoritoIdentificador> ignorado);

  void bloquear(FavoritoIdentificador identificador);
}
