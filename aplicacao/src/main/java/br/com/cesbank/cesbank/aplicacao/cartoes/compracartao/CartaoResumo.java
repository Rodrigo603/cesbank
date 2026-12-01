package br.com.cesbank.cesbank.aplicacao.cartoes.compracartao;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Objects;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.Situacao;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;

/** Cartão do cliente com o limite total, o utilizado e o disponível, para a tela de compras. */
public final class CartaoResumo {
	private final CartaoCreditoIdentificador identificador;
	private final String conta;
	private final Situacao situacao;
	private final YearMonth validade;
	private final BigDecimal limiteTotal;
	private final BigDecimal limiteUtilizado;
	private final BigDecimal limiteDisponivel;

	public CartaoResumo(CartaoCredito cartao, BigDecimal limiteDisponivel) {
		Objects.requireNonNull(cartao);
		this.identificador = cartao.getIdentificador().orElseThrow();
		this.conta = cartao.getConta();
		this.situacao = cartao.getSituacao();
		this.validade = cartao.getValidade();
		this.limiteTotal = cartao.getLimiteTotal();
		this.limiteDisponivel = Objects.requireNonNull(limiteDisponivel);
		this.limiteUtilizado = limiteTotal.subtract(limiteDisponivel);
	}

	public CartaoCreditoIdentificador getIdentificador() {
		return identificador;
	}

	public String getConta() {
		return conta;
	}

	public Situacao getSituacao() {
		return situacao;
	}

	public YearMonth getValidade() {
		return validade;
	}

	public BigDecimal getLimiteTotal() {
		return limiteTotal;
	}

	public BigDecimal getLimiteUtilizado() {
		return limiteUtilizado;
	}

	public BigDecimal getLimiteDisponivel() {
		return limiteDisponivel;
	}
}
