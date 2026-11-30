package br.com.cesbank.cesbank.dominio.favoritos.favorito;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

public final class FavoritoAutorizacoes extends AgregadoAutorizacoes<Favorito> {
  public FavoritoAutorizacoes(boolean permitido) {
    super(false, permitido, false, false);
  }

  public boolean getCadastrar() {
    return getBuscar();
  }

  public boolean getEditar() {
    return getBuscar();
  }

  public boolean getRemover() {
    return getBuscar();
  }

  public boolean getRevalidar() {
    return getBuscar();
  }
}
