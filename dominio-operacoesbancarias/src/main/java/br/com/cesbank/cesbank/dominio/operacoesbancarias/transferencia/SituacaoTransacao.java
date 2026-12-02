package br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia;

import java.util.Objects;

public enum SituacaoTransacao {
  EM_PROCESSAMENTO,
  EFETIVADA,
  REJEITADA,
  DEVOLVIDA;

  public boolean podeEvoluirPara(SituacaoTransacao destino) {
    Objects.requireNonNull(destino);
    return switch (this) {
      case EM_PROCESSAMENTO -> destino == EFETIVADA || destino == REJEITADA;
      case EFETIVADA -> destino == DEVOLVIDA;
      case REJEITADA, DEVOLVIDA -> false;
    };
  }
}
