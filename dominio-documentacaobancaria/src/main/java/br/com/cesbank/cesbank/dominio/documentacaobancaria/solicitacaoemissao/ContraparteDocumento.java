package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import org.apache.commons.lang3.Validate;

public record ContraparteDocumento(String nome, String documento, String conta)
    implements IObjetoValor {
  public ContraparteDocumento {
    Validate.notBlank(nome, "Nome obrigatório");
    Validate.notBlank(documento, "Documento obrigatório");
    Validate.notBlank(conta, "Conta da contraparte obrigatória");
  }

  public ContraparteDocumento mascarada() {
    return new ContraparteDocumento(
        nome,
        documento.length() <= 2 ? "**" : "***" + documento.substring(documento.length() - 2),
        conta.length() <= 4 ? "***" : "..." + conta.substring(conta.length() - 4));
  }
}
