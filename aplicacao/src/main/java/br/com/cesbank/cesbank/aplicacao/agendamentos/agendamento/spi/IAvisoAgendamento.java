package br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi;

/**
 * Confirma aceitação durável do aviso; deduplica por referencia. Lançar exceção para reenvio
 * posterior.
 */
public interface IAvisoAgendamento {
  void notificarFalha(String cliente, String referencia, String motivo);
}
