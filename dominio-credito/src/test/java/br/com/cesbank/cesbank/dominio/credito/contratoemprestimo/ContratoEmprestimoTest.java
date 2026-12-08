package br.com.cesbank.cesbank.dominio.credito.contratoemprestimo;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.credito.propostacredito.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

public class ContratoEmprestimoTest {
  @Test
  void analiseSemContaPermiteCancelarAntesDaLiberacao() {
    var p = PropostaCreditoTest.proposta(new BigDecimal("1000.00"), 12);
    var c =
        ContratoEmprestimo.emAnalise(
            "1", "1", p.getCondicoes(), p.getPolitica(), PropostaCreditoTest.AGORA);
    assertEquals(SituacaoContrato.EM_ANALISE, c.getSituacao());
    assertTrue(c.getContaVinculada().isEmpty());
    assertEquals(0, c.saldoPrincipal().signum());
    assertThrows(IllegalStateException.class, () -> c.ativar("credito", PropostaCreditoTest.AGORA));
    c.decidirAnalise(
        p.getCondicoes(),
        new DecisaoCredito("APROVADO", "Renda suficiente", PropostaCreditoTest.AGORA));
    c.cancelar("Desisti", PropostaCreditoTest.AGORA);
    assertEquals(SituacaoContrato.CANCELADO, c.getSituacao());
    assertThrows(IllegalStateException.class, () -> c.vincularConta("conta1"));
    assertThrows(IllegalStateException.class, () -> c.ativar("credito", PropostaCreditoTest.AGORA));
  }

  @Test
  void recusaERegistradaNoContratoSemForjarCredito() {
    var p = PropostaCreditoTest.proposta(new BigDecimal("1000.00"), 12);
    var c =
        ContratoEmprestimo.emAnalise(
            "1", "1", p.getCondicoes(), p.getPolitica(), PropostaCreditoTest.AGORA);
    c.decidirAnalise(
        p.getCondicoes(),
        new DecisaoCredito("RECUSADO", "Restrição cadastral", PropostaCreditoTest.AGORA));
    assertEquals(SituacaoContrato.RECUSADO, c.getSituacao());
    assertEquals("Restrição cadastral", c.getHistorico().getLast().motivo());
    assertEquals(2, c.getHistorico().size());
    assertThrows(IllegalStateException.class, () -> c.vincularConta("conta1"));
  }

  @Test
  void aprovadaVinculaContaAntesDeAtivar() {
    var p = PropostaCreditoTest.proposta(new BigDecimal("1000.00"), 12);
    var c =
        ContratoEmprestimo.emAnalise(
            "1", "1", p.getCondicoes(), p.getPolitica(), PropostaCreditoTest.AGORA);
    c.decidirAnalise(
        p.getCondicoes(),
        new DecisaoCredito("APROVADO", "Renda suficiente", PropostaCreditoTest.AGORA));
    assertThrows(IllegalStateException.class, () -> c.ativar("credito", PropostaCreditoTest.AGORA));
    c.vincularConta("conta1");
    c.ativar("credito", PropostaCreditoTest.AGORA);
    assertEquals("conta1", c.getConta());
    assertEquals(new BigDecimal("1000.00"), c.saldoPrincipal());
  }

  @Test
  void mesmaIdentidadeDeComandoIndependeDeMaiusculas() {
    var c = contrato();
    var q =
        c.simularQuitacao(
            ModalidadeQuitacao.REDUZIR_PARCELA,
            new BigDecimal("200.00"),
            LocalDate.of(2026, 11, 29));
    var comando = "562397fe-a75b-443a-85c7-d1657d10bc70";
    c.quitar(q, comando, PropostaCreditoTest.AGORA);
    assertDoesNotThrow(
        () -> c.quitar(q, comando.toUpperCase(Locale.ROOT), PropostaCreditoTest.AGORA));
    assertEquals(new BigDecimal("800.00"), c.saldoPrincipal());
  }

  public static ContratoEmprestimo contrato() {
    var p = PropostaCreditoTest.proposta(new BigDecimal("1000.00"), 12);
    var c =
        ContratoEmprestimo.novo(
            "1", "1", "conta1", p.getCondicoes(), p.getPolitica(), PropostaCreditoTest.AGORA);
    c.ativar("credito1", PropostaCreditoTest.AGORA);
    return c;
  }

  @Test
  void saldoInsuficienteMarcaAtraso() {
    var c = contrato();
    var instante = Instant.parse("2026-12-30T12:00:00Z");
    c.registrarCobranca(1, "SALDO_INSUFICIENTE", "", instante);
    assertEquals(SituacaoContrato.EM_ATRASO, c.getSituacao());
    assertEquals(SituacaoParcela.EM_ATRASO, c.getParcelas().getFirst().situacao());
    var cobrado = c.valorCobranca(1, LocalDate.of(2026, 12, 30));
    c.registrarCobranca(1, "SALDO_INSUFICIENTE", "", instante);
    assertEquals(cobrado, c.valorCobranca(1, LocalDate.of(2026, 12, 30)));
    assertTrue(cobrado.compareTo(c.getParcelas().getFirst().valor()) > 0);
  }

  @Test
  void indisponibilidadeNaoInventaInadimplencia() {
    var c = contrato();
    c.registrarCobranca(1, "INDISPONIVEL", "", Instant.parse("2026-12-30T12:00:00Z"));
    assertEquals(SituacaoParcela.PENDENTE, c.getParcelas().getFirst().situacao());
    assertEquals(SituacaoContrato.ATIVO, c.getSituacao());
  }

  @Test
  void naoCobraAntesDeVencer() {
    var c = contrato();
    assertThrows(
        IllegalStateException.class,
        () -> c.registrarCobranca(1, "EFETIVADO", "deb1", PropostaCreditoTest.AGORA));
  }

  @Test
  void naoPodeAtivarNovamenteOuCancelarAtivo() {
    var c = contrato();
    assertThrows(
        IllegalStateException.class, () -> c.ativar("credito2", PropostaCreditoTest.AGORA));
    assertThrows(
        IllegalStateException.class, () -> c.cancelar("pedido", PropostaCreditoTest.AGORA));
  }

  @Test
  void quitaTotalSemJurosFuturos() {
    var c = contrato();
    var q =
        c.simularQuitacao(ModalidadeQuitacao.TOTAL, BigDecimal.ZERO, LocalDate.of(2026, 11, 29));
    assertEquals(new BigDecimal("1000.00"), q.valorPagar());
    assertTrue(q.descontoJuros().signum() > 0);
    c.quitar(q, "562397fe-a75b-443a-85c7-d1657d10bc70", PropostaCreditoTest.AGORA);
    assertEquals(SituacaoContrato.LIQUIDADO, c.getSituacao());
    assertEquals(0, c.saldoPrincipal().signum());
    assertThrows(IllegalStateException.class, () -> c.ativar("novo", PropostaCreditoTest.AGORA));
  }

  @Test
  void parcialReduzParcelaPreservandoPrazo() {
    var c = contrato();
    var anterior = c.getParcelas().getFirst().valor();
    var q =
        c.simularQuitacao(
            ModalidadeQuitacao.REDUZIR_PARCELA,
            new BigDecimal("200.00"),
            LocalDate.of(2026, 11, 29));
    c.quitar(q, "562397fe-a75b-443a-85c7-d1657d10bc70", PropostaCreditoTest.AGORA);
    assertEquals(new BigDecimal("800.00"), c.saldoPrincipal());
    assertEquals(12, c.getParcelas().size());
    assertTrue(c.getParcelas().getFirst().valor().compareTo(anterior) < 0);
  }

  @Test
  void parcialReduzPrazoEComandoNaoDuplica() {
    var c = contrato();
    var q =
        c.simularQuitacao(
            ModalidadeQuitacao.REDUZIR_PRAZO, new BigDecimal("200.00"), LocalDate.of(2026, 11, 29));
    c.quitar(q, "562397fe-a75b-443a-85c7-d1657d10bc70", PropostaCreditoTest.AGORA);
    int eventos = c.getHistorico().size();
    c.quitar(q, "562397fe-a75b-443a-85c7-d1657d10bc70", PropostaCreditoTest.AGORA);
    assertEquals(new BigDecimal("800.00"), c.saldoPrincipal());
    assertTrue(c.getParcelas().size() < 12);
    assertEquals(eventos, c.getHistorico().size());
  }

  @Test
  void reconstituicaoNaoAceitaPrincipalInconsistente() {
    var c = contrato();
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new ContratoEmprestimo(
                Optional.empty(),
                c.getCliente(),
                c.getProposta(),
                c.getConta(),
                c.getCondicoes(),
                c.getParcelas(),
                c.getHistorico(),
                c.getSituacao(),
                c.getMulta(),
                c.getMoraMensal(),
                Set.of(),
                BigDecimal.ONE,
                c.getDataUltimaAmortizacao()));
  }

  @Test
  void descontoParcialCorrespondeAosJurosEfetivamenteEliminados() {
    var c = contrato();
    var jurosAntes =
        c.getParcelas().stream()
            .map(ParcelaEmprestimo::juros)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    var q =
        c.simularQuitacao(
            ModalidadeQuitacao.REDUZIR_PARCELA,
            new BigDecimal("200.00"),
            LocalDate.of(2026, 11, 29));
    c.quitar(q, "562397fe-a75b-443a-85c7-d1657d10bc70", PropostaCreditoTest.AGORA);
    var jurosDepois =
        c.getParcelas().stream()
            .map(ParcelaEmprestimo::juros)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    assertEquals(jurosAntes.subtract(jurosDepois), q.descontoJuros());
  }

  @Test
  void aposParcialJurosIncorridosUsamNovoPrincipalEData() {
    var c = contrato();
    var data = LocalDate.of(2026, 12, 9);
    var instante = Instant.parse("2026-12-09T12:00:00Z");
    var q = c.simularQuitacao(ModalidadeQuitacao.REDUZIR_PARCELA, new BigDecimal("200.00"), data);
    c.quitar(q, "562397fe-a75b-443a-85c7-d1657d10bc70", instante);
    var posterior = c.simularQuitacao(ModalidadeQuitacao.TOTAL, BigDecimal.ZERO, data.plusDays(15));
    assertEquals(new BigDecimal("4.00"), posterior.encargos());
  }
}
