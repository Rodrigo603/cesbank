package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record ResultadoConsultaChavePix(
    String nomeMascarado, String documentoMascarado, String instituicao, String tipoConta)
    implements IObjetoValor {
  public ResultadoConsultaChavePix {
    nomeMascarado = Validate.notBlank(nomeMascarado, "Nome mascarado obrigatório");
    documentoMascarado = Validate.notBlank(documentoMascarado, "Documento mascarado obrigatório");
    instituicao = Validate.notBlank(instituicao, "Instituição obrigatória");
    tipoConta = Validate.notBlank(tipoConta, "Tipo de conta obrigatório");
  }

  public static ResultadoConsultaChavePix mascarar(DadosChaveDict dados) {
    Objects.requireNonNull(dados);
    return new ResultadoConsultaChavePix(
        mascararNome(dados.nomeTitular()),
        mascararDocumento(dados.documentoTitular()),
        dados.instituicao(),
        dados.tipoConta());
  }

  private static String mascararNome(String nome) {
    var partes = Arrays.stream(nome.trim().split("\\s+"))
        .filter(parte -> !parte.isBlank())
        .toList();
    if (partes.isEmpty()) return "*";
    if (partes.size() == 1) return partes.getFirst();
    return partes.getFirst() + " " + String.join(" ", partes.subList(1, partes.size()).stream()
        .map(parte -> parte.substring(0, 1).toUpperCase(Locale.ROOT) + ".")
        .toList());
  }

  private static String mascararDocumento(String documento) {
    var texto = documento.trim();
    int caracteresVisiveis = Math.min(2, texto.length());
    return "*".repeat(texto.length() - caracteresVisiveis)
        + texto.substring(texto.length() - caracteresVisiveis);
  }
}