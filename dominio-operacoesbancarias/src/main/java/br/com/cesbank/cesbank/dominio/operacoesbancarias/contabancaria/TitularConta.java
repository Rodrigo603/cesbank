package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria;

import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record TitularConta(String cliente, Titular titular)
    implements dev.sauloaraujo.d5.framework.dominio.IObjetoValor {
  public TitularConta {
    Validate.notBlank(cliente, "Cliente obrigatório");
    Objects.requireNonNull(titular);
  }
}
