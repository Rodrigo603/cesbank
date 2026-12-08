package br.com.cesbank.cesbank.ui.backend.seguranca;

import java.util.Objects;

import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoAutorizacoes;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaAutorizacoes;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.VinculoChavePixAutorizacoes;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ContestacaoAutorizacoes;
import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.DadosClienteAutorizacoes;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.LimitesContaAutorizacoes;

import dev.sauloaraujo.d5.framework.ui.seguranca.AutenticacaoRecursoAbstrato;

public class AutenticacaoRecurso extends AutenticacaoRecursoAbstrato {
	private final CompraCartaoAutorizacoes compraCartao;
	private final FaturaAutorizacoes fatura;
	private final ContestacaoAutorizacoes contestacao;
	private final VinculoChavePixAutorizacoes vinculoChavePix;
	private final DadosClienteAutorizacoes dadosCliente;
	private final LimitesContaAutorizacoes limitesConta;

	public AutenticacaoRecurso(String usuario, CompraCartaoAutorizacoes compraCartao, FaturaAutorizacoes fatura,
			ContestacaoAutorizacoes contestacao, VinculoChavePixAutorizacoes vinculoChavePix,
			DadosClienteAutorizacoes dadosCliente, LimitesContaAutorizacoes limitesConta) {
		super(usuario);
		this.compraCartao = Objects.requireNonNull(compraCartao);
		this.fatura = Objects.requireNonNull(fatura);
		this.contestacao = Objects.requireNonNull(contestacao);
		this.vinculoChavePix = Objects.requireNonNull(vinculoChavePix);
		this.dadosCliente = Objects.requireNonNull(dadosCliente);
		this.limitesConta = Objects.requireNonNull(limitesConta);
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

	public VinculoChavePixAutorizacoes getVinculoChavePix() {
		return vinculoChavePix;
	}

	public DadosClienteAutorizacoes getDadosCliente() {
		return dadosCliente;
	}

	public LimitesContaAutorizacoes getLimitesConta() {
		return limitesConta;
	}
}
