package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/** Paga tudo o que a fatura ainda deve. */
public final class PagamentoTotalStrategy implements IFormaPagamentoStrategy {
	@Override
	public BigDecimal calcularValor(Fatura fatura, Optional<BigDecimal> valorInformado) {
		return Objects.requireNonNull(fatura).getValorAPagar();
	}
}
