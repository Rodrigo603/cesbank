package br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record PreviaTransferencia(
    String nomeRecebedor,
    String documentoRecebedor,
    String instituicao,
    TipoConta tipoConta,
    FormaDestino forma)
    implements IObjetoValor {
  public PreviaTransferencia {
    Validate.notBlank(nomeRecebedor);
    Validate.notBlank(documentoRecebedor);
    Validate.notBlank(instituicao);
    Objects.requireNonNull(tipoConta);
    Objects.requireNonNull(forma);
  }

  public static PreviaTransferencia de(ContaBancaria recebedor, FormaDestino forma) {
    Objects.requireNonNull(recebedor);
    return new PreviaTransferencia(
        recebedor.getTitular().nomeAbreviado(),
        recebedor.getTitular().documentoMascarado(),
        recebedor.getDadosBancarios().instituicao(),
        recebedor.getTipoConta(),
        forma);
  }
}
