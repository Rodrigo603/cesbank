package br.com.cesbank.cesbank.dominio.investimentos.aplicacao;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record PedidoResgate(Optional<Dinheiro> valor, Optional<Long> quantidade)
    implements IObjetoValor {
  public PedidoResgate {
    Objects.requireNonNull(valor);
    Objects.requireNonNull(quantidade);
    Validate.isTrue(
        valor.isEmpty() || quantidade.isEmpty(), "Informe o valor ou a quantidade, não ambos");
    valor.ifPresent(v -> Validate.isTrue(v.isPositivo(), "O valor do resgate deve ser maior que zero"));
    quantidade.ifPresent(q -> Validate.isTrue(q > 0, "A quantidade deve ser maior que zero"));
  }

  public static PedidoResgate total() {
    return new PedidoResgate(Optional.empty(), Optional.empty());
  }
}
