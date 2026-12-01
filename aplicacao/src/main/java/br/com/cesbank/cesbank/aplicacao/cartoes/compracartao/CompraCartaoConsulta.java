package br.com.cesbank.cesbank.aplicacao.cartoes.compracartao;

import java.util.Objects;
import java.util.Optional;

import dev.sauloaraujo.d5.framework.aplicacao.impl.Consulta;

/**
 * Filtros da pesquisa de compras. O titular é sempre o usuário autenticado: o serviço de aplicação
 * substitui qualquer valor recebido.
 */
public final class CompraCartaoConsulta extends Consulta<CompraCartaoOrdenacao> {
	private final Optional<String> cartaoCredito;
	private final Optional<String> titular;

	public CompraCartaoConsulta(Optional<CompraCartaoOrdenacao> ordenacao, Optional<Boolean> descendente,
			Optional<Integer> indicePagina, Optional<Integer> tamanhoPagina, Optional<String> cartaoCredito,
			Optional<String> titular) {
		super(ordenacao, descendente, indicePagina, tamanhoPagina);
		this.cartaoCredito = Objects.requireNonNull(cartaoCredito);
		this.titular = Objects.requireNonNull(titular);
	}

	public CompraCartaoConsulta comTitular(String usuario) {
		Objects.requireNonNull(usuario);
		return new CompraCartaoConsulta(getOrdenacao(), Optional.of(isDescendente()), Optional.of(getIndicePagina()),
				Optional.of(getTamanhoPagina()), cartaoCredito, Optional.of(usuario));
	}

	public Optional<String> getCartaoCredito() {
		return cartaoCredito;
	}

	public Optional<String> getTitular() {
		return titular;
	}
}
