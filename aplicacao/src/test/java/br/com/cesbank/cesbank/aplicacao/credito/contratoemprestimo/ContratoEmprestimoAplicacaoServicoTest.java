package br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.*;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.*;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi.*;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.*;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.spi.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

public class ContratoEmprestimoAplicacaoServicoTest {
  @Test
  void canceladoNaoSolicitaCreditoNemReconsultaElegibilidade() {
    var base = CobrancaParcelasServicoTest.contrato();
    var c =
        ContratoEmprestimo.reconstituir(
            base.getIdentificador(),
            "1",
            "1",
            Optional.empty(),
            base.getCondicoes(),
            base.getParcelas(),
            base.getHistorico().stream()
                .filter(h -> h.situacao() != SituacaoContrato.ATIVO)
                .toList(),
            SituacaoContrato.APROVADO,
            base.getMulta(),
            base.getMoraMensal(),
            Set.of(),
            BigDecimal.ZERO,
            base.getDataUltimaAmortizacao());
    c.cancelar("Desisti", base.getHistorico().getLast().instante());
    var rp = mock(IPropostaCreditoRepositorio.class);
    var rc = mock(IContratoEmprestimoRepositorio.class);
    var op = mock(IOperacoesContaIntegracao.class);
    var d = mock(IDadosAnaliseCredito.class);
    var identidade = mock(IClienteCreditoConsulta.class);
    when(identidade.clienteAutenticado()).thenReturn("1");
    var proposta = mock(PropostaCredito.class);
    when(proposta.getCliente()).thenReturn("1");
    when(rp.buscarPorIdentificador(any())).thenReturn(proposta);
    when(rc.existePorProposta("1")).thenReturn(true);
    when(rc.buscarPorProposta("1")).thenReturn(c);
    when(rc.buscarPorIdentificador(c.getIdentificador().orElseThrow())).thenReturn(c);
    var s = new ContratoEmprestimoAplicacaoServico(rp, rc, op, identidade, d);
    assertThrows(
        IllegalStateException.class,
        () ->
            s.contratar(
                new PropostaCreditoIdentificador("1"),
                "conta1",
                new BigDecimal("1000.00"),
                Instant.now()));
    verifyNoInteractions(op, d);
    verify(rc, never()).incluir(any());
  }

  @ParameterizedTest
  @EnumSource(ModalidadeQuitacao.class)
  void quitacaoConfirmadaPreservaOrdemReferenciaEIdempotencia(ModalidadeQuitacao modalidade) {
    var rc = mock(IContratoEmprestimoRepositorio.class);
    var rp = mock(IPropostaCreditoRepositorio.class);
    var op = mock(IOperacoesContaIntegracao.class);
    var identidade = mock(IClienteCreditoConsulta.class);
    when(identidade.clienteAutenticado()).thenReturn("1");
    var c = spy(CobrancaParcelasServicoTest.contrato());
    when(rc.buscarPorIdentificador(any())).thenReturn(c);
    when(op.debitar(anyString(), any(), anyString()))
        .thenReturn(new IOperacoesContaIntegracao.Resultado("EFETIVADO", "debito-quitacao"));
    var instante = Instant.parse("2026-11-28T12:00:00Z");
    var valor = modalidade == ModalidadeQuitacao.TOTAL ? BigDecimal.ZERO : new BigDecimal("200.00");
    var q = c.simularQuitacao(modalidade, valor, LocalDate.of(2026, 11, 28));
    var comando = "562397fe-a75b-443a-85c7-d1657d10bc70";
    var id = c.getIdentificador().orElseThrow();
    var servico = new ContratoEmprestimoAplicacaoServico(rp, rc, op, identidade, dados());

    assertSame(c, servico.quitar(id, modalidade, valor, comando, q.valorPagar(), instante));

    var ordem = inOrder(rp, rc, op, c);
    ordem.verify(rp).bloquearCliente("1");
    ordem.verify(rc).bloquear(id);
    ordem.verify(op).debitar("conta1", q.valorPagar(), "quitacao:1:" + comando);
    ordem.verify(c).quitar(q, comando, instante);
    ordem.verify(rc).alterar(c);
    assertEquals(
        modalidade == ModalidadeQuitacao.TOTAL
            ? SituacaoContrato.LIQUIDADO
            : SituacaoContrato.ATIVO,
        c.getSituacao());
    assertSame(
        c,
        servico.quitar(
            id, modalidade, valor, comando.toUpperCase(Locale.ROOT), q.valorPagar(), instante));
    verify(op, times(1)).debitar(anyString(), any(), anyString());
    verify(rc, times(1)).alterar(c);
  }

  @ParameterizedTest
  @CsvSource({
    "SALDO_INSUFICIENTE,SaldoInsuficiente",
    "INDISPONIVEL,Integração financeira indisponível"
  })
  void quitacaoSemDebitoConfirmadoPreservaContratoEMensagem(String situacao, String mensagem) {
    var rc = mock(IContratoEmprestimoRepositorio.class);
    var rp = mock(IPropostaCreditoRepositorio.class);
    var op = mock(IOperacoesContaIntegracao.class);
    var identidade = mock(IClienteCreditoConsulta.class);
    when(identidade.clienteAutenticado()).thenReturn("1");
    var c = spy(CobrancaParcelasServicoTest.contrato());
    when(rc.buscarPorIdentificador(any())).thenReturn(c);
    when(op.debitar(anyString(), any(), anyString()))
        .thenReturn(new IOperacoesContaIntegracao.Resultado(situacao, ""));
    var instante = Instant.parse("2026-11-28T12:00:00Z");
    var q =
        c.simularQuitacao(ModalidadeQuitacao.TOTAL, BigDecimal.ZERO, LocalDate.of(2026, 11, 28));
    var servico = new ContratoEmprestimoAplicacaoServico(rp, rc, op, identidade, dados());

    var erro =
        assertThrows(
            IllegalStateException.class,
            () ->
                servico.quitar(
                    c.getIdentificador().orElseThrow(),
                    ModalidadeQuitacao.TOTAL,
                    BigDecimal.ZERO,
                    "562397fe-a75b-443a-85c7-d1657d10bc70",
                    q.valorPagar(),
                    instante));

    assertEquals(mensagem, erro.getMessage());
    assertEquals(SituacaoContrato.ATIVO, c.getSituacao());
    assertTrue(c.getComandosProcessados().isEmpty());
    verify(c, never()).quitar(any(), anyString(), any());
    verify(rc, never()).alterar(any());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void contrataEmContaConjuntaPropriaSemDuplicarLiberacao(boolean contratoPreparado) {
    var rp = mock(IPropostaCreditoRepositorio.class);
    var rc = mock(IContratoEmprestimoRepositorio.class);
    var op = mock(IOperacoesContaIntegracao.class);
    var identidade = mock(IClienteCreditoConsulta.class);
    when(identidade.clienteAutenticado()).thenReturn("1");
    var instante = Instant.parse("2026-11-29T12:00:00Z");
    var politica =
        new PoliticaCredito(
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
    var id = new PropostaCreditoIdentificador("1");
    var p =
        new PropostaCredito(
            Optional.of(id),
            "1",
            politica.condicoes(
                new BigDecimal("1000.00"),
                12,
                LocalDate.of(2026, 11, 29),
                LocalDate.of(2026, 12, 29)),
            politica,
            instante.plusSeconds(1800),
            "SIMULADA",
            Optional.empty(),
            Optional.empty());
    p.analisar(
        new BigDecimal("10000.00"), BigDecimal.ZERO, new BigDecimal("9000.00"), false, instante);
    when(rp.buscarPorIdentificador(id)).thenReturn(p);
    when(op.consultarConta("conta1"))
        .thenReturn(new IOperacoesContaIntegracao.Conta("conta1", Set.of("1", "2"), true, true));
    when(op.creditar(anyString(), any(), anyString()))
        .thenReturn(new IOperacoesContaIntegracao.Resultado("EFETIVADO", "credito-1"));
    when(rc.incluir(any()))
        .thenAnswer(
            invocacao -> {
              br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.ContratoEmprestimo c =
                  invocacao.getArgument(0);
              return new br.com.cesbank.cesbank.dominio.credito.contratoemprestimo
                  .ContratoEmprestimo(
                  Optional.of(
                      new br.com.cesbank.cesbank.dominio.credito.contratoemprestimo
                          .ContratoEmprestimoIdentificador("1")),
                  c.getCliente(),
                  c.getProposta(),
                  c.getConta(),
                  c.getCondicoes(),
                  c.getParcelas(),
                  c.getHistorico(),
                  c.getSituacao(),
                  c.getMulta(),
                  c.getMoraMensal(),
                  c.getComandosProcessados(),
                  c.getAmortizadoAntecipadamente(),
                  c.getDataUltimaAmortizacao());
            });
    var servico = new ContratoEmprestimoAplicacaoServico(rp, rc, op, identidade, dados());
    if (contratoPreparado) {
      var pendente = ContratoEmprestimo.emAnalise("1", "1", p.getCondicoes(), politica, instante);
      pendente =
          ContratoEmprestimo.reconstituir(
              Optional.of(new ContratoEmprestimoIdentificador("1")),
              pendente.getCliente(),
              pendente.getProposta(),
              pendente.getContaVinculada(),
              pendente.getCondicoes(),
              pendente.getParcelas(),
              pendente.getHistorico(),
              pendente.getSituacao(),
              pendente.getMulta(),
              pendente.getMoraMensal(),
              pendente.getComandosProcessados(),
              pendente.getAmortizadoAntecipadamente(),
              pendente.getDataUltimaAmortizacao());
      pendente.decidirAnalise(p.getCondicoes(), p.getDecisao().orElseThrow());
      when(rc.existePorProposta("1")).thenReturn(true);
      when(rc.buscarPorProposta("1")).thenReturn(pendente);
      when(rc.buscarPorIdentificador(pendente.getIdentificador().orElseThrow()))
          .thenReturn(pendente);
    }
    var contratado = servico.contratar(id, "conta1", new BigDecimal("1000.00"), instante);
    assertEquals(
        br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.SituacaoContrato.ATIVO,
        contratado.getSituacao());
    assertEquals("CONTRATADA", p.getSituacao());
    if (contratoPreparado) verify(rc, never()).incluir(any());
    when(rc.existePorProposta("1")).thenReturn(true);
    when(rc.buscarPorProposta("1")).thenReturn(contratado);
    when(rc.buscarPorIdentificador(contratado.getIdentificador().orElseThrow()))
        .thenReturn(contratado);
    assertSame(contratado, servico.contratar(id, "conta1", new BigDecimal("1000.00"), instante));
    verify(op, times(1)).creditar("conta1", p.getCondicoes().valorLiquido(), "emprestimo:1");
  }

  @Test
  void valorDeQuitacaoDesatualizadoNaoGeraDebito() {
    var rc = mock(IContratoEmprestimoRepositorio.class);
    var rp = mock(IPropostaCreditoRepositorio.class);
    var op = mock(IOperacoesContaIntegracao.class);
    var identidade = mock(IClienteCreditoConsulta.class);
    when(identidade.clienteAutenticado()).thenReturn("1");
    var c = CobrancaParcelasServicoTest.contrato();
    when(rc.buscarPorIdentificador(any())).thenReturn(c);
    var s = new ContratoEmprestimoAplicacaoServico(rp, rc, op, identidade, dados());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            s.quitar(
                new br.com.cesbank.cesbank.dominio.credito.contratoemprestimo
                    .ContratoEmprestimoIdentificador("1"),
                br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.ModalidadeQuitacao.TOTAL,
                BigDecimal.ZERO,
                "562397fe-a75b-443a-85c7-d1657d10bc70",
                new BigDecimal("0.01"),
                Instant.parse("2026-11-29T12:00:00Z")));
    verifyNoInteractions(op);
  }

  private static IDadosAnaliseCredito dados() {
    var d = mock(IDadosAnaliseCredito.class);
    when(d.consultar(anyString()))
        .thenReturn(
            new IDadosAnaliseCredito.Dados(
                new BigDecimal("10000.00"), new BigDecimal("9000.00"), List.of()));
    return d;
  }

  @Test
  void contaDeTerceiroNaoRecebeCredito() {
    var rp = mock(IPropostaCreditoRepositorio.class);
    var rc = mock(IContratoEmprestimoRepositorio.class);
    var op = mock(IOperacoesContaIntegracao.class);
    var identidade = mock(IClienteCreditoConsulta.class);
    when(identidade.clienteAutenticado()).thenReturn("1");
    var p = mock(PropostaCredito.class);
    var id = new PropostaCreditoIdentificador("1");
    when(p.getCliente()).thenReturn("1");
    when(p.getIdentificador()).thenReturn(Optional.of(id));
    when(p.getCondicoes())
        .thenReturn(
            new CondicoesEmprestimo(
                new BigDecimal("1000.00"),
                12,
                new BigDecimal("0.01"),
                LocalDate.of(2026, 11, 29),
                LocalDate.of(2026, 12, 29),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                365));
    when(rp.buscarPorIdentificador(id)).thenReturn(p);
    when(op.consultarConta("terceiro"))
        .thenReturn(new IOperacoesContaIntegracao.Conta("terceiro", Set.of("2"), true, true));
    doThrow(new IllegalArgumentException("Titularidade")).when(p).validarConta(false, true, true);
    var s = new ContratoEmprestimoAplicacaoServico(rp, rc, op, identidade, dados());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            s.contratar(
                id, "terceiro", new BigDecimal("1000.00"), Instant.parse("2026-11-29T12:00:00Z")));
    verify(op, never()).creditar(anyString(), any(), anyString());
  }

  @Test
  void propostaDeOutroClienteNaoPodeSerConsultada() {
    var rp = mock(IPropostaCreditoRepositorio.class);
    var identidade = mock(IClienteCreditoConsulta.class);
    when(identidade.clienteAutenticado()).thenReturn("1");
    var p = mock(PropostaCredito.class);
    var id = new PropostaCreditoIdentificador("1");
    when(p.getCliente()).thenReturn("2");
    when(rp.buscarPorIdentificador(id)).thenReturn(p);
    var op = mock(IOperacoesContaIntegracao.class);
    var s =
        new ContratoEmprestimoAplicacaoServico(
            rp, mock(IContratoEmprestimoRepositorio.class), op, identidade, dados());
    assertThrows(
        SecurityException.class, () -> s.contratar(id, "conta", BigDecimal.ONE, Instant.EPOCH));
    verifyNoInteractions(op);
  }
}
