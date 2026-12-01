package br.com.cesbank.cesbank.dominio.investimentos.aplicacao;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record SimulacaoResgate(
    LocalDate data,
    Dinheiro valorBruto,
    Dinheiro principal,
    BigDecimal resultado,
    Dinheiro impostoRenda,
    Dinheiro iof,
    Dinheiro custos,
    Dinheiro valorLiquido,
    long diasDecorridos,
    BigDecimal aliquotaIr,
    BigDecimal aliquotaIof,
    long quantidade)
    implements IObjetoValor {
  public SimulacaoResgate {
    Objects.requireNonNull(data);
    Objects.requireNonNull(valorBruto);
    Objects.requireNonNull(principal);
    Objects.requireNonNull(resultado);
    Objects.requireNonNull(impostoRenda);
    Objects.requireNonNull(iof);
    Objects.requireNonNull(custos);
    Objects.requireNonNull(valorLiquido);
    Objects.requireNonNull(aliquotaIr);
    Objects.requireNonNull(aliquotaIof);
    Validate.isTrue(diasDecorridos >= 0, "Prazo negativo");
    Validate.isTrue(quantidade >= 0, "Quantidade negativa");
    Validate.isTrue(valorLiquido.isPositivo(), "O valor líquido do resgate deve ser positivo");
  }
}
