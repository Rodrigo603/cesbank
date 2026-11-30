package br.com.cesbank.cesbank.dominio.credito.propostacredito;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.math.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.apache.commons.lang3.Validate;

/** Taxa interna dos fluxos por dia, com equivalência mensal de 30 e anual de 365 dias. */
public record CustoEfetivoTotal(BigDecimal mensal, BigDecimal anual) implements IObjetoValor {
  public CustoEfetivoTotal {
    Objects.requireNonNull(mensal);
    Objects.requireNonNull(anual);
    Validate.isTrue(mensal.signum() >= 0 && anual.signum() >= 0, "CET negativo");
  }

  public static CustoEfetivoTotal calcular(CondicoesEmprestimo c) {
    Objects.requireNonNull(c);
    var parcelas = CalculoPrice.cronograma(c);
    var liquido = c.valorLiquido();
    Validate.isTrue(liquido.signum() > 0, "Custos consomem o valor liberado");
    var baixo = BigDecimal.ZERO;
    var alto = BigDecimal.ONE;
    var mc = CalculoPrice.PRECISAO;
    for (int i = 0; i < 100; i++) {
      var meio = baixo.add(alto).divide(BigDecimal.TWO, mc);
      var fator = BigDecimal.ONE.add(meio);
      var presente = BigDecimal.ZERO;
      for (var p : parcelas) {
        int dias = Math.toIntExact(ChronoUnit.DAYS.between(c.contratacao(), p.vencimento()));
        presente = presente.add(p.valor().divide(fator.pow(dias, mc), mc));
      }
      if (presente.compareTo(liquido) > 0) baixo = meio;
      else alto = meio;
    }
    var fator = BigDecimal.ONE.add(baixo.add(alto).divide(BigDecimal.TWO, mc));
    return new CustoEfetivoTotal(
        fator.pow(30, mc).subtract(BigDecimal.ONE).setScale(10, RoundingMode.HALF_EVEN),
        fator.pow(365, mc).subtract(BigDecimal.ONE).setScale(10, RoundingMode.HALF_EVEN));
  }
}
