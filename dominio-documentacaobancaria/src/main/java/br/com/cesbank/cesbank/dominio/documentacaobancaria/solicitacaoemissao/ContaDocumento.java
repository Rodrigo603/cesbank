package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import org.apache.commons.lang3.Validate;

/** Retrato de exibição da conta própria, sem replicar a entidade de operações bancárias. */
public record ContaDocumento(String identificador, String agencia, String numero, String titular)
    implements IObjetoValor {
  public ContaDocumento {
    Validate.notBlank(identificador, "Conta obrigatória");
    Validate.notBlank(agencia, "Agência obrigatória");
    Validate.notBlank(numero, "Número obrigatório");
    Validate.notBlank(titular, "Titular obrigatório");
  }
}
