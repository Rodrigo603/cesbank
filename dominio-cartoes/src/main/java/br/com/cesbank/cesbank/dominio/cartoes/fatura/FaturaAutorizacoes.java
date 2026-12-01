package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

public final class FaturaAutorizacoes extends AgregadoAutorizacoes<Fatura> {
	private final boolean pagar;

	public FaturaAutorizacoes(boolean incluir, boolean buscar, boolean alterar, boolean excluir, boolean pagar) {
		super(incluir, buscar, alterar, excluir);
		this.pagar = pagar;
	}

	public boolean getPagar() {
		return pagar;
	}
}
