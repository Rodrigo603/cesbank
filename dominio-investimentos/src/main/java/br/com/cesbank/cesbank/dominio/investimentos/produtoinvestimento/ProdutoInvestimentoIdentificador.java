package br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorStringAbstrato;

public final class ProdutoInvestimentoIdentificador extends ObjetoValorStringAbstrato
    implements IIdentificador {
  public ProdutoInvestimentoIdentificador(String valor) {
    super(valor);
  }
}
