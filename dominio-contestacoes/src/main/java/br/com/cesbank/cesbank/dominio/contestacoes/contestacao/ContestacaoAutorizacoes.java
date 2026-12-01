package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

public final class ContestacaoAutorizacoes extends AgregadoAutorizacoes<Contestacao> {
	private final boolean abrir;
	private final boolean analisar;

	public ContestacaoAutorizacoes(boolean incluir, boolean buscar, boolean alterar, boolean excluir, boolean abrir,
			boolean analisar) {
		super(incluir, buscar, alterar, excluir);
		this.abrir = abrir;
		this.analisar = analisar;
	}

	public boolean getAbrir() {
		return abrir;
	}

	public boolean getAnalisar() {
		return analisar;
	}
}
