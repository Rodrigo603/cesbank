package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record ClienteLimites(String identificador) implements IObjetoValor {
  public ClienteLimites {
    Objects.requireNonNull(identificador);
    Validate.notBlank(identificador, "Cliente obrigatório");
  }
}
