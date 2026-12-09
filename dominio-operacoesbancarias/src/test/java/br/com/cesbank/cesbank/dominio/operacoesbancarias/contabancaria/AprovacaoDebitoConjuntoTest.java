package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;

class AprovacaoDebitoConjuntoTest {
  @Test
  void somenteTodosOsTitularesPodemLiberarUmUnicoConsumo() {
    var d =
        new AprovacaoDebitoConjunto(
            new AprovacaoDebitoIdentificador("a".repeat(64)),
            new ContaBancariaIdentificador("1"),
            "boleto:1",
            "hash",
            "ana",
            "/backend/boleto/pagar",
            Dinheiro.reais("10.00"),
            Set.of("1", "2"),
            Map.of(),
            false);
    assertThrows(SecurityException.class, () -> d.aprovar("3", "terceiro", Instant.now()));
    assertThrows(IllegalStateException.class, d::consumir);
    var agora = Instant.now();
    d.aprovar("1", "ana", agora);
    d.aprovar("1", "ana", agora.plusSeconds(1));
    assertEquals(1, d.getAprovacoes().size());
    assertFalse(d.todosAprovaram());
    assertThrows(IllegalStateException.class, d::consumir);
    d.aprovar("2", "bia", agora);
    d.consumir();
    assertTrue(d.isConsumida());
    assertThrows(IllegalStateException.class, d::consumir);
    assertThrows(IllegalStateException.class, () -> d.aprovar("1", "ana", agora));
  }
}
