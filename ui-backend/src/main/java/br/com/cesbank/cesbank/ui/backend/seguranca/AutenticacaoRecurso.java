package br.com.cesbank.cesbank.ui.backend.seguranca;

import java.util.Objects;

import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoAutorizacoes;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaAutorizacoes;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ContestacaoAutorizacoes;

import dev.sauloaraujo.d5.framework.ui.seguranca.AutenticacaoRecursoAbstrato;

public class AutenticacaoRecurso extends AutenticacaoRecursoAbstrato {
	private final CompraCartaoAutorizacoes compraCartao;
	private final FaturaAutorizacoes fatura;
	private final ContestacaoAutorizacoes contestacao;

	public AutenticacaoRecurso(String usuario, CompraCartaoAutorizacoes compraCartao, FaturaAutorizacoes fatura,
			ContestacaoAutorizacoes contestacao) {
		super(usuario);
		this.compraCartao = Objects.requireNonNull(compraCartao);
		this.fatura = Objects.requireNonNull(fatura);
		this.contestacao = Objects.requireNonNull(contestacao);
	}

	public ContestacaoAutorizacoes getContestacao() {
		return contestacao;
	}

	public FaturaAutorizacoes getFatura() {
		return fatura;
	}

	public CompraCartaoAutorizacoes getCompraCartao() {
		return compraCartao;
	}
}
