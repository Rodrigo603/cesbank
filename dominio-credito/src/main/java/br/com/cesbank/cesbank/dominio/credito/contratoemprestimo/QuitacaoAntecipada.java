package br.com.cesbank.cesbank.dominio.credito.contratoemprestimo;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.math.*;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record QuitacaoAntecipada(
    ModalidadeQuitacao modalidade,
    BigDecimal principal,
    BigDecimal encargos,
    BigDecimal descontoJuros,
    BigDecimal valorPagar,
    LocalDate data)
    implements IObjetoValor {
  public QuitacaoAntecipada {
    Objects.requireNonNull(modalidade);
    Objects.requireNonNull(data);
    for (var v : List.of(principal, encargos, descontoJuros, valorPagar))
      Validate.isTrue(v.signum() >= 0, "Quitação negativa");
    Validate.isTrue(
        principal.signum() > 0 && valorPagar.compareTo(principal.add(encargos)) == 0,
        "Quitação inconsistente");
  }
}
