package br.com.cesbank.cesbank.dominio.cadastro.cliente;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record RendaInformada(
    BigDecimal valor, String periodicidade, LocalDate referencia, Optional<String> descricao)
    implements IObjetoValor {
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
