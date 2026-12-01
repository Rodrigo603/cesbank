package br.com.cesbank.cesbank.dominio.cartoes.fatura;

/**
 * Tipos de lançamento que compõem a fatura (F011, RN002 e RN006). O saldo remanescente é o que ficou sem
 * pagar na fatura anterior. O crédito por estorno é o único negativo.
 */
public enum TipoLancamentoFatura {
	COMPRA, SALDO_REMANESCENTE, ENCARGO, TARIFA, CREDITO_ESTORNO;

	public boolean isCredito() {
		return this == CREDITO_ESTORNO;
	}
}
