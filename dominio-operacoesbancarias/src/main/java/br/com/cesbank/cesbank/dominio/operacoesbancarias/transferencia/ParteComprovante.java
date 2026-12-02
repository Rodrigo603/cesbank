package br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record ParteComprovante(
    String nome,
    String documento,
    String instituicao,
    String agencia,
    String conta,
    TipoConta tipoConta)
    implements IObjetoValor {
  public ParteComprovante {
    Validate.notBlank(nome);
    Validate.notBlank(documento);
    Validate.notBlank(instituicao);
    Validate.notBlank(agencia);
    Validate.notBlank(conta);
    Objects.requireNonNull(tipoConta);
  }

  public static ParteComprovante de(ContaBancaria conta) {
    Objects.requireNonNull(conta);
    var dados = conta.getDadosBancarios();
    return new ParteComprovante(
        conta.getTitular().nome(),
        conta.getTitular().documentoMascarado(),
        dados.instituicao(),
        dados.agencia(),
        dados.numeroMascarado(),
        conta.getTipoConta());
  }
}
