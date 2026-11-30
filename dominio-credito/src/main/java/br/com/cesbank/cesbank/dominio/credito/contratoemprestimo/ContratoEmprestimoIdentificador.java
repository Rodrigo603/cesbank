package br.com.cesbank.cesbank.dominio.credito.contratoemprestimo;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorRegexAbstrato;

public final class ContratoEmprestimoIdentificador extends ObjetoValorRegexAbstrato
    implements IIdentificador {
  public static final int TAMANHO = 19;

  public ContratoEmprestimoIdentificador(String valor) {
    super(valor, "[1-9][0-9]{0,18}", "Identificador inválido: %s");
  }
}
