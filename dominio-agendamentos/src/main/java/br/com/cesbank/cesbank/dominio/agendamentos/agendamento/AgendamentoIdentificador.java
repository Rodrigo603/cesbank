package br.com.cesbank.cesbank.dominio.agendamentos.agendamento;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorStringAbstrato;

public final class AgendamentoIdentificador extends ObjetoValorStringAbstrato
    implements IIdentificador {
  public AgendamentoIdentificador(String valor) {
    super(valor);
  }
}
