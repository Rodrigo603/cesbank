package br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class OcorrenciaExecucaoTest {
  LocalDate data = LocalDate.of(2026, 12, 1);
  DadosPagamento pagamento =
      new DadosPagamento(TipoPagamento.PIX, "chave", new BigDecimal("10.00"));

  OcorrenciaExecucao nova() {
    return OcorrenciaExecucao.nova(new AgendamentoIdentificador("1"), 1, data, data, pagamento);
  }

  Instant hora(int h) {
    return data.atTime(h, 0).atZone(OcorrenciaExecucao.FUSO).toInstant();
  }

  ResultadoExecucao temporario() {
    return new ResultadoExecucao("TEMPORARIO", "Sem saldo", Optional.empty());
  }

  @Test
  void naoExecutaAntesDoDiaOuDoIntervalo() {
    var o = nova();
    assertFalse(o.devida(hora(0).minusSeconds(1)));
    o.registrar(temporario(), hora(10), new PoliticaTentativas(3, 60));
    assertFalse(o.devida(hora(10).plusSeconds(3599)));
    assertTrue(o.devida(hora(11)));
    assertThrows(
        IllegalStateException.class,
        () -> o.registrar(temporario(), hora(10), new PoliticaTentativas(3, 60)));
  }

  @Test
  void tentativaNaoImpedeAlteracaoDeOcorrenciaNaoExecutada() {
    var o = nova();
    o.registrar(temporario(), hora(10), new PoliticaTentativas(3, 60));
    String referencia = o.getReferencia();
    var novo = new DadosPagamento(TipoPagamento.PIX, "outro-destino", new BigDecimal("20.00"));
    o.alterar(novo, data.plusDays(1), data.plusDays(1), data);
    assertEquals(novo, o.getPagamento());
    assertNotEquals(referencia, o.getReferencia());
    assertEquals(1, o.getTentativas().size());
    assertEquals(SituacaoOcorrencia.PENDENTE, o.getSituacao());
    o.cancelar(data);
    assertEquals(SituacaoOcorrencia.CANCELADA, o.getSituacao());
  }

  @Test
  void fimDoDiaEncerraSemExecutarAmanha() {
    var o = nova();
    o.registrar(temporario(), hora(23), new PoliticaTentativas(3, 60));
    assertEquals(SituacaoOcorrencia.FALHADA, o.getSituacao());
    var atrasada = nova();
    atrasada.expirar(hora(0).plusSeconds(86400));
    assertTrue(atrasada.avisoPendente());
    assertTrue(atrasada.getTentativas().isEmpty());
  }

  @Test
  void avisoConfirmadoNaoReabrePagamento() {
    var o = nova();
    o.registrar(
        new ResultadoExecucao("DEFINITIVO", "Recusado", Optional.empty()),
        hora(10),
        new PoliticaTentativas(3, 60));
    o.confirmarAviso();
    assertFalse(o.avisoPendente());
    assertFalse(o.devida(hora(11)));
    assertThrows(UnsupportedOperationException.class, () -> o.getTentativas().clear());
  }

  @Test
  void cancelaVesperaMasPreservaHistorico() {
    var o = nova();
    o.cancelar(data.minusDays(1));
    assertEquals(SituacaoOcorrencia.CANCELADA, o.getSituacao());
    o.alterar(pagamento, data.plusDays(2), data.plusDays(2), data);
    assertEquals(SituacaoOcorrencia.CANCELADA, o.getSituacao());
  }

  @Test
  void rejeitaDinheiroInexatoEConfirmacaoSemTransacao() {
    assertThrows(
        ArithmeticException.class,
        () -> new DadosPagamento(TipoPagamento.PIX, "x", new BigDecimal("1.001")));
    assertThrows(
        IllegalArgumentException.class,
        () -> new DadosPagamento(TipoPagamento.PIX, "x", BigDecimal.ZERO));
    assertThrows(
        IllegalArgumentException.class,
        () -> new ResultadoExecucao("CONFIRMADO", "ok", Optional.empty()));
  }

  @Test
  void calendarioELimiteInclusivo() {
    var regra =
        new RegraRecorrencia(
            data, Frequencia.SEMANAL, Optional.empty(), Optional.of(data.plusWeeks(2)), false);
    assertEquals(List.of(data, data.plusWeeks(1), data.plusWeeks(2)), regra.datas());
    assertEquals(
        data.plusDays(2), regra.ajustar(data, data.minusDays(1), d -> d.equals(data.plusDays(2))));
    assertThrows(
        IllegalStateException.class, () -> regra.ajustar(data, data.minusDays(1), d -> false));
  }

  @Test
  void quantidadeECondicaoUnica() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new RegraRecorrencia(
                data, Frequencia.MENSAL, Optional.of(2), Optional.of(data.plusMonths(1)), false));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new RegraRecorrencia(data, Frequencia.DIARIA, Optional.of(0), Optional.empty(), false));
    assertEquals(
        1001,
        new RegraRecorrencia(
                data, Frequencia.DIARIA, Optional.empty(), Optional.of(data.plusDays(1000)), false)
            .datas()
            .size());
  }

  @Test
  void valorEDestinoPodemMudarNoDiaAntesDaExecucao() {
    var o = nova();
    o.registrar(temporario(), hora(10), new PoliticaTentativas(3, 60));
    var proxima = o.getProximaTentativa();
    var novo =
        new DadosPagamento(TipoPagamento.TRANSFERENCIA, "conta-destino", new BigDecimal("15.00"));
    o.alterar(novo, data, data, data);
    assertEquals(novo, o.getPagamento());
    assertEquals(proxima, o.getProximaTentativa());
  }

  @Test
  void editarFalhadaNaoReabrePagamentoNemAdiaAviso() {
    var o = nova();
    o.registrar(
        new ResultadoExecucao("DEFINITIVO", "Destino inválido", Optional.empty()),
        hora(10),
        new PoliticaTentativas(3, 60));
    var aviso = o.getProximaTentativa();
    o.alterar(pagamento, data.plusDays(1), data.plusDays(1), data);
    assertEquals(SituacaoOcorrencia.FALHADA, o.getSituacao());
    assertTrue(o.avisoPendente());
    assertEquals(aviso, o.getProximaTentativa());
    o.alterar(pagamento, o.getNominal(), o.getExecucao(), data.plusDays(3));
    assertEquals(SituacaoOcorrencia.FALHADA, o.getSituacao());
  }

  @Test
  void quantidadeMaiorQueMilNaoRecebeTetoAusenteDoPdf() {
    assertEquals(
        1001,
        new RegraRecorrencia(data, Frequencia.DIARIA, Optional.of(1001), Optional.empty(), false)
            .datas()
            .size());
  }
}
