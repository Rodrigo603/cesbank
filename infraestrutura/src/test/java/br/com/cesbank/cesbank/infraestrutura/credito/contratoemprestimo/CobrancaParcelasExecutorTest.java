package br.com.cesbank.cesbank.infraestrutura.credito.contratoemprestimo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.IOperacoesContaIntegracao;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi.IContratoEmprestimoRepositorio;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.transaction.*;

class CobrancaParcelasExecutorTest {
  @SuppressWarnings({"unchecked", "rawtypes"})
  @Test
  void agendaTransacionaRecuperaFalhaEParaSemEsperarTempoReal() {
    var repositorio = mock(IContratoEmprestimoRepositorio.class);
    ObjectProvider<IOperacoesContaIntegracao> operacoes = mock(ObjectProvider.class);
    var transacoes = mock(PlatformTransactionManager.class);
    when(transacoes.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
    var scheduler = mock(TaskScheduler.class);
    ScheduledFuture tarefa = mock(ScheduledFuture.class);
    when(scheduler.scheduleWithFixedDelay(
            any(Runnable.class), any(Instant.class), eq(Duration.ofMinutes(1))))
        .thenReturn(tarefa);
    var agora = Instant.parse("2026-12-08T12:00:00Z");
    var executor =
        new CobrancaParcelasExecutor(
            repositorio, operacoes, transacoes, scheduler, Clock.fixed(agora, ZoneOffset.UTC));
    executor.start();
    executor.start();
    executor.executar();
    verifyNoInteractions(repositorio, transacoes);
    when(operacoes.getIfAvailable()).thenReturn(mock(IOperacoesContaIntegracao.class));
    when(repositorio.comParcelasVencidas(any()))
        .thenThrow(new IllegalStateException("Falha técnica"))
        .thenReturn(List.of());
    executor.executar();
    executor.executar();
    verify(transacoes).rollback(any());
    verify(transacoes).commit(any());
    verify(repositorio, times(2)).comParcelasVencidas(LocalDate.of(2026, 12, 8));
    verify(scheduler, times(1))
        .scheduleWithFixedDelay(
            any(Runnable.class), eq(agora.plusSeconds(60)), eq(Duration.ofMinutes(1)));
    executor.stop();
    assertFalse(executor.isRunning());
    verify(tarefa).cancel(false);
    executor.executar();
    verifyNoMoreInteractions(repositorio);
  }
}
