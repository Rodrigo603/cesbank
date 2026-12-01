package br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.Instant;
import java.util.Objects;

public record RegistroSituacao(SituacaoTransacao situacao, Instant instante)
    implements IObjetoValor {
  public RegistroSituacao {
    Objects.requireNonNull(situacao);
    Objects.requireNonNull(instante);
  }
}
