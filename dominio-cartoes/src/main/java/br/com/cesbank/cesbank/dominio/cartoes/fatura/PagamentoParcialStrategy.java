package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/** Paga o valor escolhido pelo cliente, entre o mínimo e o total. */
public final class PagamentoParcialStrategy implements IFormaPagamentoStrategy {
	public static final String VALOR_NAO_INFORMADO = "Informe o valor do pagamento parcial";

	@Override
	public BigDecimal calcularValor(Fatura fatura, Optional<BigDecimal> valorInformado) {
		Objects.requireNonNull(fatura);
		return valorInformado.orElseThrow(() -> new IllegalArgumentException(VALOR_NAO_INFORMADO));
	}
}
