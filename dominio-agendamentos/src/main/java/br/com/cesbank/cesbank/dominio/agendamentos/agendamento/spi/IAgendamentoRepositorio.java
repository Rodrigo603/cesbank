package br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface IAgendamentoRepositorio
    extends IAgregadoRepositorio<AgendamentoIdentificador, Agendamento> {
  boolean existePorRequisicao(String requisicao);

  Agendamento buscarPorRequisicao(String requisicao);

  void bloquear(AgendamentoIdentificador identificador);
}
