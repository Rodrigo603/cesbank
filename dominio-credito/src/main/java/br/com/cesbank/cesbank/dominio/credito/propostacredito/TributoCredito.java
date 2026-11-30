package br.com.cesbank.cesbank.dominio.credito.propostacredito;

import java.math.*;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

public final class TributoCredito {
  private TributoCredito() {}

  public static BigDecimal calcular(CondicoesEmprestimo c) {
    Objects.requireNonNull(c);
    BigDecimal diario = BigDecimal.ZERO;
    for (var p : CalculoPrice.cronograma(c)) {
      long dias =
          Math.min(c.tetoDiasTributo(), ChronoUnit.DAYS.between(c.contratacao(), p.vencimento()));
      diario =
          diario.add(
              p.amortizacao().multiply(c.aliquotaDiaria()).multiply(BigDecimal.valueOf(dias)));
    }
    return ValorMonetario.arredondar(c.valor().multiply(c.aliquotaFixa()).add(diario));
  }
}
