package br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

public final class DadosClienteAutorizacoes extends AgregadoAutorizacoes<DadosCliente> {
  public DadosClienteAutorizacoes(boolean permitido) { super(false, permitido, false, false); }
}
