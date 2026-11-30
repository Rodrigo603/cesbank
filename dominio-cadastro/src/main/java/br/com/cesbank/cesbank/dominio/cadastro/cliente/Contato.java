package br.com.cesbank.cesbank.dominio.cadastro.cliente;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record Contato(String categoria, String tipo, String ddd, String valor, boolean principal)
    implements IObjetoValor {
  public Contato {
    Objects.requireNonNull(categoria);
    Objects.requireNonNull(tipo);
    Objects.requireNonNull(ddd);
    valor = Validate.notBlank(valor, "Contato obrigatório");
    Validate.isTrue(Set.of("EMAIL", "TELEFONE").contains(categoria), "Categoria inválida");
    if (categoria.equals("EMAIL")) {
      valor = valor.toLowerCase(Locale.ROOT);
      Validate.isTrue(valor.length() <= 77, "E-mail excede 77 caracteres");
      Validate.matchesPattern(
          valor, "[a-z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-z0-9-]+([.][a-z0-9-]+)+", "E-mail inválido");
      Validate.isTrue(tipo.equals("EMAIL") && ddd.isEmpty(), "Tipo de e-mail inválido");
    } else {
      Validate.isTrue(Set.of("FIXO", "MOVEL", "OUTRO").contains(tipo), "Tipo de telefone inválido");
      Validate.matchesPattern(ddd, "[0-9]{2,3}", "DDD inválido");
      Validate.matchesPattern(valor, "[0-9]{8,9}", "Telefone inválido");
    }
  }
}
