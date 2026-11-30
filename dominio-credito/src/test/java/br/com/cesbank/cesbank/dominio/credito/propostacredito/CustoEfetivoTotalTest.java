package br.com.cesbank.cesbank.dominio.credito.propostacredito;

import static org.junit.jupiter.api.Assertions.*;

import java.math.*;
import java.time.*;
import org.junit.jupiter.api.Test;

public class CustoEfetivoTotalTest {
  @Test
  void custosElevamCet() {
    var c = PropostaCreditoTest.proposta(new BigDecimal("1000.00"), 12).getCondicoes();
    var cet = CustoEfetivoTotal.calcular(c);
    assertTrue(cet.mensal().compareTo(c.jurosMensais()) > 0);
    assertTrue(cet.anual().compareTo(cet.mensal()) > 0);
  }

  @Test
  void tributoRespeitaTetoPorAmortizacao() {
    var c =
        new CondicoesEmprestimo(
            new BigDecimal("1000.00"),
            24,
            BigDecimal.ZERO,
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 2, 1),
            BigDecimal.ZERO,
            new BigDecimal("0.0038"),
            new BigDecimal("0.000082"),
            365);
    var max =
        c.valor()
            .multiply(c.aliquotaFixa().add(c.aliquotaDiaria().multiply(BigDecimal.valueOf(365))));
    assertTrue(TributoCredito.calcular(c).compareTo(max) <= 0);
    assertTrue(TributoCredito.calcular(c).signum() > 0);
  }

  @Test
  void semCustosESemJurosCetEhZero() {
    var c =
        new CondicoesEmprestimo(
            new BigDecimal("1000.00"),
            10,
            BigDecimal.ZERO,
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 2, 1),
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            365);
    assertEquals(0, CustoEfetivoTotal.calcular(c).mensal().signum());
  }
}
