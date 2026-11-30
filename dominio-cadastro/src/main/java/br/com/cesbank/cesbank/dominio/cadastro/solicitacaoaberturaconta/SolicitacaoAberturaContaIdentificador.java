package br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorRegexAbstrato;

public final class SolicitacaoAberturaContaIdentificador extends ObjetoValorRegexAbstrato
    implements IIdentificador {
  public static final int TAMANHO = 19;

  public SolicitacaoAberturaContaIdentificador(String valor) {
    super(valor, "[1-9][0-9]{0,18}", "Identificador inválido: %s");
  }
}
