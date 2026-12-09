package br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

public final class AutorizacoesAberturaConta
    extends AgregadoAutorizacoes<SolicitacaoAberturaConta> {
  private final boolean revisar;

  public AutorizacoesAberturaConta(boolean buscar, boolean revisar) {
    super(true, buscar, false, false);
    this.revisar = revisar;
  }

  public boolean getRevisar() {
    return revisar;
  }
}
