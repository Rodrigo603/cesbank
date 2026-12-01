package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Encargos por atraso: multa de 2%, cobrada uma vez, mais juros de mora de 1% ao mês proporcionais aos
 * dias de atraso, sobre o valor que estava em aberto no vencimento (RN007).
 */
public final class EncargoMoratorio extends EncargoFinanceiro {
	public static final BigDecimal TAXA_MENSAL = new BigDecimal("1");
	public static final BigDecimal PERCENTUAL_MULTA = new BigDecimal("2");

	private static final BigDecimal CEM = new BigDecimal("100");

	@Override
	protected BigDecimal getTaxaMensal() {
		return TAXA_MENSAL;
	}

	@Override
	protected BigDecimal calcularParcelaFixa(BigDecimal base) {
		return base.multiply(PERCENTUAL_MULTA).divide(CEM, 10, RoundingMode.HALF_UP);
	}

	@Override
	protected String descrever(CicloFaturamento origem, long dias) {
		return "Multa de 2%% e juros de mora da fatura %s (%d %s de atraso)".formatted(origem.getDescricao(), dias,
				dias == 1 ? "dia" : "dias");
	}
}
