package br.com.cesbank.cesbank.aplicacao.cartoes.compracartao.spi;

import java.util.List;

import br.com.cesbank.cesbank.aplicacao.cartoes.compracartao.CompraCartaoConsulta;
import br.com.cesbank.cesbank.aplicacao.cartoes.compracartao.CompraCartaoProjecao;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;

import dev.sauloaraujo.d5.framework.aplicacao.spi.IAgregadoAplicacaoRepositorio;

public interface ICompraCartaoAplicacaoRepositorio
		extends IAgregadoAplicacaoRepositorio<CompraCartaoProjecao, CompraCartaoConsulta> {
	List<CartaoCreditoIdentificador> listarCartoes(String titular);
}
