package br.com.cesbank.cesbank.dominio.investimentos.caixinha;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

public final class CaixinhaAutorizacoes extends AgregadoAutorizacoes<Caixinha> {
  public CaixinhaAutorizacoes(boolean permitido) {
    super(permitido, permitido, false, false);
  }

  public boolean getGuardar() {
    return getBuscar();
  }

  public boolean getRetirar() {
    return getBuscar();
  }

  public boolean getEncerrar() {
    return getBuscar();
  }
}
