package br.com.cesbank.cesbank.dominio.credito.propostacredito;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.math.*;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record CondicoesEmprestimo(
    BigDecimal valor,
    int meses,
    BigDecimal jurosMensais,
    LocalDate contratacao,
    LocalDate primeiroVencimento,
    BigDecimal tarifa,
    BigDecimal aliquotaFixa,
    BigDecimal aliquotaDiaria,
    int tetoDiasTributo)
    implements IObjetoValor {
  public CondicoesEmprestimo {
    valor = new ValorMonetario(valor).valor();
    Objects.requireNonNull(contratacao);
    Objects.requireNonNull(primeiroVencimento);
    Validate.isTrue(valor.signum() > 0 && meses > 0 && meses <= 1200, "Valor/prazo inválido");
    for (var v : List.of(jurosMensais, tarifa, aliquotaFixa, aliquotaDiaria))
      Validate.isTrue(v.signum() >= 0, "Custo negativo");
    jurosMensais = jurosMensais.setScale(10, RoundingMode.UNNECESSARY).stripTrailingZeros();
    aliquotaFixa = aliquotaFixa.setScale(10, RoundingMode.UNNECESSARY).stripTrailingZeros();
    aliquotaDiaria = aliquotaDiaria.setScale(10, RoundingMode.UNNECESSARY).stripTrailingZeros();
    tarifa = new ValorMonetario(tarifa).valor();
    Validate.isTrue(
        primeiroVencimento.isAfter(contratacao) && tetoDiasTributo > 0, "Vencimento/teto inválido");
  }

  public CondicoesEmprestimo comValor(BigDecimal novo) {
    return new CondicoesEmprestimo(
        novo,
        meses,
        jurosMensais,
        contratacao,
        primeiroVencimento,
        tarifa,
        aliquotaFixa,
        aliquotaDiaria,
        tetoDiasTributo);
  }

  public BigDecimal valorLiquido() {
    var liquido = valor.subtract(tarifa).subtract(TributoCredito.calcular(this));
    Validate.isTrue(liquido.signum() > 0, "Custos consomem o valor liberado");
    return liquido;
  }
}
