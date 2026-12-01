package br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao;

import java.util.Objects;
import java.util.Optional;

import dev.sauloaraujo.d5.framework.aplicacao.impl.Consulta;

/**
 * Filtros da pesquisa de contestações. Para o cliente, o serviço de aplicação fixa o cliente como o
 * usuário autenticado; o analista vê todas.
 */
public final class ContestacaoConsulta extends Consulta<ContestacaoOrdenacao> {
	private final Optional<String> cliente;

	public ContestacaoConsulta(Optional<ContestacaoOrdenacao> ordenacao, Optional<Boolean> descendente,
			Optional<Integer> indicePagina, Optional<Integer> tamanhoPagina, Optional<String> cliente) {
		super(ordenacao, descendente, indicePagina, tamanhoPagina);
		this.cliente = Objects.requireNonNull(cliente);
	}

	public ContestacaoConsulta comCliente(Optional<String> usuario) {
		Objects.requireNonNull(usuario);
		return new ContestacaoConsulta(getOrdenacao(), Optional.of(isDescendente()), Optional.of(getIndicePagina()),
				Optional.of(getTamanhoPagina()), usuario);
	}

	public Optional<String> getCliente() {
		return cliente;
	}
}
