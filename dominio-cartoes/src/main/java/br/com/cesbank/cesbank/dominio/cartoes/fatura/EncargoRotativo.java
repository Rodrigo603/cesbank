package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import java.math.BigDecimal;

/** Encargos do rotativo: 12% ao mês sobre o saldo remanescente, do vencimento ao fechamento seguinte (RN006). */
public final class EncargoRotativo extends EncargoFinanceiro {
	public static final BigDecimal TAXA_MENSAL = new BigDecimal("12");

	@Override
	protected BigDecimal getTaxaMensal() {
		return TAXA_MENSAL;
	}

	@Override
	protected String descrever(CicloFaturamento origem, long dias) {
		return "Encargos do rotativo da fatura %s (12%% ao mês por %d dias)".formatted(origem.getDescricao(), dias);
	}
}
