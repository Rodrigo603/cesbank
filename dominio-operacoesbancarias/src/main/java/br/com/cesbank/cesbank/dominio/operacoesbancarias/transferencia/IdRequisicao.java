package br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia;

import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorRegexAbstrato;

public final class IdRequisicao extends ObjetoValorRegexAbstrato {
  public static final int TAMANHO = 36;
  public static final String FORMATO =
      "[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}";

  public IdRequisicao(String valor) {
    super(valor, FORMATO, "Identificador de requisição deve ser UUID versão 4: %s");
  }
}
