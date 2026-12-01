package br.com.cesbank.cesbank.aplicacao.cartoes.compracartao;

import java.util.List;
import java.util.Objects;

import br.com.cesbank.cesbank.aplicacao.cartoes.compracartao.spi.ICompraCartaoAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ICartaoCreditoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartao;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoAutorizacoes;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoServico;

import dev.sauloaraujo.d5.framework.aplicacao.IConsultaResultado;
import dev.sauloaraujo.d5.framework.aplicacao.impl.AgregadoAplicacaoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;

public final class CompraCartaoAplicacaoServico extends
		AgregadoAplicacaoServicoAbstrato<CompraCartaoIdentificador, CompraCartao, CompraCartaoAutorizacoes, CompraCartaoProjecao, CompraCartaoConsulta> {
	private final ICompraCartaoAplicacaoRepositorio repositorio;
	private final CompraCartaoServico servico;
	private final ICartaoCreditoRepositorio cartaoCreditoRepositorio;
	private final ISegurancaServico segurancaServico;

	public CompraCartaoAplicacaoServico(ICompraCartaoAplicacaoRepositorio repositorio, CompraCartaoServico servico,
			ICartaoCreditoRepositorio cartaoCreditoRepositorio, ISegurancaServico segurancaServico) {
		super(repositorio, servico);
		this.repositorio = Objects.requireNonNull(repositorio);
		this.servico = Objects.requireNonNull(servico);
		this.cartaoCreditoRepositorio = Objects.requireNonNull(cartaoCreditoRepositorio);
		this.segurancaServico = Objects.requireNonNull(segurancaServico);
	}

	/** O cliente só vê as compras dos próprios cartões. */
	@Override
	public IConsultaResultado<CompraCartaoProjecao> pesquisar(CompraCartaoConsulta consulta) {
		Objects.requireNonNull(consulta);
		return super.pesquisar(consulta.comTitular(segurancaServico.getUsuario()));
	}

	/** Cartões do cliente autenticado, com o limite comprometido pelas parcelas em aberto. */
	public List<CartaoResumo> resumirCartoes() {
		return repositorio.listarCartoes(segurancaServico.getUsuario()).stream()
				.map(identificador -> new CartaoResumo(cartaoCreditoRepositorio.buscarPorIdentificador(identificador),
						servico.calcularLimiteDisponivel(identificador)))
				.toList();
	}
}
