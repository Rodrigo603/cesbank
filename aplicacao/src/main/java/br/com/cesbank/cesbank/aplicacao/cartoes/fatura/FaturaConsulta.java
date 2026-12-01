package br.com.cesbank.cesbank.aplicacao.cartoes.fatura;

import java.util.Objects;
import java.util.Optional;

import dev.sauloaraujo.d5.framework.aplicacao.impl.Consulta;

/**
 * Filtros da pesquisa de faturas disponíveis. O titular é sempre o usuário autenticado: o serviço de
 * aplicação substitui qualquer valor recebido.
 */
public final class FaturaConsulta extends Consulta<FaturaOrdenacao> {
	private final Optional<String> cartaoCredito;
	private final Optional<String> titular;

	public FaturaConsulta(Optional<FaturaOrdenacao> ordenacao, Optional<Boolean> descendente,
			Optional<Integer> indicePagina, Optional<Integer> tamanhoPagina, Optional<String> cartaoCredito,
			Optional<String> titular) {
		super(ordenacao, descendente, indicePagina, tamanhoPagina);
		this.cartaoCredito = Objects.requireNonNull(cartaoCredito);
		this.titular = Objects.requireNonNull(titular);
	}

	public FaturaConsulta comTitular(String usuario) {
		Objects.requireNonNull(usuario);
		return new FaturaConsulta(getOrdenacao(), Optional.of(isDescendente()), Optional.of(getIndicePagina()),
				Optional.of(getTamanhoPagina()), cartaoCredito, Optional.of(usuario));
	}

	public Optional<String> getCartaoCredito() {
		return cartaoCredito;
	}

	public Optional<String> getTitular() {
		return titular;
	}
}
