package br.com.cesbank.cesbank.infraestrutura.credito.contratoemprestimo;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.CobrancaParcelasServico;
import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.IOperacoesContaIntegracao;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi.IContratoEmprestimoRepositorio;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.SmartLifecycle;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Executor somente de F9; não registra infraestrutura global de agendamentos. */
@Component
public final class CobrancaParcelasExecutor implements SmartLifecycle {
  private static final Logger LOG = LoggerFactory.getLogger(CobrancaParcelasExecutor.class);
  private final IContratoEmprestimoRepositorio repositorio;
  private final ObjectProvider<IOperacoesContaIntegracao> operacoes;
  private final TransactionTemplate transacao;
  private final TaskScheduler scheduler;
  private final Clock relogio;
  private final AtomicBoolean executando = new AtomicBoolean();
  private volatile Optional<ScheduledFuture<?>> tarefa = Optional.empty();

  @Autowired
  public CobrancaParcelasExecutor(
      IContratoEmprestimoRepositorio repositorio,
      ObjectProvider<IOperacoesContaIntegracao> operacoes,
      PlatformTransactionManager transacoes) {
    this(repositorio, operacoes, transacoes, novoScheduler(), Clock.systemUTC());
  }

  CobrancaParcelasExecutor(
      IContratoEmprestimoRepositorio repositorio,
      ObjectProvider<IOperacoesContaIntegracao> operacoes,
      PlatformTransactionManager transacoes,
      TaskScheduler scheduler,
      Clock relogio) {
    this.repositorio = Objects.requireNonNull(repositorio);
    this.operacoes = Objects.requireNonNull(operacoes);
    this.transacao = new TransactionTemplate(Objects.requireNonNull(transacoes));
    this.scheduler = Objects.requireNonNull(scheduler);
    this.relogio = Objects.requireNonNull(relogio);
  }

  private static ThreadPoolTaskScheduler novoScheduler() {
    var s = new ThreadPoolTaskScheduler();
    s.setPoolSize(1);
    s.setThreadNamePrefix("cobranca-f9-");
    s.setDaemon(true);
    s.setWaitForTasksToCompleteOnShutdown(true);
    s.setAwaitTerminationSeconds(30);
    return s;
  }

  public synchronized void start() {
    if (isRunning()) return;
    if (scheduler instanceof ThreadPoolTaskScheduler proprio) proprio.initialize();
    tarefa =
        Optional.of(
            scheduler.scheduleWithFixedDelay(
                this::executar, relogio.instant().plusSeconds(60), Duration.ofMinutes(1)));
  }

  public synchronized void stop() {
    tarefa.ifPresent(t -> t.cancel(false));
    tarefa = Optional.empty();
    if (scheduler instanceof ThreadPoolTaskScheduler proprio) proprio.shutdown();
  }

  public boolean isRunning() {
    return tarefa.isPresent();
  }

  void executar() {
    if (!isRunning() || !executando.compareAndSet(false, true)) return;
    try {
      var financeiro = operacoes.getIfAvailable();
      if (financeiro == null) {
        LOG.warn("Cobrança F9 indisponível: provedor financeiro ausente");
        return;
      }
      transacao.executeWithoutResult(
          status ->
              new CobrancaParcelasServico(repositorio, financeiro).processar(relogio.instant()));
    } catch (RuntimeException e) {
      LOG.error("Falha na cobrança F9; nova tentativa no próximo ciclo", e);
    } finally {
      executando.set(false);
    }
  }
}
