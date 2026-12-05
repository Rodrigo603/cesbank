package br.com.cesbank.cesbank.ui.backend.agendamentos.agendamento;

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
import org.springframework.transaction.*;
import org.springframework.transaction.support.*;

class ExecutorAgendamentosTest {
  static class Transacoes extends AbstractPlatformTransactionManager {
    List<String> eventos = new ArrayList<>();

    @Override
    protected Object doGetTransaction() {
      return new Object();
    }

    @Override
    protected void doBegin(Object o, TransactionDefinition d) {
      eventos.add("inicio");
    }

    @Override
    protected void doCommit(DefaultTransactionStatus s) {
      eventos.add("commit");
    }

    @Override
    protected void doRollback(DefaultTransactionStatus s) {
      eventos.add("rollback");
    }
  }

  @Test
  void semAdaptadoresNaoProcessaPagamentos() {
    var repo = mock(IOcorrenciaExecucaoRepositorio.class);
    var executor =
        new ExecutorAgendamentos(
            new TransactionTemplate(new Transacoes()),
            mock(IAgendamentoRepositorio.class),
            repo,
            AgendamentoControladorTest.vazio(),
            AgendamentoControladorTest.vazio(),
            new PoliticaTentativas(3, 60));
    executor.varrer();
    verifyNoInteractions(repo);
  }

  @Test
  void semFinanceiroSelecionaSomenteAvisosSemBloquearFilaComPagamentosPendentes() {
    var repo = mock(IOcorrenciaExecucaoRepositorio.class);
    var avisos = mock(IAvisoAgendamento.class);
    var executor =
        new ExecutorAgendamentos(
            new TransactionTemplate(new Transacoes()),
            mock(IAgendamentoRepositorio.class),
            repo,
            AgendamentoControladorTest.vazio(),
            AgendamentoControladorTest.provedor(avisos),
            new PoliticaTentativas(3, 60));
    executor.varrer();
    verify(repo).avisosPendentes(any(), eq(100));
    verify(repo, never()).trabalhos(any(), anyInt());
    verifyNoInteractions(avisos);
  }

  @Test
  void springGerenciaAgendamentoEPermiteDesativar() {
    var executor = mock(ExecutorAgendamentos.class);
    var configuracao = new AgendamentoConfiguracao();
    var inativo = configuracao.agendadorAgendamentos(executor, false, 3600);
    inativo.afterPropertiesSet();
    try {
      assertTrue(inativo.getScheduledTasks().isEmpty());
      verifyNoInteractions(executor);
    } finally {
      inativo.destroy();
    }
    var ativo = configuracao.agendadorAgendamentos(executor, true, 3600);
    ativo.afterPropertiesSet();
    try {
      assertEquals(1, ativo.getScheduledTasks().size());
      verifyNoInteractions(executor);
    } finally {
      ativo.destroy();
    }
    assertThrows(
        IllegalArgumentException.class,
        () -> configuracao.agendadorAgendamentos(executor, true, 0));
  }

  @Test
  void falhaTecnicaFazRollbackAntesDeRegistrarNovaTentativa() {
    var tm = new Transacoes();
    var series = mock(IAgendamentoRepositorio.class);
    var repo = mock(IOcorrenciaExecucaoRepositorio.class);
    var financeiro = mock(IExecucaoPagamento.class);
    var avisos = mock(IAvisoAgendamento.class);
    var sid = new AgendamentoIdentificador("1");
    var oid = new OcorrenciaExecucaoIdentificador("1");
    var data = LocalDate.now(OcorrenciaExecucao.FUSO);
    var o =
        OcorrenciaExecucao.nova(
            sid,
            1,
            data,
            data,
            new DadosPagamento(TipoPagamento.PIX, "destino", new BigDecimal("1.00")));
    when(repo.trabalhos(any(), eq(100))).thenReturn(List.of(oid));
    when(repo.buscarPorIdentificador(oid)).thenReturn(o);
    when(series.buscarPorIdentificador(sid))
        .thenReturn(
            new Agendamento(
                Optional.of(sid),
                "c",
                "conta",
                UUID.randomUUID().toString(),
                "assinatura",
                new RegraRecorrencia(
                    data, Frequencia.AVULSA, Optional.empty(), Optional.empty(), false),
                false));
    when(financeiro.executar(anyString(), anyString(), any(), anyString(), any()))
        .thenThrow(new IllegalStateException("Indisponível"));
    var executor =
        new ExecutorAgendamentos(
            new TransactionTemplate(tm),
            series,
            repo,
            AgendamentoControladorTest.provedor(financeiro),
            AgendamentoControladorTest.provedor(avisos),
            new PoliticaTentativas(3, 60));
    executor.varrer();
    assertEquals(List.of("inicio", "commit", "inicio", "rollback", "inicio", "commit"), tm.eventos);
    assertEquals(1, o.getTentativas().size());
    assertEquals("Operação indisponível", o.getTentativas().getFirst().motivo());
    assertTrue(o.getTransacao().isEmpty());
    verifyNoInteractions(avisos);
  }
}
