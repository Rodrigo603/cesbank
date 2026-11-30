package br.com.cesbank.cesbank.dominio.favoritos.favorito;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.Objects;

public record PedidoFavorito(String apelido, DestinoFavorito destino) implements IObjetoValor {
  public PedidoFavorito {
    apelido = Favorito.validarApelido(apelido);
    Objects.requireNonNull(destino);
  }
}
