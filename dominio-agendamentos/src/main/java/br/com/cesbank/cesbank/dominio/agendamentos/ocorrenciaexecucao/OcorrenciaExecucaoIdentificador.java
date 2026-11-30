package br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao;

import dev.sauloaraujo.d5.framework.dominio.IIdentificador;
import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorStringAbstrato;

public final class OcorrenciaExecucaoIdentificador extends ObjetoValorStringAbstrato
    implements IIdentificador {
  public OcorrenciaExecucaoIdentificador(String valor) {
    super(valor);
  }
}
