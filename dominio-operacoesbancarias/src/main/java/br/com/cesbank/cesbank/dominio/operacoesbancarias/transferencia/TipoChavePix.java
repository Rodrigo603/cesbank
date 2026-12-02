package br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia;

import java.util.Locale;
import org.apache.commons.lang3.Validate;

public enum TipoChavePix {
  CPF("[0-9]{11}"),
  CNPJ("[A-Za-z0-9]{14}"),
  PHONE("\\+[1-9][0-9]{1,14}"),
  EMAIL("[a-z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-z0-9-]+(\\.[a-z0-9-]+)+"),
  EVP("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

  public static final int TAMANHO_MAXIMO = 77;
  private final String formato;

  TipoChavePix(String formato) {
    this.formato = formato;
  }

  public String normalizar(String chave) {
    var valor = Validate.notBlank(chave, "Chave Pix obrigatória").trim();
    if (this == EMAIL) valor = valor.toLowerCase(Locale.ROOT);
    Validate.isTrue(
        valor.length() <= TAMANHO_MAXIMO && valor.matches(formato),
        "ChaveInvalida: a chave não atende ao formato do tipo %s",
        name());
    return valor;
  }
}
