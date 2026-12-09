package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorRegexAbstrato;

public final class AprovacaoDebitoIdentificador extends ObjetoValorRegexAbstrato
    implements IIdentificador {
  public static final int TAMANHO = 64;

  public AprovacaoDebitoIdentificador(String valor) {
    super(valor, "[a-f0-9]{64}", "Identificador de aprovação inválido: %s");
  }
}
