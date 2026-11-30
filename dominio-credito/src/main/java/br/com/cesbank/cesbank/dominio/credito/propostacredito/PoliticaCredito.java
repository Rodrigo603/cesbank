package br.com.cesbank.cesbank.dominio.credito.propostacredito;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.math.*;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.Validate;

/** Parâmetros versionados fornecidos pelo provedor; não há taxas de produção presumidas. */
public record PoliticaCredito(
    BigDecimal valorMinimo,
    BigDecimal valorMaximo,
    int mesesMinimos,
    int mesesMaximos,
    BigDecimal jurosMensais,
    BigDecimal comprometimentoMaximo,
    int validadeMinutos,
    int carenciaDias,
    BigDecimal tarifa,
    BigDecimal aliquotaFixa,
    BigDecimal aliquotaDiaria,
    int tetoDiasTributo,
    BigDecimal multa,
    BigDecimal moraMensal)
    implements IObjetoValor {
  public PoliticaCredito {
    for (var x :
        List.of(
            valorMinimo,
            valorMaximo,
            jurosMensais,
            comprometimentoMaximo,
            tarifa,
            aliquotaFixa,
            aliquotaDiaria,
            multa,
            moraMensal)) Validate.isTrue(x.signum() >= 0, "Parâmetro negativo");
    Validate.isTrue(
        valorMinimo.signum() > 0 && valorMaximo.compareTo(valorMinimo) >= 0,
        "Faixa de valor inválida");
    Validate.isTrue(
        mesesMinimos > 0 && mesesMaximos >= mesesMinimos && mesesMaximos <= 1200,
        "Faixa de prazo inválida");
    Validate.isTrue(
        comprometimentoMaximo.compareTo(BigDecimal.ONE) <= 0, "Percentual de renda inválido");
    Validate.isTrue(
        validadeMinutos > 0 && carenciaDias > 0 && tetoDiasTributo > 0,
        "Prazo da política inválido");
    valorMinimo = new ValorMonetario(valorMinimo).valor();
    valorMaximo = new ValorMonetario(valorMaximo).valor();
    tarifa = new ValorMonetario(tarifa).valor();
    jurosMensais = jurosMensais.setScale(10, RoundingMode.UNNECESSARY).stripTrailingZeros();
    comprometimentoMaximo =
        comprometimentoMaximo.setScale(10, RoundingMode.UNNECESSARY).stripTrailingZeros();
    aliquotaFixa = aliquotaFixa.setScale(10, RoundingMode.UNNECESSARY).stripTrailingZeros();
    aliquotaDiaria = aliquotaDiaria.setScale(10, RoundingMode.UNNECESSARY).stripTrailingZeros();
    multa = multa.setScale(10, RoundingMode.UNNECESSARY).stripTrailingZeros();
    moraMensal = moraMensal.setScale(10, RoundingMode.UNNECESSARY).stripTrailingZeros();
  }

  public void validar(
      BigDecimal valor, int meses, LocalDate contratacao, LocalDate primeiroVencimento) {
    new ValorMonetario(valor);
    Objects.requireNonNull(contratacao);
    Objects.requireNonNull(primeiroVencimento);
    Validate.isTrue(
        valor.compareTo(valorMinimo) >= 0 && valor.compareTo(valorMaximo) <= 0,
        "Valor fora da faixa");
    Validate.isTrue(meses >= mesesMinimos && meses <= mesesMaximos, "Prazo fora da faixa");
    Validate.isTrue(
        !primeiroVencimento.isBefore(contratacao.plusDays(carenciaDias)),
        "Primeiro vencimento não respeita carência");
  }

  public CondicoesEmprestimo condicoes(
      BigDecimal valor, int meses, LocalDate data, LocalDate primeiro) {
    validar(valor, meses, data, primeiro);
    return new CondicoesEmprestimo(
        valor,
        meses,
        jurosMensais,
        data,
        primeiro,
        tarifa,
        aliquotaFixa,
        aliquotaDiaria,
        tetoDiasTributo);
  }
}
