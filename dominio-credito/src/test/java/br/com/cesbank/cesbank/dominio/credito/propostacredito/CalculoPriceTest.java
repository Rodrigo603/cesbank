package br.com.cesbank.cesbank.dominio.credito.propostacredito;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

public class CalculoPriceTest {
  @Test
  void calculaPrestacaoFrancesa() {
    assertEquals(
        new BigDecimal("340.02"),
        CalculoPrice.prestacao(new BigDecimal("1000.00"), new BigDecimal("0.01"), 3));
  }

  @Test
  void suportaJurosZero() {
    assertEquals(
        new BigDecimal("100.00"),
        CalculoPrice.prestacao(new BigDecimal("1000.00"), BigDecimal.ZERO, 10));
  }

  @Test
  void rejeitaPrazoZero() {
    assertThrows(
        IllegalArgumentException.class,
        () -> CalculoPrice.prestacao(new BigDecimal("1000.00"), BigDecimal.ZERO, 0));
  }
}
