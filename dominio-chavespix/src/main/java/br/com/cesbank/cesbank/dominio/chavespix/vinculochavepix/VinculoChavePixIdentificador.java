package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorRegexAbstrato;

public final class VinculoChavePixIdentificador extends ObjetoValorRegexAbstrato
    implements IIdentificador {
  public VinculoChavePixIdentificador(String valor) {
    super(valor, "[1-9][0-9]{0,18}", "Identificador de vínculo inválido: %s");
  }
}