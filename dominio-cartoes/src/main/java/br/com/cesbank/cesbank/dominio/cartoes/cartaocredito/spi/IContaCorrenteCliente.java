package br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Conta corrente do cliente (F002), de onde saem o pagamento da fatura e a antecipação de parcelas (F011,
 * RN008 e RN010). A mesma referência nunca é debitada duas vezes.
 */
public interface IContaCorrenteCliente {
	String SEM_CONTA = "Você não tem conta ativa no Cesbank para debitar este valor";
	String SALDO_INSUFICIENTE_MODELO = "Saldo insuficiente na conta para debitar %s";

	/** Debita o valor e diz se deu certo; sem conta ou sem saldo, nada muda. */
	ResultadoDebito debitar(String cliente, BigDecimal valor, String referencia, String descricao);

	/** Debita ou recusa a operação com o motivo, antes de qualquer mudança no cartão. */
	default void exigirDebito(String cliente, BigDecimal valor, String referencia, String descricao) {
		switch (debitar(cliente, valor, referencia, descricao)) {
		case DEBITADO -> {
		}
		case SEM_CONTA -> throw new IllegalStateException(SEM_CONTA);
		case SALDO_INSUFICIENTE -> {
			var formato = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.of("pt", "BR")));
			throw new IllegalStateException(SALDO_INSUFICIENTE_MODELO.formatted("R$ " + formato.format(valor)));
		}
		}
	}

	enum ResultadoDebito {
		DEBITADO, SEM_CONTA, SALDO_INSUFICIENTE
	}
}
