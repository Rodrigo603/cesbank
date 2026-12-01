package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

public final class ContestacaoAutorizacoes extends AgregadoAutorizacoes<Contestacao> {
	private final boolean abrir;

	public ContestacaoAutorizacoes(boolean incluir, boolean buscar, boolean alterar, boolean excluir, boolean abrir) {
		super(incluir, buscar, alterar, excluir);
		this.abrir = abrir;
	}

	public boolean getAbrir() {
		return abrir;
	}
}
