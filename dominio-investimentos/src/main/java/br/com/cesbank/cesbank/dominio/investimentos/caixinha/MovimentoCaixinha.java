package br.com.cesbank.cesbank.dominio.investimentos.caixinha;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.Instant;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record MovimentoCaixinha(TipoMovimentoCaixinha tipo, Dinheiro valor, Instant instante)
    implements IObjetoValor {
  public MovimentoCaixinha {
    Objects.requireNonNull(tipo);
    Validate.isTrue(Objects.requireNonNull(valor).isPositivo(), "O valor deve ser maior que zero");
    Objects.requireNonNull(instante);
  }
}
