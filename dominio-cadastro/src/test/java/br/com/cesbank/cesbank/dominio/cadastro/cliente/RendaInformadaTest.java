package br.com.cesbank.cesbank.dominio.cadastro.cliente;

import static org.junit.jupiter.api.Assertions.*;

import java.math.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RendaInformadaTest {
  @ParameterizedTest
  @CsvSource({
    "DIARIA,100,3000.00",
    "SEMANAL,600,2600.00",
    "QUINZENAL,1500,3000.00",
    "MENSAL,3000,3000.00",
    "BIMESTRAL,6000,3000.00",
    "TRIMESTRAL,9000,3000.00",
    "SEMESTRAL,18000,3000.00",
    "ANUAL,36000,3000.00",
    "ANUAL,1,0.08"
  })
  void convertePelaPoliticaAprovada(String periodo, String valor, String esperado) {
    var renda =
        new RendaInformada(
            new BigDecimal(valor), periodo, LocalDate.of(2026, 12, 8), Optional.empty());
    assertEquals(new BigDecimal(esperado), renda.mensalizada());
  }

  @Test
  void outrosNaoInventaFrequencia() {
    var renda =
        new RendaInformada(
            new BigDecimal("3000.00"),
            "OUTROS",
            LocalDate.of(2026, 12, 8),
            Optional.of("eventual"));
    assertThrows(IllegalStateException.class, renda::mensalizada);
  }
}
