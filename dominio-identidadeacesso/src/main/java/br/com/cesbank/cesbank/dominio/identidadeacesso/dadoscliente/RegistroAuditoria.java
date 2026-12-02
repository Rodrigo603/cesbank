package br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente;

import java.time.Instant;
import java.util.Objects;

public record RegistroAuditoria(String tipo, String canal, String detalhe, Instant instante) {
  public RegistroAuditoria {
    Objects.requireNonNull(tipo); Objects.requireNonNull(canal);
    Objects.requireNonNull(detalhe); Objects.requireNonNull(instante);
  }
}
