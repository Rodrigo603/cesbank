package br.com.cesbank.cesbank.dominio.credito.propostacredito;

import static org.junit.jupiter.api.Assertions.*;

import java.math.*;
import java.time.*;
import org.junit.jupiter.api.Test;

class CriteriosAnaliseCreditoTest {
  @Test
  void usaTresMesesCivisCompletosNoFusoDoBanco() {
    var criterio = new CriteriosAnaliseCredito(3);
    var agora = Instant.parse("2026-12-01T01:00:00Z");
    assertEquals(Instant.parse("2026-08-01T03:00:00Z"), criterio.inicio(agora));
    assertEquals(Instant.parse("2026-11-01T03:00:00Z"), criterio.fim(agora));
    assertEquals(new BigDecimal("1000.00"), criterio.media(new BigDecimal("3000.00")));
    assertEquals(new BigDecimal("0.00"), criterio.media(BigDecimal.ZERO));
    assertThrows(IllegalArgumentException.class, () -> criterio.media(new BigDecimal("-1")));
    assertThrows(IllegalArgumentException.class, () -> new CriteriosAnaliseCredito(0));
  }
}
