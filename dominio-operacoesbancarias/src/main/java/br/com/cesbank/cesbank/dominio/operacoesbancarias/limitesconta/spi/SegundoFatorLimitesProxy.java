package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.ConfirmacaoSegundoFator;
import java.time.LocalDateTime;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

/** Protege a chamada ao provedor de segundo fator antes de delegá-la. */
public final class SegundoFatorLimitesProxy implements ISegundoFatorLimites {
  private final ISegundoFatorLimites alvo;

  public SegundoFatorLimitesProxy(ISegundoFatorLimites alvo) {
    this.alvo = Objects.requireNonNull(alvo);
  }

  @Override
  public ConfirmacaoSegundoFator verificar(String cliente, String codigo, LocalDateTime instante) {
    return alvo.verificar(
        Validate.notBlank(cliente), Validate.notBlank(codigo), Objects.requireNonNull(instante));
  }
}
