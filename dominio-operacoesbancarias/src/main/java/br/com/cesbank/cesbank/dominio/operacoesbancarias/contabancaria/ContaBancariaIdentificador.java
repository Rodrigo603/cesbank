package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorStringAbstrato;

public final class ContaBancariaIdentificador extends ObjetoValorStringAbstrato
    implements IIdentificador {
  public ContaBancariaIdentificador(String valor) {
    super(valor);
  }
}
