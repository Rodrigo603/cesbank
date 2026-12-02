package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record DadosChaveDict(
    String nomeTitular,
    String documentoTitular,
    String instituicao,
    String tipoConta,
    String numeroConta)
    implements IObjetoValor {
  public DadosChaveDict {
    nomeTitular = Validate.notBlank(nomeTitular, "Nome do titular obrigatório");
    documentoTitular = Validate.notBlank(documentoTitular, "Documento obrigatório");
    instituicao = Validate.notBlank(instituicao, "Instituição obrigatória");
    tipoConta = Validate.notBlank(tipoConta, "Tipo de conta obrigatório");
    numeroConta = Validate.notBlank(numeroConta, "Conta obrigatória");
  }
}