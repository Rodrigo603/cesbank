package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.LocalDateTime;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record ConfirmacaoSegundoFator(String identificador, LocalDateTime confirmadaEm)
    implements IObjetoValor {
  public ConfirmacaoSegundoFator {
    Objects.requireNonNull(identificador);
    Objects.requireNonNull(confirmadaEm);
    Validate.notBlank(identificador, "Confirmação obrigatória");
  }
}
