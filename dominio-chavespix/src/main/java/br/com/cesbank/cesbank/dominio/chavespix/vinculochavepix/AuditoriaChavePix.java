package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.apache.commons.lang3.Validate;

public record AuditoriaChavePix(
    TipoOperacaoChavePix operacao,
    MotivoOperacaoChavePix motivo,
    String requestId,
    Instant instante)
    implements IObjetoValor {
  public AuditoriaChavePix {
    Objects.requireNonNull(operacao);
    Objects.requireNonNull(motivo);
    requestId = UUID.fromString(Objects.requireNonNull(requestId)).toString();
    Validate.isTrue(UUID.fromString(requestId).version() == 4, "requestId deve ser UUID v4");
    Objects.requireNonNull(instante);
  }
}