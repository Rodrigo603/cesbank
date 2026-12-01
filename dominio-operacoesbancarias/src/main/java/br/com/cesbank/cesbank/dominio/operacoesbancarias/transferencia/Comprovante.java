package br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.Instant;
import java.util.Objects;

public record Comprovante(
    IdentificadorPontaAPonta identificador,
    Instant dataHora,
    Dinheiro valor,
    FormaDestino forma,
    ParteComprovante pagador,
    ParteComprovante recebedor)
    implements IObjetoValor {
  public Comprovante {
    Objects.requireNonNull(identificador);
    Objects.requireNonNull(dataHora);
    Objects.requireNonNull(valor);
    Objects.requireNonNull(forma);
    Objects.requireNonNull(pagador);
    Objects.requireNonNull(recebedor);
  }
}
