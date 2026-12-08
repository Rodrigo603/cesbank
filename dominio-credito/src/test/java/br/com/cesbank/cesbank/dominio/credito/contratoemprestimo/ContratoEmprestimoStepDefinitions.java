package br.com.cesbank.cesbank.dominio.credito.contratoemprestimo;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.credito.propostacredito.*;
import io.cucumber.java.pt.*;
import java.math.*;
import java.time.*;
import java.util.*;

public class ContratoEmprestimoStepDefinitions {
  @Dado("um contrato em análise sem conta vinculada")
  public void contratoEmAnalise() {
    var p = PropostaCreditoTest.proposta(new BigDecimal("1000.00"), 12);
    contrato =
        ContratoEmprestimo.emAnalise(
            "1", "1", p.getCondicoes(), p.getPolitica(), PropostaCreditoTest.AGORA);
    assertTrue(contrato.getContaVinculada().isEmpty());
  }

  @Quando("o crédito é aprovado e eu cancelo antes da liberação")
  public void aprovarECancelar() {
    contrato.decidirAnalise(
        contrato.getCondicoes(),
        new DecisaoCredito("APROVADO", "Renda suficiente", PropostaCreditoTest.AGORA));
    contrato.cancelar("Desisti", PropostaCreditoTest.AGORA);
  }

  @Entao("o contrato está cancelado sem conta e não pode ser ativado")
  public void canceladoSemCredito() {
    assertEquals(SituacaoContrato.CANCELADO, contrato.getSituacao());
    assertThrows(
        IllegalStateException.class, () -> contrato.ativar("credito", PropostaCreditoTest.AGORA));
  }

  @Quando("a análise recusa por restrição cadastral")
  public void recusar() {
    contrato.decidirAnalise(
        contrato.getCondicoes(),
        new DecisaoCredito("RECUSADO", "Restrição cadastral", PropostaCreditoTest.AGORA));
  }

  @Entao("o histórico registra análise e recusa com motivo e sem liberação")
  public void recusaAuditavel() {
    assertEquals(SituacaoContrato.RECUSADO, contrato.getSituacao());
    assertEquals(SituacaoContrato.EM_ANALISE, contrato.getHistorico().getFirst().situacao());
    assertEquals("Restrição cadastral", contrato.getHistorico().getLast().motivo());
    assertTrue(contrato.getContaVinculada().isEmpty());
  }

  private ContratoEmprestimo contrato;
  private RuntimeException erro;
  private QuitacaoAntecipada quitacao;
  private int eventos;

  void preparar(String texto) {
    contrato = ContratoEmprestimoTest.contrato();
    if (texto.contains("100.00")) {
      var c =
          new CondicoesEmprestimo(
              new BigDecimal("1000.00"),
              10,
              BigDecimal.ZERO,
              LocalDate.of(2026, 10, 29),
              LocalDate.of(2026, 11, 28),
              BigDecimal.ZERO,
              BigDecimal.ZERO,
              BigDecimal.ZERO,
              365);
      contrato =
          ContratoEmprestimo.novo(
              "1",
              "1",
              "conta",
              c,
              PropostaCreditoTest.politica(),
              Instant.parse("2026-10-29T12:00:00Z"));
      contrato.ativar("credito", Instant.parse("2026-10-29T12:00:00Z"));
    }
    if (texto.contains("liquidado")) {
      var q =
          contrato.simularQuitacao(
              ModalidadeQuitacao.TOTAL, BigDecimal.ZERO, LocalDate.of(2026, 11, 29));
      contrato.quitar(q, "562397fe-a75b-443a-85c7-d1657d10bc70", PropostaCreditoTest.AGORA);
      eventos = contrato.getHistorico().size();
    }
  }

  void executar(String texto) {
    try {
      if (texto.contains("saldo insuficiente"))
        contrato.registrarCobranca(1, "SALDO_INSUFICIENTE", "", PropostaCreditoTest.AGORA);
      else if (texto.contains("indisponível"))
        contrato.registrarCobranca(1, "INDISPONIVEL", "", Instant.parse("2026-12-30T12:00:00Z"));
      else if (texto.contains("ativação")) contrato.ativar("nova", PropostaCreditoTest.AGORA);
      else {
        var modalidade =
            texto.contains("reduzir parcela")
                ? ModalidadeQuitacao.REDUZIR_PARCELA
                : texto.contains("reduzir prazo")
                    ? ModalidadeQuitacao.REDUZIR_PRAZO
                    : ModalidadeQuitacao.TOTAL;
        quitacao =
            contrato.simularQuitacao(
                modalidade, new BigDecimal("200.00"), LocalDate.of(2026, 11, 29));
        if (modalidade != ModalidadeQuitacao.TOTAL)
          contrato.quitar(
              quitacao, "562397fe-a75b-443a-85c7-d1657d10bc70", PropostaCreditoTest.AGORA);
      }
    } catch (RuntimeException e) {
      erro = e;
    }
  }

  void verificar(String texto) {
    if (texto.contains("transição")) {
      assertInstanceOf(IllegalStateException.class, erro);
      assertEquals(eventos, contrato.getHistorico().size());
      return;
    }
    assertNull(erro);
    if (texto.contains("multa única")) {
      assertEquals(SituacaoParcela.EM_ATRASO, contrato.getParcelas().getFirst().situacao());
      assertEquals(new BigDecimal("102.03"), contrato.valorCobranca(1, LocalDate.of(2026, 11, 29)));
    } else if (texto.contains("pendente"))
      assertEquals(SituacaoParcela.PENDENTE, contrato.getParcelas().getFirst().situacao());
    else if (texto.contains("exclui juros futuros")) {
      assertEquals(new BigDecimal("1000.00"), quitacao.valorPagar());
      assertTrue(quitacao.descontoJuros().signum() > 0);
    } else {
      assertEquals(new BigDecimal("800.00"), contrato.saldoPrincipal());
      if (texto.contains("preservada")) assertEquals(12, contrato.getParcelas().size());
      else assertTrue(contrato.getParcelas().size() < 12);
    }
  }

  @Dado(
      "^(há\\ parcela\\ de\\ \"100\\.00\"\\ vencida\\ em\\ \"2026\\-11\\-28\"|há\\ uma\\ parcela\\"
          + " vencida\\ ainda\\ pendente|o\\ contrato\\ tem\\ saldo\\ principal\\ de\\"
          + " \"1000\\.00\"|há\\ contrato\\ com\\ 12\\ parcelas\\ restantes|o\\ contrato\\ está\\"
          + " liquidado)$")
  public void prepararPasso(String texto) {
    preparar(texto);
  }

  @Quando(
      "^(o\\ débito\\ retorna\\ saldo\\ insuficiente\\ em\\ \"2026\\-11\\-29\"|o\\ serviço\\"
          + " financeiro\\ está\\ indisponível|o\\ cliente\\ simula\\ quitação\\ total\\ antes\\"
          + " do\\ próximo\\ vencimento|o\\ cliente\\ antecipa\\ \"200\\.00\"\\ escolhendo\\"
          + " reduzir\\ parcela|o\\ cliente\\ antecipa\\ \"200\\.00\"\\ escolhendo\\ reduzir\\"
          + " prazo|uma\\ ativação\\ é\\ solicitada)$")
  public void executarPasso(String texto) {
    executar(texto);
  }

  @Entao(
      "^(a\\ parcela\\ fica\\ em\\ atraso\\ com\\ multa\\ única\\ e\\ mora\\ de\\ um\\ dia|a\\"
          + " parcela\\ permanece\\ pendente\\ para\\ nova\\ tentativa|o\\ valor\\ da\\ quitação\\"
          + " exclui\\ juros\\ futuros|o\\ principal\\ diminui\\ e\\ a\\ quantidade\\ de\\"
          + " parcelas\\ é\\ preservada|o\\ principal\\ diminui\\ e\\ o\\ prazo\\ restante\\ é\\"
          + " menor|a\\ transição\\ é\\ rejeitada\\ e\\ o\\ histórico\\ permanece\\ preservado)$")
  public void verificarPasso(String texto) {
    verificar(texto);
  }
}
