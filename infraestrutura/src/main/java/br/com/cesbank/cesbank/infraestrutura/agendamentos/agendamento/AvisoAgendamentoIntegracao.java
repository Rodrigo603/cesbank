package br.com.cesbank.cesbank.infraestrutura.agendamentos.agendamento;

import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi.IAvisoAgendamento;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi.IAgendamentoRepositorio;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.spi.IOcorrenciaExecucaoRepositorio;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.INotificadorCliente;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.*;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Usa a confirmação da própria ocorrência para deduplicar, sem criar outra tabela. */
public final class AvisoAgendamentoIntegracao implements IAvisoAgendamento {
  private final IAgendamentoRepositorio series;
  private final IOcorrenciaExecucaoRepositorio ocorrencias;
  private final INotificadorCliente notificador;

  public AvisoAgendamentoIntegracao(
      IAgendamentoRepositorio series,
      IOcorrenciaExecucaoRepositorio ocorrencias,
      INotificadorCliente notificador) {
    this.series = Objects.requireNonNull(series);
    this.ocorrencias = Objects.requireNonNull(ocorrencias);
    this.notificador = Objects.requireNonNull(notificador);
  }

  @Override
  public void notificarFalha(String cliente, String referencia, String motivo) {
    Validate.notBlank(cliente, "Cliente obrigatório");
    Validate.notBlank(motivo, "Motivo obrigatório");
    Validate.isTrue(
        Objects.requireNonNull(referencia).startsWith("aviso:"), "Referência de aviso inválida");
    Validate.validState(
        TransactionSynchronizationManager.isActualTransactionActive(),
        "Aviso exige transação do chamador");
    var previa = ocorrencias.buscarPorReferencia(referencia.substring(6));
    var id = previa.getIdentificador().orElseThrow();
    series.bloquear(previa.getAgendamento());
    ocorrencias.bloquear(id);
    var o = ocorrencias.buscarPorIdentificador(id);
    if (!series.buscarPorIdentificador(o.getAgendamento()).getCliente().equals(cliente))
      throw new NoSuchElementException("Ocorrência inexistente");
    if (o.isAvisoConfirmado()) return;
    Validate.validState(o.avisoPendente(), "Ocorrência não tem aviso pendente");
    notificador.notificar(
        cliente,
        StringUtils.abbreviate("Agendamento não executado: " + motivo, 300),
        LocalDateTime.now(
            br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.OcorrenciaExecucao
                .FUSO));
    o.confirmarAviso();
    ocorrencias.alterar(o);
  }
}
