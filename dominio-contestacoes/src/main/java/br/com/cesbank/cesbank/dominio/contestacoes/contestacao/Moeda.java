package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.Objects;

/** Valor em reais para as mensagens ao cliente, como "R$ 1.234,56". */
public final class Moeda {
	private Moeda() {
	}

	public static String formatar(BigDecimal valor) {
		Objects.requireNonNull(valor);
		var formato = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.of("pt", "BR")));
		return "R$ " + formato.format(valor);
	}
}
