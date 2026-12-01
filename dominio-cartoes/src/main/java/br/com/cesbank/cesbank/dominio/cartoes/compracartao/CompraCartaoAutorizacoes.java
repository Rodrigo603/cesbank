package br.com.cesbank.cesbank.dominio.cartoes.compracartao;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

public final class CompraCartaoAutorizacoes extends AgregadoAutorizacoes<CompraCartao> {
	private final boolean comprar;

	public CompraCartaoAutorizacoes(boolean incluir, boolean buscar, boolean alterar, boolean excluir,
			boolean comprar) {
		super(incluir, buscar, alterar, excluir);
		this.comprar = comprar;
	}

	public boolean getComprar() {
		return comprar;
	}
}
