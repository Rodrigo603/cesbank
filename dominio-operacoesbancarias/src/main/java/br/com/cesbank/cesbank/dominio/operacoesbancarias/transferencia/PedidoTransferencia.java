package br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record PedidoTransferencia(
    IdRequisicao idRequisicao,
    ContaBancariaIdentificador contaOrigem,
    DestinoTransferencia destino,
    Dinheiro valor,
    boolean confirmado)
    implements IObjetoValor {
  public PedidoTransferencia {
    Objects.requireNonNull(idRequisicao);
    Objects.requireNonNull(contaOrigem);
    Objects.requireNonNull(destino);
    Objects.requireNonNull(valor);
    Validate.isTrue(valor.isPositivo(), "O valor da transferência deve ser maior que zero");
  }
}
