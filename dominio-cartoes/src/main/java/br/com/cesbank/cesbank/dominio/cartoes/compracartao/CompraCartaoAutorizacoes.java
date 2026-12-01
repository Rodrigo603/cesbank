package br.com.cesbank.cesbank.dominio.cartoes.compracartao;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

public final class CompraCartaoAutorizacoes extends AgregadoAutorizacoes<CompraCartao> {
	private final boolean comprar;
	private final boolean antecipar;

	public CompraCartaoAutorizacoes(boolean incluir, boolean buscar, boolean alterar, boolean excluir,
			boolean comprar, boolean antecipar) {
		super(incluir, buscar, alterar, excluir);
		this.comprar = comprar;
		this.antecipar = antecipar;
	}

	public boolean getAntecipar() {
		return antecipar;
	}

	public boolean getComprar() {
		return comprar;
	}
}
