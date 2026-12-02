package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.Instant;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record DesafioConfirmacao(String identificador, Instant expiraEm) implements IObjetoValor {
  public DesafioConfirmacao {
    identificador = Validate.notBlank(identificador, "Identificador do desafio obrigatório");
    Objects.requireNonNull(expiraEm);
  }
}