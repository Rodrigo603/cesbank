package br.com.cesbank.cesbank.dominio.credito.propostacredito;

import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class CalculoPrice {
  public static final MathContext PRECISAO = new MathContext(34, RoundingMode.HALF_EVEN);

  private CalculoPrice() {}

  public static BigDecimal prestacao(BigDecimal valor, BigDecimal juros, int meses) {
    Objects.requireNonNull(valor);
    Objects.requireNonNull(juros);
    Validate.isTrue(
        valor.signum() > 0 && juros.signum() >= 0 && meses > 0 && meses <= 1200,
        "Parâmetros Price inválidos");
    if (juros.signum() == 0)
      return ValorMonetario.arredondar(valor.divide(BigDecimal.valueOf(meses), PRECISAO));
    var fator = BigDecimal.ONE.add(juros).pow(meses, PRECISAO);
    return ValorMonetario.arredondar(
        valor
            .multiply(juros, PRECISAO)
            .multiply(fator, PRECISAO)
            .divide(fator.subtract(BigDecimal.ONE), PRECISAO));
  }

  public static List<ParcelaEmprestimo> cronograma(CondicoesEmprestimo c) {
    return cronogramaFixo(
        c.valor(),
        c.jurosMensais(),
        c.meses(),
        c.primeiroVencimento(),
        prestacao(c.valor(), c.jurosMensais(), c.meses()),
        1);
  }

  public static List<ParcelaEmprestimo> cronogramaFixo(
      BigDecimal principal,
      BigDecimal taxa,
      int meses,
      LocalDate primeiro,
      BigDecimal prestacao,
      int numeroInicial) {
    Objects.requireNonNull(primeiro);
    Validate.isTrue(
        principal.signum() > 0
            && taxa.signum() >= 0
            && meses > 0
            && numeroInicial > 0
            && prestacao.signum() > 0,
        "Cronograma inválido");
    var saldo = principal;
    var resultado = new ArrayList<ParcelaEmprestimo>();
    for (int i = 0; i < meses && saldo.signum() > 0; i++) {
      var juros = ValorMonetario.arredondar(saldo.multiply(taxa, PRECISAO));
      var amortizacao = prestacao.subtract(juros);
      Validate.isTrue(amortizacao.signum() > 0, "Prestação não amortiza o principal");
      if (i == meses - 1 || amortizacao.compareTo(saldo) > 0) amortizacao = saldo;
      resultado.add(
          new ParcelaEmprestimo(
              numeroInicial + i,
              primeiro.plusMonths(i),
              amortizacao.add(juros),
              juros,
              amortizacao,
              SituacaoParcela.PENDENTE,
              Optional.empty()));
      saldo = saldo.subtract(amortizacao);
    }
    Validate.validState(saldo.signum() == 0, "Cronograma não liquida principal");
    return List.copyOf(resultado);
  }
}
