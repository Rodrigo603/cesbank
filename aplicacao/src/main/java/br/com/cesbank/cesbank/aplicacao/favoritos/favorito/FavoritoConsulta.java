package br.com.cesbank.cesbank.aplicacao.favoritos.favorito;

import br.com.cesbank.cesbank.aplicacao.favoritos.favorito.spi.IFavoritoAplicacaoRepositorio.Ordenacao;
import dev.sauloaraujo.d5.framework.aplicacao.impl.Consulta;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class FavoritoConsulta extends Consulta<Ordenacao> {
  private final Optional<String> cliente;

  public FavoritoConsulta(
      Optional<Ordenacao> ordenacao,
      Optional<Boolean> descendente,
      Optional<Integer> indicePagina,
      Optional<Integer> tamanhoPagina) {
    super(
        ordenacao.or(() -> Optional.of(Ordenacao.IDENTIFICADOR)),
        descendente.or(() -> Optional.of(true)),
        indicePagina,
        tamanhoPagina.or(() -> Optional.of(20)));
    cliente = Optional.empty();
  }

  private FavoritoConsulta(FavoritoConsulta origem, String cliente) {
    super(
        origem.getOrdenacao(),
        Optional.of(origem.isDescendente()),
        Optional.of(origem.getIndicePagina()),
        Optional.of(origem.getTamanhoPagina()));
    this.cliente = Optional.of(Validate.notBlank(cliente, "Cliente obrigatório"));
  }

  public FavoritoConsulta paraCliente(String cliente) {
    return new FavoritoConsulta(this, cliente);
  }

  public String cliente() {
    return cliente.orElseThrow(() -> new IllegalStateException("Consulta sem cliente autenticado"));
  }
}
