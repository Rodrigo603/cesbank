package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.Objects;

public record TetosLimites(
    Dinheiro diario, Dinheiro porTransacao, Dinheiro noturno, Dinheiro saque)
    implements IObjetoValor {
  public TetosLimites {
    Objects.requireNonNull(diario);
    Objects.requireNonNull(porTransacao);
    Objects.requireNonNull(noturno);
    Objects.requireNonNull(saque);
  }
}
