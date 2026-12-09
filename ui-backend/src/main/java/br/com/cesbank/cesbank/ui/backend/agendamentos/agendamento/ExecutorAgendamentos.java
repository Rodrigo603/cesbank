package br.com.cesbank.cesbank.ui.backend.agendamentos.agendamento;

import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.*;
import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi.*;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.spi.*;
import java.time.*;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.support.TransactionTemplate;

/** Executor exclusivo F004, sem @EnableScheduling nem alteração da cobrança F009. */
public final class ExecutorAgendamentos {
  private static final Logger LOG = LoggerFactory.getLogger(ExecutorAgendamentos.class);
  private final TransactionTemplate transacoes;
  private final IAgendamentoRepositorio series;
  private final IOcorrenciaExecucaoRepositorio ocorrencias;
  private final ObjectProvider<IExecucaoPagamento> pagamentos;
  private final ObjectProvider<IAvisoAgendamento> avisos;
  private final PoliticaTentativas politica;

  public ExecutorAgendamentos(
      TransactionTemplate transacoes,
      IAgendamentoRepositorio series,
      IOcorrenciaExecucaoRepositorio ocorrencias,
      ObjectProvider<IExecucaoPagamento> pagamentos,
      ObjectProvider<IAvisoAgendamento> avisos,
      PoliticaTentativas politica) {
    this.transacoes = Objects.requireNonNull(transacoes);
    this.series = Objects.requireNonNull(series);
    this.ocorrencias = Objects.requireNonNull(ocorrencias);
    this.pagamentos = Objects.requireNonNull(pagamentos);
    this.avisos = Objects.requireNonNull(avisos);
    this.politica = Objects.requireNonNull(politica);
  }

  public void varrer() {
    try {
      var financeiro = pagamentos.getIfAvailable();
      var notificacao = avisos.getIfAvailable();
      if (notificacao == null) return;
      var servico =
          new ProcessamentoAgendamentoServico(
              series, ocorrencias, Optional.ofNullable(financeiro), notificacao, politica);
      var ids =
          transacoes.execute(
              s ->
                  financeiro == null
                      ? ocorrencias.avisosPendentes(Instant.now(), 100)
                      : ocorrencias.trabalhos(Instant.now(), 100));
      for (var id : Objects.requireNonNull(ids)) {
        try {
          transacoes.executeWithoutResult(s -> servico.processar(id, Instant.now()));
        } catch (ProcessamentoAgendamentoServico.FalhaPagamentoExcecao erro) {
          if (erro.getCause() instanceof br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DebitoConjuntoPendenteExcecao) {
            LOG.info("F004: ocorrência {} aguarda os aceites dos cotitulares, sem consumir tentativa técnica", id);
            continue;
          }
          try {
            transacoes.executeWithoutResult(s -> servico.registrarFalhaTecnica(id, Instant.now()));
          } catch (RuntimeException falha) {
            LOG.warn(
                "F004: tentativa técnica de {} não registrada ({})",
                id,
                falha.getClass().getSimpleName());
          }
        } catch (RuntimeException erro) {
          LOG.warn(
              "F004: ocorrência {} permanece pendente de processamento ({})",
              id,
              erro.getClass().getSimpleName());
        }
      }
    } catch (RuntimeException erro) {
      LOG.warn("F004: varredura indisponível ({})", erro.getClass().getSimpleName());
    }
  }
}
