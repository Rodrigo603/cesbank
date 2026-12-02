package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorStringAbstrato;

public final class SolicitacaoEmissaoIdentificador extends ObjetoValorStringAbstrato
    implements IIdentificador {
  public SolicitacaoEmissaoIdentificador(String valor) {
    super(valor);
  }
}
