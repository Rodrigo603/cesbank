package br.com.cesbank.cesbank.dominio.investimentos.caixinha;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorStringAbstrato;

public final class CaixinhaIdentificador extends ObjetoValorStringAbstrato implements IIdentificador {
  public CaixinhaIdentificador(String valor) {
    super(valor);
  }
}
