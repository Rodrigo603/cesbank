package br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi;

/** Operações bancárias verifica conta ativa e titularidade; não consulta saldo nesta operação. */
public interface IContaAgendamentoConsulta {
  void validarContaPropriaAtiva(String cliente, String conta);
}
