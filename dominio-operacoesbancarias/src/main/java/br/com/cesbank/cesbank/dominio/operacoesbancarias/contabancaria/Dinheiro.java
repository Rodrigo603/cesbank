package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.math.BigDecimal;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record Dinheiro(BigDecimal valor, String moeda) implements IObjetoValor {
  public static final String REAL = "BRL";
  public static final int DIGITOS_INTEIROS = 15;
  public static final int CASAS_DECIMAIS = 2;

  public Dinheiro {
    Objects.requireNonNull(valor);
    Objects.requireNonNull(moeda);
    Validate.isTrue(valor.signum() >= 0, "O valor monetário não pode ser negativo");
    Validate.isTrue(
        valor.stripTrailingZeros().scale() <= CASAS_DECIMAIS,
        "O valor monetário deve ter no máximo duas casas decimais");
    Validate.matchesPattern(moeda, "[A-Z]{3}", "Moeda inválida: %s", moeda);
    valor = valor.setScale(CASAS_DECIMAIS);
    Validate.isTrue(
        valor.precision() - valor.scale() <= DIGITOS_INTEIROS,
        "O valor monetário excede 15 dígitos inteiros");
  }

  public static Dinheiro reais(String valor) {
    Validate.notBlank(valor, "Valor monetário obrigatório");
    try {
      return new Dinheiro(new BigDecimal(valor.trim()), REAL);
    } catch (NumberFormatException erro) {
      throw new IllegalArgumentException("Valor monetário inválido: " + valor, erro);
    }
  }

  public static Dinheiro zero(String moeda) {
    return new Dinheiro(BigDecimal.ZERO, moeda);
  }

  public boolean isPositivo() {
    return valor.signum() > 0;
  }

  private void exigirMesmaMoeda(Dinheiro outro) {
    Objects.requireNonNull(outro);
    Validate.isTrue(moeda.equals(outro.moeda), "Moedas diferentes: %s e %s", moeda, outro.moeda);
  }

  public Dinheiro somar(Dinheiro outro) {
    exigirMesmaMoeda(outro);
    return new Dinheiro(valor.add(outro.valor), moeda);
  }

  public Dinheiro subtrair(Dinheiro outro) {
    exigirMesmaMoeda(outro);
    Validate.isTrue(valor.compareTo(outro.valor) >= 0, "O resultado seria negativo");
    return new Dinheiro(valor.subtract(outro.valor), moeda);
  }

  public boolean maiorQue(Dinheiro outro) {
    exigirMesmaMoeda(outro);
    return valor.compareTo(outro.valor) > 0;
  }

  public String formatado() {
    return valor.toPlainString();
  }
}
