package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito;

import java.time.YearMonth;
import java.util.List;
import java.util.Objects;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.LimitesPorCanal;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.Situacao;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ICartaoCreditoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoServico;

import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;

public class CartaoCreditoRepositorio
		extends AgregadoRepositorioAbstrato<CartaoCreditoIdentificador, CartaoCredito, String, CartaoCreditoJpa>
		implements ICartaoCreditoRepositorio {

	private final ICartaoCreditoRepositorioJpa repositorioJpa;

	public CartaoCreditoRepositorio(ICartaoCreditoRepositorioJpa repositorioJpa) {
		super(repositorioJpa, CompraCartaoServico.CARTAO_INEXISTENTE_MODELO);
		this.repositorioJpa = Objects.requireNonNull(repositorioJpa);
	}

	@Override
	public List<CartaoCreditoIdentificador> listarIdentificadores() {
		return repositorioJpa.listarIdentificadores().stream().map(CartaoCreditoIdentificador::new).toList();
	}

	@Override
	public boolean existeNaoCanceladoNaConta(String conta) {
		return repositorioJpa.existsByContaAndSituacaoNot(conta, Situacao.CANCELADO);
	}

	@Override
	public List<CartaoCredito> listarDoTitular(String titular) {
		return repositorioJpa.findByTitularOrderByValidadeDesc(titular).stream().map(this::paraAgregado).toList();
	}

	@Override
	public List<CartaoCreditoIdentificador> listarParaRenovacao(YearMonth ate) {
		return repositorioJpa.identificarParaRenovacao(ate.toString()).stream()
				.map(CartaoCreditoIdentificador::new).toList();
	}

	@Override
	public CartaoCredito bloquear(CartaoCreditoIdentificador identificador) {
		return repositorioJpa.bloquear(identificador.toString()).map(this::paraAgregado)
				.orElseThrow(() -> new AgregadoInexistenteExcecao(
						CompraCartaoServico.CARTAO_INEXISTENTE_MODELO.formatted(identificador)));
	}

	@Override
	protected CartaoCreditoJpa paraJpa(CartaoCredito agregado) {
		Objects.requireNonNull(agregado);
		var limites = agregado.getLimitesPorCanal();
		return new CartaoCreditoJpa(agregado.getIdentificador().orElseThrow().toString(), agregado.getTitular(),
				agregado.getConta(), agregado.getCriterioEmissao(), agregado.getSituacao(),
				agregado.getValidade().toString(), agregado.getLimiteTotal(), limites.presencial(),
				limites.naoPresencial(), limites.aproximacao());
	}

	@Override
	protected CartaoCredito paraAgregado(CartaoCreditoJpa entidadeJpa) {
		Objects.requireNonNull(entidadeJpa);
		return new CartaoCredito(new CartaoCreditoIdentificador(entidadeJpa.getIdentificador()),
				entidadeJpa.getTitular(), entidadeJpa.getConta(), entidadeJpa.getCriterioEmissao(),
				YearMonth.parse(entidadeJpa.getValidade()), entidadeJpa.getLimiteTotal(),
				new LimitesPorCanal(entidadeJpa.getLimitePresencial(), entidadeJpa.getLimiteNaoPresencial(),
						entidadeJpa.getLimiteAproximacao()), entidadeJpa.getSituacao());
	}

	@Override
	protected String paraIdentificadorJpa(CartaoCreditoIdentificador identificador) {
		return Objects.requireNonNull(identificador).toString();
	}
}
