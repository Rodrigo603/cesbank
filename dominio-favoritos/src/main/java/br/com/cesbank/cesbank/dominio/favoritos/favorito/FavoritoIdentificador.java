package br.com.cesbank.cesbank.dominio.favoritos.favorito;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorStringAbstrato;

public final class FavoritoIdentificador extends ObjetoValorStringAbstrato
    implements IIdentificador {
  public FavoritoIdentificador(String valor) {
    super(valor);
  }
}
