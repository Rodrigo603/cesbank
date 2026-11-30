package br.com.cesbank.cesbank.dominio.credito.contratoemprestimo;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.Instant;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record HistoricoContrato(SituacaoContrato situacao, String motivo, Instant instante)
    implements IObjetoValor {
  public HistoricoContrato {
    Objects.requireNonNull(situacao);
    Objects.requireNonNull(instante);
    motivo = Validate.notBlank(motivo, "Motivo obrigatório");
  }
}
