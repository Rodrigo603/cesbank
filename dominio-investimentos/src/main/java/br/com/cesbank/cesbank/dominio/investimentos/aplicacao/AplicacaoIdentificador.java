package br.com.cesbank.cesbank.dominio.investimentos.aplicacao;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorStringAbstrato;

public final class AplicacaoIdentificador extends ObjetoValorStringAbstrato
    implements IIdentificador {
  public AplicacaoIdentificador(String valor) {
    super(valor);
  }
}
