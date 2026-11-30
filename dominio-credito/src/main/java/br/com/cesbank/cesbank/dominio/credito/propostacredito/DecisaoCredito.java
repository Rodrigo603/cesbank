package br.com.cesbank.cesbank.dominio.credito.propostacredito;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record DecisaoCredito(String resultado, String motivo, Instant instante)
    implements IObjetoValor {
  public DecisaoCredito {
    Validate.isTrue(
        Set.of("APROVADO", "REDUZIDO", "RECUSADO").contains(Objects.requireNonNull(resultado)),
        "Decisão inválida");
    motivo = Validate.notBlank(motivo, "Motivo obrigatório");
    Objects.requireNonNull(instante);
  }
}
