package br.com.cesbank.cesbank.infraestrutura.credito.propostacredito;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class PropostaCreditoRepositorioTest {
  @Autowired private IPropostaCreditoRepositorioJpa jpa;
  @Autowired private jakarta.persistence.EntityManager em;

  @Test
  void conservaDadosAposLimparContexto() {
    var politica =
        new br.com.cesbank.cesbank.dominio.credito.propostacredito.PoliticaCredito(
            new java.math.BigDecimal("100.00"),
            new java.math.BigDecimal("50000.00"),
            3,
            48,
            new java.math.BigDecimal("0.01"),
            new java.math.BigDecimal("0.30"),
            30,
            30,
            new java.math.BigDecimal("20.00"),
            new java.math.BigDecimal("0.0038"),
            new java.math.BigDecimal("0.000082"),
            365,
            new java.math.BigDecimal("0.02"),
            new java.math.BigDecimal("0.01"));
    var c =
        new br.com.cesbank.cesbank.dominio.credito.propostacredito.PropostaCredito(
            java.util.Optional.empty(),
            "1",
            politica.condicoes(
                new java.math.BigDecimal("1000.00"),
                12,
                java.time.LocalDate.of(2026, 11, 29),
                java.time.LocalDate.of(2026, 12, 29)),
            politica,
            java.time.Instant.parse("2026-11-29T12:30:00Z"),
            "SIMULADA",
            java.util.Optional.empty(),
            java.util.Optional.empty());
    var repo = new PropostaCreditoRepositorio(jpa);
    var salvo = repo.incluir(c);
    em.flush();
    em.clear();
    var buscado = repo.buscarPorIdentificador(salvo.getIdentificador().orElseThrow());
    assertEquals(c.getCondicoes(), buscado.getCondicoes());
    assertEquals(c.getPolitica(), buscado.getPolitica());
  }

  @Test
  void identificadorInexistenteNaoRetornaNulo() {
    var repo = new PropostaCreditoRepositorio(jpa);
    assertThrows(
        java.util.NoSuchElementException.class,
        () ->
            repo.buscarPorIdentificador(
                new br.com.cesbank.cesbank.dominio.credito.propostacredito
                    .PropostaCreditoIdentificador("999")));
  }
}
