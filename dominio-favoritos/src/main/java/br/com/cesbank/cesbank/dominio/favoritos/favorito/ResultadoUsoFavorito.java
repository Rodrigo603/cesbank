package br.com.cesbank.cesbank.dominio.favoritos.favorito;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.Instant;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record ResultadoUsoFavorito(
    String cliente,
    FavoritoIdentificador favorito,
    DestinoFavorito destinoUsado,
    Instant instante,
    boolean destinoInexistente)
    implements IObjetoValor {
  public ResultadoUsoFavorito {
    Validate.notBlank(cliente, "Cliente obrigatório");
    Objects.requireNonNull(favorito);
    Objects.requireNonNull(destinoUsado);
    Objects.requireNonNull(instante);
  }
}
