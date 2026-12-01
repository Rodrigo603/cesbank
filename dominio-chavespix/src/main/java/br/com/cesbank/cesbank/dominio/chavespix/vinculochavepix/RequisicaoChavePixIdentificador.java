package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorRegexAbstrato;

public final class RequisicaoChavePixIdentificador extends ObjetoValorRegexAbstrato
    implements IIdentificador {
  public RequisicaoChavePixIdentificador(String valor) {
    super(
        valor,
        "[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}",
        "requestId deve ser UUID v4: %s");
  }
}