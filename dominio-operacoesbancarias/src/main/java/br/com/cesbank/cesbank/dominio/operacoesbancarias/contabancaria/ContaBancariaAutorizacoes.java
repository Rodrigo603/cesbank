package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

public final class ContaBancariaAutorizacoes extends AgregadoAutorizacoes<ContaBancaria> {
  public ContaBancariaAutorizacoes(boolean permitido) {
    super(false, permitido, false, false);
  }

  public boolean getConfigurarLimites() {
    return getBuscar();
  }
}
