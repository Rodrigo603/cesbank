package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record Titular(String nome, String documento) implements IObjetoValor {
  public static final int TAMANHO_NOME = 200;
  public static final int TAMANHO_DOCUMENTO = 14;
  private static final Set<String> PARTICULAS = Set.of("de", "da", "do", "das", "dos", "e");

  public Titular {
    nome = Validate.notBlank(nome, "Nome do titular obrigatório").trim().replaceAll("\\s+", " ");
    Validate.isTrue(nome.length() <= TAMANHO_NOME, "Nome do titular excede 200 caracteres");
    Objects.requireNonNull(documento);
    Validate.isTrue(
        documento.matches("[0-9]{11}") || documento.matches("[A-Za-z0-9]{14}"),
        "Documento do titular deve ser CPF (11 dígitos) ou CNPJ (14 caracteres)");
  }

  public String nomeAbreviado() {
    var partes = nome.split(" ");
    var resultado = new StringJoiner(" ");
    resultado.add(partes[0]);
    for (int i = 1; i < partes.length; i++) {
      var parte = partes[i];
      var minuscula = parte.toLowerCase(Locale.ROOT);
      resultado.add(
          PARTICULAS.contains(minuscula)
              ? minuscula
              : parte.substring(0, 1).toUpperCase(Locale.ROOT) + ".");
    }
    return resultado.toString();
  }

  public String documentoMascarado() {
    return documento.length() == 11
        ? "***" + documento.substring(3, 9) + "**"
        : "***" + documento.substring(3, 11) + "***";
  }
}
