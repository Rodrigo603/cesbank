package br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorStringAbstrato;

public final class LancamentoContaIdentificador extends ObjetoValorStringAbstrato
    implements IIdentificador {
  public LancamentoContaIdentificador(String valor) {
    super(valor);
  }
}
