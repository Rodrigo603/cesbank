package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record TitularContaChavePix(
    String cliente,
    String conta,
    TipoPessoa tipoPessoa,
    String documento,
    String nome,
    boolean ativa,
    boolean aberturaConcluida,
    boolean identificacaoValidada)
    implements IObjetoValor {
  public TitularContaChavePix {
    cliente = Validate.notBlank(cliente, "Cliente obrigatório");
    conta = Validate.notBlank(conta, "Conta obrigatória");
    Objects.requireNonNull(tipoPessoa);
    documento = Validate.notBlank(documento, "Documento obrigatório");
    nome = Validate.notBlank(nome, "Nome do titular obrigatório");
  }

  public void validarElegibilidade() {
    Validate.isTrue(ativa, "Conta inativa");
    Validate.isTrue(aberturaConcluida, "Abertura da conta não concluída");
    Validate.isTrue(identificacaoValidada, "Identificação da conta não validada");
  }
}