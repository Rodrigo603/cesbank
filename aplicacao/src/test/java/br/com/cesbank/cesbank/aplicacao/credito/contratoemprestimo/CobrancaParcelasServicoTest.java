package br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.*;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.*;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class CobrancaParcelasServicoTest {
  public static ContratoEmprestimo contrato() {
    var c =
        new br.com.cesbank.cesbank.dominio.credito.propostacredito.CondicoesEmprestimo(
            new java.math.BigDecimal("1000.00"),
            10,
            java.math.BigDecimal.ZERO,
            LocalDate.of(2026, 10, 29),
            LocalDate.of(2026, 11, 28),
            java.math.BigDecimal.ZERO,
            java.math.BigDecimal.ZERO,
            java.math.BigDecimal.ZERO,
            365);
    return new ContratoEmprestimo(
        Optional.of(new ContratoEmprestimoIdentificador("1")),
        "1",
        "1",
        "conta1",
        c,
        br.com.cesbank.cesbank.dominio.credito.propostacredito.CalculoPrice.cronograma(c),
        List.of(
            new HistoricoContrato(
                SituacaoContrato.EM_ANALISE, "Análise", Instant.parse("2026-10-29T12:00:00Z")),
            new HistoricoContrato(
                SituacaoContrato.APROVADO, "Aprovado", Instant.parse("2026-10-29T12:00:00Z")),
            new HistoricoContrato(
                SituacaoContrato.ATIVO,
                "Crédito confirmado",
                Instant.parse("2026-10-29T12:00:00Z"))),
        SituacaoContrato.ATIVO,
        new java.math.BigDecimal("0.02"),
        new java.math.BigDecimal("0.01"),
        Set.of(),
        java.math.BigDecimal.ZERO,
        c.contratacao());
  }

  @Test
  void debitoConfirmadoNaoERepetido() {
    var c = spy(contrato());
    var r = mock(IContratoEmprestimoRepositorio.class);
    var op = mock(IOperacoesContaIntegracao.class);
    when(r.comParcelasVencidas(any())).thenReturn(List.of(c));
    when(r.buscarPorIdentificador(any())).thenReturn(c);
    when(op.debitar(anyString(), any(), anyString()))
        .thenReturn(new IOperacoesContaIntegracao.Resultado("EFETIVADO", "debito-1"));
    var s = new CobrancaParcelasServico(r, op);
    var instante = Instant.parse("2026-11-28T12:00:00Z");
    assertEquals(1, s.processar(instante));
    assertEquals(0, s.processar(instante));
    verify(op, times(1))
        .debitar(
            eq("conta1"), eq(new java.math.BigDecimal("100.00")), eq("parcela:1:1:2026-11-28"));
    assertEquals(SituacaoParcela.PAGA, c.getParcelas().getFirst().situacao());
    var ordem = inOrder(op, c, r);
    ordem
        .verify(op)
        .debitar("conta1", new java.math.BigDecimal("100.00"), "parcela:1:1:2026-11-28");
    ordem.verify(c).registrarCobranca(1, "EFETIVADO", "debito-1", instante);
    ordem.verify(r).alterar(c);
  }

  @ParameterizedTest
  @ValueSource(strings = {"SALDO_INSUFICIENTE", "INDISPONIVEL"})
  void falhaRegistraResultadoEPersisteAntesDeInterromperParcelasDoContrato(String situacao) {
    var c = spy(contrato());
    var r = mock(IContratoEmprestimoRepositorio.class);
    var op = mock(IOperacoesContaIntegracao.class);
    var instante = Instant.parse("2026-12-29T12:00:00Z");
    when(r.comParcelasVencidas(any())).thenReturn(List.of(c));
    when(r.buscarPorIdentificador(any())).thenReturn(c);
    when(op.debitar(anyString(), any(), anyString()))
        .thenReturn(new IOperacoesContaIntegracao.Resultado(situacao, ""));

    assertEquals(1, new CobrancaParcelasServico(r, op).processar(instante));

    var ordem = inOrder(r, op, c);
    ordem.verify(r).bloquear(c.getIdentificador().orElseThrow());
    ordem.verify(r).buscarPorIdentificador(c.getIdentificador().orElseThrow());
    ordem.verify(op).debitar(eq("conta1"), any(), eq("parcela:1:1:2026-11-28"));
    ordem.verify(c).registrarCobranca(1, situacao, "", instante);
    ordem.verify(r).alterar(c);
    verify(op, times(1)).debitar(anyString(), any(), anyString());
    verify(r, times(1)).alterar(c);
    assertEquals(
        situacao.equals("SALDO_INSUFICIENTE")
            ? SituacaoParcela.EM_ATRASO
            : SituacaoParcela.PENDENTE,
        c.getParcelas().getFirst().situacao());
    assertEquals(SituacaoParcela.PENDENTE, c.getParcelas().get(1).situacao());
  }

  @Test
  void insuficienciaRegistraAtrasoSemExecutarServicoBancarioReal() {
    var c = contrato();
    var r = mock(IContratoEmprestimoRepositorio.class);
    var op = mock(IOperacoesContaIntegracao.class);
    when(r.comParcelasVencidas(any())).thenReturn(List.of(c));
    when(r.buscarPorIdentificador(any())).thenReturn(c);
    when(op.debitar(anyString(), any(), anyString()))
        .thenReturn(new IOperacoesContaIntegracao.Resultado("SALDO_INSUFICIENTE", ""));
    new CobrancaParcelasServico(r, op).processar(Instant.parse("2026-11-29T12:00:00Z"));
    assertEquals(SituacaoContrato.EM_ATRASO, c.getSituacao());
    verify(op).debitar(eq("conta1"), eq(new java.math.BigDecimal("102.03")), anyString());
  }

  @Test
  void semVencimentosNaoSolicitaDebito() {
    var r = mock(IContratoEmprestimoRepositorio.class);
    var op = mock(IOperacoesContaIntegracao.class);
    when(r.comParcelasVencidas(any())).thenReturn(List.of());
    assertEquals(0, new CobrancaParcelasServico(r, op).processar(Instant.EPOCH));
    verifyNoInteractions(op);
  }

  @Test void aceitePendenteDaConjuntaNaoInterrompeACobrancaDasDemaisContas() {
    var conjunta=spy(contrato());var individual=spy(contrato());
    when(individual.getIdentificador()).thenReturn(Optional.of(new ContratoEmprestimoIdentificador("2")));
    when(individual.getConta()).thenReturn("conta2");
    var repositorio=mock(IContratoEmprestimoRepositorio.class);var operacoes=mock(IOperacoesContaIntegracao.class);
    when(repositorio.comParcelasVencidas(any())).thenReturn(List.of(conjunta,individual));
    when(repositorio.buscarPorIdentificador(new ContratoEmprestimoIdentificador("1"))).thenReturn(conjunta);
    when(repositorio.buscarPorIdentificador(new ContratoEmprestimoIdentificador("2"))).thenReturn(individual);
    when(operacoes.debitar(eq("conta1"),any(),anyString())).thenThrow(new br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DebitoConjuntoPendenteExcecao("pendente"));
    when(operacoes.debitar(eq("conta2"),any(),anyString())).thenReturn(new IOperacoesContaIntegracao.Resultado("EFETIVADO","debito2"));
    assertEquals(1,new CobrancaParcelasServico(repositorio,operacoes).processar(Instant.parse("2026-11-28T12:00:00Z")));
    assertNotEquals(SituacaoParcela.PAGA,conjunta.getParcelas().getFirst().situacao());
    assertEquals(SituacaoParcela.PAGA,individual.getParcelas().getFirst().situacao());
    verify(repositorio,never()).alterar(conjunta);
  }
}
