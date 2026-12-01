package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;

import org.apache.commons.lang3.Validate;

import dev.sauloaraujo.d5.framework.dominio.impl.ObjetoValorRegexAbstrato;

/**
 * Ciclo de faturamento, identificado pelo mês de fechamento (AAAA-MM). Fecha no dia 25 desse mês e
 * vence no dia 10 do mês seguinte (F011, RN001).
 */
public final class CicloFaturamento extends ObjetoValorRegexAbstrato {
	public static final int TAMANHO = 7;
	public static final int DIA_FECHAMENTO = 25;
	public static final int DIA_VENCIMENTO = 10;
	private static final String FORMATO = "\\d{4}-(0[1-9]|1[0-2])";
	private static final String MENSAGEM = "Ciclo de faturamento inválido: %s";
	private static final List<String> MESES = List.of("jan", "fev", "mar", "abr", "mai", "jun", "jul", "ago", "set",
			"out", "nov", "dez");

	public CicloFaturamento(String valor) {
		super(valor, FORMATO, MENSAGEM);
	}

	public static CicloFaturamento de(YearMonth mesFechamento) {
		Objects.requireNonNull(mesFechamento);
		return new CicloFaturamento(mesFechamento.toString());
	}

	/** Compras até o dia do fechamento, inclusive, ficam no ciclo do mês; depois dele, no seguinte. */
	public static CicloFaturamento daData(LocalDate data) {
		Objects.requireNonNull(data);
		var mes = YearMonth.from(data);
		return de(data.getDayOfMonth() > DIA_FECHAMENTO ? mes.plusMonths(1) : mes);
	}

	public YearMonth getMesFechamento() {
		return YearMonth.parse(toString());
	}

	public LocalDate getDataFechamento() {
		return getMesFechamento().atDay(DIA_FECHAMENTO);
	}

	public LocalDate getDataVencimento() {
		return getMesFechamento().plusMonths(1).atDay(DIA_VENCIMENTO);
	}

	public boolean isAntesDe(CicloFaturamento outro) {
		Objects.requireNonNull(outro);
		return getMesFechamento().isBefore(outro.getMesFechamento());
	}

	/** Mês e ano abreviados, como "nov/2026". */
	public String getDescricao() {
		var mes = getMesFechamento();
		return MESES.get(mes.getMonthValue() - 1) + "/" + mes.getYear();
	}

	public CicloFaturamento anterior() {
		return de(getMesFechamento().minusMonths(1));
	}

	public CicloFaturamento proximo() {
		return avancar(1);
	}

	public CicloFaturamento avancar(int meses) {
		Validate.isTrue(meses >= 0, "O número de meses não pode ser negativo");
		return de(getMesFechamento().plusMonths(meses));
	}
}
