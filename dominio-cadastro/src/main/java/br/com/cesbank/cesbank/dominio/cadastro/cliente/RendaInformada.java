package br.com.cesbank.cesbank.dominio.cadastro.cliente;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record RendaInformada(
    BigDecimal valor, String periodicidade, LocalDate referencia, Optional<String> descricao)
    implements IObjetoValor {
  /** Equivalência mensal da política acadêmica aprovada; texto livre não define frequência. */
  public BigDecimal mensalizada() {
    var multiplicador =
        switch (periodicidade) {
          case "DIARIA" -> new BigDecimal("30");
          case "SEMANAL" -> new BigDecimal("52");
          case "QUINZENAL" -> new BigDecimal("2");
          case "MENSAL", "BIMESTRAL", "TRIMESTRAL", "SEMESTRAL", "ANUAL" -> BigDecimal.ONE;
          default ->
              throw new IllegalStateException(
                  "Integração pendente: renda OUTROS sem conversão mensal definida");
        };
    int divisor =
        switch (periodicidade) {
          case "SEMANAL", "ANUAL" -> 12;
          case "BIMESTRAL" -> 2;
          case "TRIMESTRAL" -> 3;
          case "SEMESTRAL" -> 6;
          default -> 1;
        };
    return valor
        .multiply(multiplicador)
        .divide(BigDecimal.valueOf(divisor), 2, java.math.RoundingMode.HALF_EVEN);
  }

  public RendaInformada {
    Objects.requireNonNull(valor);
    Objects.requireNonNull(referencia);
    Objects.requireNonNull(descricao);
    Objects.requireNonNull(periodicidade);
    Validate.isTrue(
        valor.signum() >= 0 && valor.scale() <= 2 && valor.precision() - valor.scale() <= 15,
        "Renda inválida");
    valor = valor.setScale(2, java.math.RoundingMode.UNNECESSARY);
    Validate.isTrue(
        Set.of(
                "DIARIA",
                "SEMANAL",
                "QUINZENAL",
                "MENSAL",
                "BIMESTRAL",
                "TRIMESTRAL",
                "SEMESTRAL",
                "ANUAL",
                "OUTROS")
            .contains(periodicidade),
        "Periodicidade inválida");
    if (periodicidade.equals("OUTROS"))
      Validate.isTrue(descricao.filter(s -> !s.isBlank()).isPresent(), "Descreva a periodicidade");
  }
}
