package br.com.cesbank.cesbank.dominio.agendamentos.agendamento;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

/** Somente comandos de negócio podem mudar agendamentos; CRUD genérico preserva o histórico. */
public final class AgendamentoAutorizacoes extends AgregadoAutorizacoes<Agendamento> {
  private final boolean programar;
  private final boolean alterarOcorrencia;
  private final boolean cancelarOcorrencia;
  private final boolean encerrar;

  public AgendamentoAutorizacoes(boolean permitido) {
    super(false, permitido, false, false);
    programar = permitido;
    alterarOcorrencia = permitido;
    cancelarOcorrencia = permitido;
    encerrar = permitido;
  }

  public boolean getProgramar() {
    return programar;
  }

  public boolean getAlterarOcorrencia() {
    return alterarOcorrencia;
  }

  public boolean getCancelarOcorrencia() {
    return cancelarOcorrencia;
  }

  public boolean getEncerrar() {
    return encerrar;
  }
}
