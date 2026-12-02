package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorStringAbstrato;

public final class LimitesContaIdentificador extends ObjetoValorStringAbstrato
    implements IIdentificador {
  public LimitesContaIdentificador(String valor) {
    super(valor);
  }
}
