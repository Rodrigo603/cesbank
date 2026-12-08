package br.com.cesbank.cesbank.dominio.credito.propostacredito;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.math.*;
import java.time.*;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record CriteriosAnaliseCredito(int mesesHistorico) implements IObjetoValor {
  public CriteriosAnaliseCredito {
    Validate.isTrue(mesesHistorico > 0 && mesesHistorico <= 120, "Janela de histórico inválida");
  }

  public Instant fim(Instant instante) {
    return Objects.requireNonNull(instante)
        .atZone(ZoneId.of("America/Sao_Paulo"))
        .toLocalDate()
        .withDayOfMonth(1)
        .atStartOfDay(ZoneId.of("America/Sao_Paulo"))
        .toInstant();
  }

  public Instant inicio(Instant instante) {
    return fim(instante)
        .atZone(ZoneId.of("America/Sao_Paulo"))
        .minusMonths(mesesHistorico)
        .toInstant();
  }

  public BigDecimal media(BigDecimal totalCreditos) {
    Validate.isTrue(Objects.requireNonNull(totalCreditos).signum() >= 0, "Movimentação negativa");
    return totalCreditos.divide(BigDecimal.valueOf(mesesHistorico), 2, RoundingMode.HALF_EVEN);
  }
}
