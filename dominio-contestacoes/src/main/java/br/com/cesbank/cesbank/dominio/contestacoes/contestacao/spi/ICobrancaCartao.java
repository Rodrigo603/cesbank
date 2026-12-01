package br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Protocolo;

/**
 * O que a contestação pede à cobrança do cartão (F011), sem conhecer as faturas por dentro (F012, RN011).
 */
public interface ICobrancaCartao {
	/** Tira a compra da cobrança enquanto a contestação estiver pendente. */
	void suspender(String compra, Protocolo protocolo);
}
