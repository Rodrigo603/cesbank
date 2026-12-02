package br.com.cesbank.cesbank.aplicacao.favoritos.favorito;

import br.com.cesbank.cesbank.dominio.favoritos.favorito.*;
import dev.sauloaraujo.d5.framework.aplicacao.IProjecao;
import java.util.*;
import org.jspecify.annotations.Nullable;

public record FavoritoProjecao(
    String identificador,
    String apelido,
    TipoDestinoFavorito tipo,
    Optional<String> tipoChave,
    Optional<String> chave,
    Optional<String> agencia,
    Optional<String> conta,
    Optional<String> nomeTitular,
    boolean invalido)
    implements IProjecao<Favorito> {
  public FavoritoProjecao {
    Objects.requireNonNull(identificador);
    Objects.requireNonNull(apelido);
    Objects.requireNonNull(tipo);
    Objects.requireNonNull(tipoChave);
    Objects.requireNonNull(chave);
    Objects.requireNonNull(agencia);
    Objects.requireNonNull(conta);
    Objects.requireNonNull(nomeTitular);
  }

  public FavoritoProjecao(
      Long id,
      String apelido,
      String tipo,
      @Nullable String tipoChave,
      @Nullable String chave,
      @Nullable String agencia,
      @Nullable String conta,
      @Nullable String nomeTitular,
      boolean invalido) {
    this(
        Objects.requireNonNull(id).toString(),
        apelido,
        TipoDestinoFavorito.valueOf(tipo),
        Optional.ofNullable(tipoChave),
        Optional.ofNullable(chave),
        Optional.ofNullable(agencia),
        Optional.ofNullable(conta),
        Optional.ofNullable(nomeTitular),
        invalido);
  }
}
