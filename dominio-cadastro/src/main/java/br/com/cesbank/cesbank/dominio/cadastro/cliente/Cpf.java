package br.com.cesbank.cesbank.dominio.cadastro.cliente;

import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorRegexAbstrato;
import org.apache.commons.lang3.Validate;

public final class Cpf extends ObjetoValorRegexAbstrato {
  public static final int TAMANHO = 11;

  public Cpf(String valor) {
    super(valor, "[0-9]{11}", "CPF inválido: %s");
    Validate.isTrue(valor.chars().distinct().count() > 1, "CPF com dígitos repetidos");
    for (int n = 9; n <= 10; n++) {
      int soma = 0;
      for (int i = 0; i < n; i++) soma += (valor.charAt(i) - '0') * (n + 1 - i);
      int digito = 11 - soma % 11;
      if (digito >= 10) digito = 0;
      Validate.isTrue(digito == valor.charAt(n) - '0', "CPF com dígito verificador inválido");
    }
  }
}
