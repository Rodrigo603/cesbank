package br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi;

import java.math.BigDecimal;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Protocolo;

/**
 * O que a contestação pede à cobrança do cartão (F011), sem conhecer as faturas por dentro (F012, RN008 e
 * RN011).
 */
public interface ICobrancaCartao {
	/** Tira a compra da cobrança enquanto a contestação estiver pendente. */
	void suspender(String compra, Protocolo protocolo);

	/**
	 * Devolve a compra à cobrança depois da decisão. Se procedente, lança o crédito por estorno no valor
	 * devolvido; se improcedente, a cobrança volta com os encargos devidos.
	 */
	void resolver(String compra, Protocolo protocolo, boolean procedente, BigDecimal valorDevolvido);
}
