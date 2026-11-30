package br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi.*;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.*;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.spi.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class ProcessamentoAgendamentoServicoTest {
  IAgendamentoRepositorio series = mock(IAgendamentoRepositorio.class);
  IOcorrenciaExecucaoRepositorio ocorrencias = mock(IOcorrenciaExecucaoRepositorio.class);
  IExecucaoPagamento pagamentos = mock(IExecucaoPagamento.class);
  IAvisoAgendamento avisos = mock(IAvisoAgendamento.class);
  LocalDate data = LocalDate.of(2026, 12, 1);
  AgendamentoIdentificador serie = new AgendamentoIdentificador("1");
  OcorrenciaExecucaoIdentificador id = new OcorrenciaExecucaoIdentificador("1");
  OcorrenciaExecucao o =
      OcorrenciaExecucao.nova(
          serie,
          1,
          data,
          data,
          new DadosPagamento(TipoPagamento.BOLETO, "boleto-externo", new BigDecimal("10.00")));
  Instant instante = data.atTime(10, 0).atZone(OcorrenciaExecucao.FUSO).toInstant();

  ProcessamentoAgendamentoServico servico() {
    when(ocorrencias.buscarPorIdentificador(id)).thenReturn(o);
    when(series.buscarPorIdentificador(serie))
        .thenReturn(
            new Agendamento(
                Optional.of(serie),
                "cliente",
                "conta",
                UUID.randomUUID().toString(),
                "assinatura",
                new RegraRecorrencia(
                    data, Frequencia.AVULSA, Optional.empty(), Optional.empty(), false),
                false));
    return new ProcessamentoAgendamentoServico(
        series, ocorrencias, pagamentos, avisos, new PoliticaTentativas(3, 60));
  }

  @Test
  void operacaoConfereSaldoELimitesNoProvedorUmaUnicaVez() {
    when(pagamentos.executar(anyString(), anyString(), any(), anyString(), any()))
        .thenReturn(new ResultadoExecucao("CONFIRMADO", "Efetivado", Optional.of("t1")));
    var s = servico();
    s.processar(id, instante);
    s.processar(id, instante.plusSeconds(60));
    verify(pagamentos).executar("cliente", "conta", o.getPagamento(), o.getReferencia(), instante);
    assertEquals(Optional.of("t1"), o.getTransacao());
    verifyNoInteractions(avisos);
  }

  @Test
  void novasTentativasPreservamReferenciaEIntervalo() {
    when(pagamentos.executar(anyString(), anyString(), any(), anyString(), any()))
        .thenReturn(
            new ResultadoExecucao("TEMPORARIO", "Saldo ou limite insuficiente", Optional.empty()));
    var s = servico();
    s.processar(id, instante);
    s.processar(id, instante.plusSeconds(1));
    s.processar(id, instante.plusSeconds(3600));
    verify(pagamentos, times(2))
        .executar(eq("cliente"), eq("conta"), eq(o.getPagamento()), eq(o.getReferencia()), any());
    assertEquals(2, o.getTentativas().size());
    assertEquals(SituacaoOcorrencia.PENDENTE, o.getSituacao());
  }

  @Test
  void falhaFinanceiraENotificacaoEmProcessamentosSeparados() {
    when(pagamentos.executar(anyString(), anyString(), any(), anyString(), any()))
        .thenReturn(new ResultadoExecucao("DEFINITIVO", "Boleto vencido", Optional.empty()));
    var s = servico();
    s.processar(id, instante);
    assertTrue(o.avisoPendente());
    verifyNoInteractions(avisos);
    s.processar(id, instante.plusSeconds(60));
    verify(avisos).notificarFalha("cliente", "aviso:" + o.getReferencia(), "Boleto vencido");
    assertFalse(o.avisoPendente());
    verify(pagamentos, times(1)).executar(anyString(), anyString(), any(), anyString(), any());
  }

  @Test
  void atrasoNaoChamaFinanceiro() {
    servico().processar(id, instante.plusSeconds(86400));
    assertEquals(SituacaoOcorrencia.FALHADA, o.getSituacao());
    verifyNoInteractions(pagamentos, avisos);
  }

  @Test
  void excecaoFinanceiraNaoFingeSucessoNemMudaReferencia() {
    String referencia = o.getReferencia();
    when(pagamentos.executar(anyString(), anyString(), any(), anyString(), any()))
        .thenThrow(new IllegalStateException("indisponível"));
    assertThrows(IllegalStateException.class, () -> servico().processar(id, instante));
    assertEquals(SituacaoOcorrencia.PENDENTE, o.getSituacao());
    assertEquals(referencia, o.getReferencia());
    verify(ocorrencias, never()).alterar(any());
  }

  @Test
  void avisoIndisponivelMantemPendenciaSemReexecutarPagamento() {
    when(pagamentos.executar(anyString(), anyString(), any(), anyString(), any()))
        .thenReturn(new ResultadoExecucao("DEFINITIVO", "Destino inválido", Optional.empty()));
    doThrow(new IllegalStateException("Canal indisponível"))
        .when(avisos)
        .notificarFalha(anyString(), anyString(), anyString());
    var s = servico();
    s.processar(id, instante);
    s.processar(id, instante.plusSeconds(60));
    assertTrue(o.avisoPendente());
    assertEquals(instante.plusSeconds(120), o.getProximaTentativa());
    s.processar(id, instante.plusSeconds(61));
    verify(avisos, times(1)).notificarFalha(anyString(), anyString(), anyString());
    doNothing().when(avisos).notificarFalha(anyString(), anyString(), anyString());
    s.processar(id, instante.plusSeconds(120));
    assertFalse(o.avisoPendente());
    verify(pagamentos, times(1)).executar(anyString(), anyString(), any(), anyString(), any());
  }
}
