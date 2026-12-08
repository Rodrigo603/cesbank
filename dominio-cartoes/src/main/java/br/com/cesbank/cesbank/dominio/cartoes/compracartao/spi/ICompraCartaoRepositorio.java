package br.com.cesbank.cesbank.dominio.cartoes.compracartao.spi;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartao;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.CicloFaturamento;

import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface ICompraCartaoRepositorio extends IAgregadoRepositorio<CompraCartaoIdentificador, CompraCartao> {
	/**
	 * Principal das parcelas do ciclo informado em diante, ainda não faturadas, que compromete o limite do
	 * cartão (RN003).
	 */
	BigDecimal somarPrincipalAPartirDoCiclo(CartaoCreditoIdentificador cartaoCredito, CicloFaturamento ciclo);

	/** Compras do cartão com alguma parcela no ciclo, para compor a fatura (RN002). */
	List<CompraCartao> pesquisarPorCiclo(CartaoCreditoIdentificador cartaoCredito, CicloFaturamento ciclo);

	/**
	 * Autorizações que já viraram compra da F011 neste cartão, para não contar duas vezes no limite uma
	 * autorização confirmada na F010 (RN003).
	 */
	Set<AutorizacaoCompraIdentificador> listarAutorizacoesDoCartao(CartaoCreditoIdentificador cartaoCredito);
}
