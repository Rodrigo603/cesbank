package br.com.cesbank.cesbank.dominio.investimentos.aplicacao;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.LocalDate;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record RegistroResgate(
    LocalDate data,
    Dinheiro valorBruto,
    Dinheiro impostoRenda,
    Dinheiro iof,
    Dinheiro custos,
    Dinheiro valorLiquido,
    long quantidade)
    implements IObjetoValor {
  public RegistroResgate {
    Objects.requireNonNull(data);
    Objects.requireNonNull(valorBruto);
    Objects.requireNonNull(impostoRenda);
    Objects.requireNonNull(iof);
    Objects.requireNonNull(custos);
    Objects.requireNonNull(valorLiquido);
    Validate.isTrue(quantidade >= 0, "Quantidade negativa");
  }

  public static RegistroResgate de(SimulacaoResgate s) {
    Objects.requireNonNull(s);
    return new RegistroResgate(
        s.data(), s.valorBruto(), s.impostoRenda(), s.iof(), s.custos(), s.valorLiquido(), s.quantidade());
  }
}
