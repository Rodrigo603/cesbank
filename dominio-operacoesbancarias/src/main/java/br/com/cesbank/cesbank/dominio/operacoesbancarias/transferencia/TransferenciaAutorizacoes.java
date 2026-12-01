package br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

public final class TransferenciaAutorizacoes extends AgregadoAutorizacoes<Transferencia> {
  public TransferenciaAutorizacoes(boolean permitido) {
    super(false, permitido, false, false);
  }

  public boolean getPrevisualizar() {
    return getBuscar();
  }

  public boolean getTransferir() {
    return getBuscar();
  }
}
