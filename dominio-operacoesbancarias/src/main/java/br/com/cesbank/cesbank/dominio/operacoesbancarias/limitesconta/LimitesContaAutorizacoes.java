package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

public final class LimitesContaAutorizacoes extends AgregadoAutorizacoes<LimitesConta> {
  public LimitesContaAutorizacoes(boolean permitido) {
    super(false, permitido, false, false);
  }

  public boolean getConsultar() { return getBuscar(); }
  public boolean getSolicitar() { return getBuscar(); }
  public boolean getConfirmar() { return getBuscar(); }
  public boolean getHistorico() { return getBuscar(); }
}
