package br.com.cesbank.cesbank.dominio.favoritos.favorito.spi;

public final class DestinoFavoritoInexistenteExcecao extends IllegalArgumentException {
  public DestinoFavoritoInexistenteExcecao() {
    super("Destino inexistente");
  }
}
