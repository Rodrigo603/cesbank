package br.com.cesbank.cesbank.dominio.investimentos.aplicacao;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

public final class AplicacaoAutorizacoes extends AgregadoAutorizacoes<Aplicacao> {
  public AplicacaoAutorizacoes(boolean permitido) {
    super(false, permitido, false, false);
  }

  public boolean getAplicar() {
    return getBuscar();
  }

  public boolean getSimularResgate() {
    return getBuscar();
  }

  public boolean getResgatar() {
    return getBuscar();
  }
}
