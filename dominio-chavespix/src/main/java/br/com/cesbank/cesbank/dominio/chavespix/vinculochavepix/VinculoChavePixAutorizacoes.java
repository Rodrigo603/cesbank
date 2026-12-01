package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

public final class VinculoChavePixAutorizacoes extends AgregadoAutorizacoes<VinculoChavePix> {
  public VinculoChavePixAutorizacoes(boolean permitido) {
    super(false, permitido, false, false);
  }

  public boolean getCadastrar() { return getBuscar(); }
  public boolean getConfirmar() { return getBuscar(); }
  public boolean getExcluirChave() { return getBuscar(); }
  public boolean getConsultarTerceiro() { return getBuscar(); }
}