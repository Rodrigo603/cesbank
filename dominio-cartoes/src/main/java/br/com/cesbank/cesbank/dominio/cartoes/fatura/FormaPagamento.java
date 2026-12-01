package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/** Formas de pagamento da fatura, cada uma com a sua estratégia de cálculo do valor (F011, RN005). */
public enum FormaPagamento {
	TOTAL(new PagamentoTotalStrategy()), MINIMO(new PagamentoMinimoStrategy()), PARCIAL(new PagamentoParcialStrategy());

	private final IFormaPagamentoStrategy estrategia;

	FormaPagamento(IFormaPagamentoStrategy estrategia) {
		this.estrategia = Objects.requireNonNull(estrategia);
	}

	public BigDecimal calcularValor(Fatura fatura, Optional<BigDecimal> valorInformado) {
		return estrategia.calcularValor(fatura, valorInformado);
	}
}
