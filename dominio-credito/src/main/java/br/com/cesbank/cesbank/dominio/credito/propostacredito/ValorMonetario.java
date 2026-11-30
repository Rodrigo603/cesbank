package br.com.cesbank.cesbank.dominio.credito.propostacredito;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.math.*;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record ValorMonetario(BigDecimal valor) implements IObjetoValor {
  public ValorMonetario {
    Objects.requireNonNull(valor);
    Validate.isTrue(
        valor.signum() >= 0 && valor.scale() <= 2 && valor.precision() - valor.scale() <= 15,
        "Valor monetário inválido");
    valor = valor.setScale(2, RoundingMode.UNNECESSARY);
  }

  public static BigDecimal arredondar(BigDecimal valor) {
    return Objects.requireNonNull(valor).setScale(2, RoundingMode.HALF_EVEN);
  }
}
