package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/** Paga o que falta para alcançar o valor mínimo da fatura. */
public final class PagamentoMinimoStrategy implements IFormaPagamentoStrategy {
	public static final String MINIMO_JA_PAGO = "O valor mínimo desta fatura já foi pago";

	@Override
	public BigDecimal calcularValor(Fatura fatura, Optional<BigDecimal> valorInformado) {
		var minimo = Objects.requireNonNull(fatura).getMinimoAPagar();
		if (minimo.signum() == 0) {
			throw new IllegalStateException(MINIMO_JA_PAGO);
		}
		return minimo;
	}
}
