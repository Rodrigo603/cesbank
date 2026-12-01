package br.com.cesbank.cesbank.infraestrutura.cartoes.fatura;

import java.util.Objects;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import br.com.cesbank.cesbank.aplicacao.cartoes.fatura.FaturaConsulta;
import br.com.cesbank.cesbank.aplicacao.cartoes.fatura.FaturaOrdenacao;
import br.com.cesbank.cesbank.aplicacao.cartoes.fatura.FaturaProjecao;
import br.com.cesbank.cesbank.aplicacao.cartoes.fatura.spi.IFaturaAplicacaoRepositorio;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.ICartaoCreditoRepositorioJpa;

import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoAplicacaoRepositorioAbstrato;

public class FaturaAplicacaoRepositorio
		extends AgregadoAplicacaoRepositorioAbstrato<FaturaProjecao, FaturaOrdenacao, FaturaConsulta>
		implements IFaturaAplicacaoRepositorio {
	private final IFaturaRepositorioJpa repositorioJpa;
	private final FaturaRepositorio repositorio;

	public FaturaAplicacaoRepositorio(IFaturaRepositorioJpa repositorioJpa,
			ICartaoCreditoRepositorioJpa cartaoCreditoRepositorioJpa) {
		this.repositorioJpa = Objects.requireNonNull(repositorioJpa);
		this.repositorio = new FaturaRepositorio(repositorioJpa, cartaoCreditoRepositorioJpa);
	}

	/** Lançamentos e histórico são coleções: cada entidade vira projeção pelo agregado. */
	@Override
	protected Page<FaturaProjecao> pesquisar(FaturaConsulta consulta, Pageable pageable) {
		Objects.requireNonNull(consulta);
		Objects.requireNonNull(pageable);
		var titular = consulta.getTitular().orElseThrow();
		var cartaoCredito = consulta.getCartaoCredito().orElse(null);
		return repositorioJpa.pesquisarDisponiveis(titular, cartaoCredito, pageable)
				.map(entidade -> new FaturaProjecao(repositorio.paraAgregado(entidade)));
	}

	@Override
	protected String paraPropriedadeOrdenacao(FaturaOrdenacao ordenacao) {
		Objects.requireNonNull(ordenacao);
		return switch (ordenacao) {
		case CICLO -> "ciclo";
		};
	}
}
