package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

public final class SolicitacaoEmissaoAutorizacoes extends AgregadoAutorizacoes<SolicitacaoEmissao> {
  public SolicitacaoEmissaoAutorizacoes(boolean permitido) {
    super(false, permitido, false, false);
  }

  public boolean getExportar() {
    return getBuscar();
  }

  public boolean getSegundaVia() {
    return getBuscar();
  }

  public boolean getBaixar() {
    return getBuscar();
  }
}
