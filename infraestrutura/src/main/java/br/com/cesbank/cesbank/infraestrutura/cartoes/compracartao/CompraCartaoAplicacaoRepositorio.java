package br.com.cesbank.cesbank.infraestrutura.cartoes.compracartao;

import java.util.List;
import java.util.Objects;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import br.com.cesbank.cesbank.aplicacao.cartoes.compracartao.CompraCartaoConsulta;
import br.com.cesbank.cesbank.aplicacao.cartoes.compracartao.CompraCartaoOrdenacao;
import br.com.cesbank.cesbank.aplicacao.cartoes.compracartao.CompraCartaoProjecao;
import br.com.cesbank.cesbank.aplicacao.cartoes.compracartao.spi.ICompraCartaoAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.ICartaoCreditoRepositorioJpa;

import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoAplicacaoRepositorioAbstrato;

public class CompraCartaoAplicacaoRepositorio
		extends AgregadoAplicacaoRepositorioAbstrato<CompraCartaoProjecao, CompraCartaoOrdenacao, CompraCartaoConsulta>
		implements ICompraCartaoAplicacaoRepositorio {
	private final ICompraCartaoRepositorioJpa repositorioJpa;
	private final ICartaoCreditoRepositorioJpa cartaoCreditoRepositorioJpa;
	private final CompraCartaoRepositorio repositorio;

	public CompraCartaoAplicacaoRepositorio(ICompraCartaoRepositorioJpa repositorioJpa,
			ICartaoCreditoRepositorioJpa cartaoCreditoRepositorioJpa) {
		this.repositorioJpa = Objects.requireNonNull(repositorioJpa);
		this.cartaoCreditoRepositorioJpa = Objects.requireNonNull(cartaoCreditoRepositorioJpa);
		this.repositorio = new CompraCartaoRepositorio(repositorioJpa, cartaoCreditoRepositorioJpa);
	}

	/** As parcelas são uma coleção: a página traz as entidades e cada uma vira projeção pelo agregado. */
	@Override
	protected Page<CompraCartaoProjecao> pesquisar(CompraCartaoConsulta consulta, Pageable pageable) {
		Objects.requireNonNull(consulta);
		Objects.requireNonNull(pageable);
		var titular = consulta.getTitular().orElseThrow();
		var cartaoCredito = consulta.getCartaoCredito().orElse(null);
		return repositorioJpa.pesquisar(titular, cartaoCredito, pageable)
				.map(entidade -> new CompraCartaoProjecao(repositorio.paraAgregado(entidade)));
	}

	@Override
	protected String paraPropriedadeOrdenacao(CompraCartaoOrdenacao ordenacao) {
		Objects.requireNonNull(ordenacao);
		return switch (ordenacao) {
		case DATA_COMPRA -> "dataCompra";
		case VALOR -> "valor";
		case ESTABELECIMENTO -> "estabelecimento";
		};
	}

	@Override
	public List<CartaoCreditoIdentificador> listarCartoes(String titular) {
		Objects.requireNonNull(titular);
		return cartaoCreditoRepositorioJpa.listarPorTitular(titular).stream().map(CartaoCreditoIdentificador::new)
				.toList();
	}
}
