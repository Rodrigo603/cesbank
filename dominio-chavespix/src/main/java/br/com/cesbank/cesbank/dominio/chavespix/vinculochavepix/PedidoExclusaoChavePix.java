package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record PedidoExclusaoChavePix(String requestId, MotivoOperacaoChavePix motivo)
    implements IObjetoValor {
  public PedidoExclusaoChavePix {
    var identificador = UUID.fromString(Objects.requireNonNull(requestId));
    Validate.isTrue(identificador.version() == 4, "requestId deve ser UUID v4");
    requestId = identificador.toString();
    Objects.requireNonNull(motivo);
  }
}