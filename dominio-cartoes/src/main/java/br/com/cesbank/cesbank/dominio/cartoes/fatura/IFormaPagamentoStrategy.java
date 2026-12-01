package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Strategy da forma de pagamento da fatura (F011, RN005): cada forma calcula de um jeito o valor a pagar.
 * Os limites (mínimo e valor devido) são conferidos pela fatura, iguais para todas as formas.
 */
public interface IFormaPagamentoStrategy {
	BigDecimal calcularValor(Fatura fatura, Optional<BigDecimal> valorInformado);
}
