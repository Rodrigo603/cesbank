package br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente;

import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record Contato(String email, String telefone) {
  public Contato {
    email = Validate.notBlank(email, "E-mail obrigatório").trim();
    telefone = Validate.notBlank(telefone, "Telefone obrigatório").trim();
  }
}
