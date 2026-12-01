package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record PeriodoExtrato(LocalDate inicio, LocalDate fim) implements IObjetoValor {
  public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

  public PeriodoExtrato {
    Objects.requireNonNull(inicio);
    Objects.requireNonNull(fim);
    Validate.isTrue(!inicio.isAfter(fim), "Data inicial posterior à final");
    Validate.isTrue(!inicio.isBefore(fim.minusMonths(12)), "Período excede 12 meses");
  }

  public static PeriodoExtrato de(
      Optional<LocalDate> inicio, Optional<LocalDate> fim, LocalDate hoje) {
    Objects.requireNonNull(inicio);
    Objects.requireNonNull(fim);
    Objects.requireNonNull(hoje);
    Validate.isTrue(inicio.isPresent() == fim.isPresent(), "Informe as duas datas");
    var periodo = new PeriodoExtrato(inicio.orElse(hoje.minusMonths(12)), fim.orElse(hoje));
    Validate.isTrue(
        !periodo.inicio.isBefore(hoje.minusMonths(12)), "Data anterior aos últimos 12 meses");
    return periodo;
  }

  public boolean contem(Instant instante) {
    var data = Objects.requireNonNull(instante).atZone(FUSO).toLocalDate();
    return !data.isBefore(inicio) && !data.isAfter(fim);
  }
}
