package br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorStringAbstrato;

public final class ArquivoGeradoIdentificador extends ObjetoValorStringAbstrato
    implements IIdentificador {
  public ArquivoGeradoIdentificador(String valor) {
    super(valor);
  }
}
