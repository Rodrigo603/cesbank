package br.com.cesbank.cesbank.aplicacao.cartoes.compracartao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra.Canal;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartao;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.ParcelaCompra;

import dev.sauloaraujo.d5.framework.aplicacao.IProjecao;

/**
 * Compra exibida na lista do cliente, já com as parcelas. Como as parcelas são uma coleção, a
 * projeção é montada a partir do agregado, e não por um select new.
 */
public final class CompraCartaoProjecao implements IProjecao<CompraCartao> {
	private final CompraCartaoIdentificador identificador;
	private final CartaoCreditoIdentificador cartaoCredito;
	private final String estabelecimento;
	private final BigDecimal valor;
	private final BigDecimal taxaMensal;
	private final Canal canal;
	private final LocalDate dataCompra;
	private final BigDecimal total;
	private final List<ParcelaCompra> parcelas;
	private final @Nullable String contestacao;

	public CompraCartaoProjecao(CompraCartao compra) {
		Objects.requireNonNull(compra);
		this.identificador = compra.getIdentificador().orElseThrow();
		this.cartaoCredito = compra.getCartaoCredito();
		this.estabelecimento = compra.getEstabelecimento();
		this.valor = compra.getValor();
		this.taxaMensal = compra.getTaxaMensal();
		this.canal = compra.getCanal();
		this.dataCompra = compra.getDataCompra();
		this.total = compra.calcularTotal();
		this.parcelas = compra.getParcelas();
		this.contestacao = compra.getContestacao().orElse(null);
	}

	/** Protocolo da contestação (F012) que suspendeu a compra da cobrança, se houver. */
	public @Nullable String getContestacao() {
		return contestacao;
	}

	public CompraCartaoIdentificador getIdentificador() {
		return identificador;
	}

	public CartaoCreditoIdentificador getCartaoCredito() {
		return cartaoCredito;
	}

	public String getEstabelecimento() {
		return estabelecimento;
	}

	public BigDecimal getValor() {
		return valor;
	}

	public BigDecimal getTaxaMensal() {
		return taxaMensal;
	}

	public Canal getCanal() {
		return canal;
	}

	public LocalDate getDataCompra() {
		return dataCompra;
	}

	public BigDecimal getTotal() {
		return total;
	}

	public int getQuantidadeParcelas() {
		return parcelas.size();
	}

	public List<ParcelaCompra> getParcelas() {
		return parcelas;
	}
}
