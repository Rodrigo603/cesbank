package br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi;

/** Identidade/acesso fornece o identificador do cliente da sessão; nunca do corpo HTTP. */
public interface IClienteAgendamentoConsulta {
  String clienteAutenticado();
}
