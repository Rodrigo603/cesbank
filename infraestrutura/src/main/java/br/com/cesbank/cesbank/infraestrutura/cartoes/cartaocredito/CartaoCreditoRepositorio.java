package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito;

import java.time.YearMonth;
import java.util.List;
import java.util.Objects;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.LimitesPorCanal;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ICartaoCreditoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoServico;

import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;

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
	protected CartaoCreditoJpa paraJpa(CartaoCredito agregado) {
		Objects.requireNonNull(agregado);
		var limites = agregado.getLimitesPorCanal();
		return new CartaoCreditoJpa(agregado.getIdentificador().orElseThrow().toString(), agregado.getTitular(),
				agregado.getConta(), agregado.getCriterioEmissao(), agregado.getSituacao(),
				agregado.getValidade().toString(), agregado.getLimiteTotal(), limites.presencial(),
				limites.naoPresencial(), limites.aproximacao());
	}

	/** O cartão nasce inativo; a situação gravada é restaurada pelas próprias transições do agregado. */
	@Override
	protected CartaoCredito paraAgregado(CartaoCreditoJpa entidadeJpa) {
		Objects.requireNonNull(entidadeJpa);
		var cartao = new CartaoCredito(new CartaoCreditoIdentificador(entidadeJpa.getIdentificador()),
				entidadeJpa.getTitular(), entidadeJpa.getConta(), entidadeJpa.getCriterioEmissao(),
				YearMonth.parse(entidadeJpa.getValidade()), entidadeJpa.getLimiteTotal(),
				new LimitesPorCanal(entidadeJpa.getLimitePresencial(), entidadeJpa.getLimiteNaoPresencial(),
						entidadeJpa.getLimiteAproximacao()));
		switch (entidadeJpa.getSituacao()) {
		case INATIVO -> {
		}
		case ATIVO -> cartao.ativar();
		case BLOQUEADO -> {
			cartao.ativar();
			cartao.bloquear();
		}
		case CANCELADO -> cartao.cancelar();
		}
		return cartao;
	}

	@Override
	protected String paraIdentificadorJpa(CartaoCreditoIdentificador identificador) {
		return Objects.requireNonNull(identificador).toString();
	}
}
