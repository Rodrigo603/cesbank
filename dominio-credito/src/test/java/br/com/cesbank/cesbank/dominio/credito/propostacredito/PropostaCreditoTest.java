package br.com.cesbank.cesbank.dominio.credito.propostacredito;

import static org.junit.jupiter.api.Assertions.*;

import java.math.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

public class PropostaCreditoTest {
  public static final Instant AGORA = Instant.parse("2026-11-29T12:00:00Z");

  public static PoliticaCredito politica() {
    return new PoliticaCredito(
        new BigDecimal("100.00"),
        new BigDecimal("50000.00"),
        3,
        48,
        new BigDecimal("0.01"),
        new BigDecimal("0.30"),
        30,
        30,
        new BigDecimal("20.00"),
        new BigDecimal("0.0038"),
        new BigDecimal("0.000082"),
        365,
        new BigDecimal("0.02"),
        new BigDecimal("0.01"));
  }

  public static PropostaCredito proposta(BigDecimal valor, int meses) {
    var p = politica();
    return new PropostaCredito(
        Optional.empty(),
        "1",
        p.condicoes(valor, meses, LocalDate.of(2026, 11, 29), LocalDate.of(2026, 12, 29)),
        p,
        AGORA.plusSeconds(1800),
        "SIMULADA",
        Optional.empty(),
        Optional.empty());
  }

  @Test
  void simulaApenasDentroDasFaixas() {
    assertThrows(IllegalArgumentException.class, () -> proposta(new BigDecimal("1000.00"), 2));
    assertThrows(IllegalArgumentException.class, () -> proposta(new BigDecimal("99.99"), 12));
  }

  @Test
  void exigeAprovacaoEValidade() {
    var p = proposta(new BigDecimal("1000.00"), 12);
    assertThrows(IllegalStateException.class, () -> p.validarContratacao(AGORA));
    p.analisar(new BigDecimal("3000.00"), BigDecimal.ZERO, new BigDecimal("2500.00"), false, AGORA);
    assertDoesNotThrow(() -> p.validarContratacao(AGORA));
    assertThrows(IllegalStateException.class, () -> p.validarContratacao(AGORA.plusSeconds(1800)));
  }

  @Test
  void recusaRestricaoComMotivo() {
    var p = proposta(new BigDecimal("1000.00"), 12);
    p.analisar(new BigDecimal("3000.00"), BigDecimal.ZERO, new BigDecimal("2500.00"), true, AGORA);
    assertEquals("RECUSADA", p.getSituacao());
    assertEquals("Restrição cadastral", p.getDecisao().orElseThrow().motivo());
  }

  @Test
  void consideraContratosAtivos() {
    var p = proposta(new BigDecimal("1000.00"), 12);
    p.analisar(
        new BigDecimal("1000.00"),
        new BigDecimal("300.00"),
        new BigDecimal("900.00"),
        false,
        AGORA);
    assertEquals("RECUSADA", p.getSituacao());
  }

  @Test
  void contrataçãoRevalidaMargemAposOutroContrato() {
    var p = proposta(new BigDecimal("1000.00"), 12);
    p.analisar(new BigDecimal("1000.00"), BigDecimal.ZERO, new BigDecimal("900.00"), false, AGORA);
    assertThrows(
        IllegalStateException.class,
        () ->
            p.validarElegibilidade(
                new BigDecimal("1000.00"),
                new BigDecimal("300.00"),
                new BigDecimal("900.00"),
                false));
  }

  @Test
  void ofereceReducaoDentroDaMargem() {
    var p = proposta(new BigDecimal("10000.00"), 12);
    p.analisar(
        new BigDecimal("1000.00"),
        new BigDecimal("100.00"),
        new BigDecimal("900.00"),
        false,
        AGORA);
    assertEquals("REDUZIDO", p.getDecisao().orElseThrow().resultado());
    assertTrue(p.getCondicoes().valor().compareTo(new BigDecimal("10000.00")) < 0);
    assertTrue(
        CalculoPrice.prestacao(p.getCondicoes().valor(), p.getCondicoes().jurosMensais(), 12)
                .compareTo(new BigDecimal("200.00"))
            <= 0);
  }

  @Test
  void ofertaReduzidaUsaOsPropriosTributos() {
    var p = proposta(new BigDecimal("50000.00"), 12);
    p.analisar(new BigDecimal("30.00"), BigDecimal.ZERO, new BigDecimal("30.00"), false, AGORA);
    assertEquals("REDUZIDO", p.getDecisao().orElseThrow().resultado());
    assertTrue(
        p.getCondicoes()
                .valor()
                .compareTo(p.getCondicoes().tarifa().add(TributoCredito.calcular(p.getCondicoes())))
            > 0);
  }

  @Test
  void cronogramaConservaPrincipalECarencia() {
    var c = proposta(new BigDecimal("1000.00"), 3).getCondicoes();
    var ps = CalculoPrice.cronograma(c);
    assertEquals(
        new BigDecimal("1000.00"),
        ps.stream().map(p -> p.amortizacao()).reduce(BigDecimal.ZERO, BigDecimal::add));
    assertEquals(LocalDate.of(2026, 12, 29), ps.getFirst().vencimento());
    assertEquals(new BigDecimal("340.02"), ps.getFirst().valor());
    assertEquals(new BigDecimal("10.00"), ps.getFirst().juros());
  }

  @Test
  void usaUltimoDiaDoMes() {
    var c =
        new CondicoesEmprestimo(
            new BigDecimal("1000.00"),
            3,
            BigDecimal.ZERO,
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 1, 31),
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            365);
    var ps = CalculoPrice.cronograma(c);
    assertEquals(LocalDate.of(2026, 2, 28), ps.get(1).vencimento());
    assertEquals(LocalDate.of(2026, 3, 31), ps.get(2).vencimento());
  }
}
