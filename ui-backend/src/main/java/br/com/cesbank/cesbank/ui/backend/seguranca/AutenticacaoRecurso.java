package br.com.cesbank.cesbank.ui.backend.seguranca;

import java.util.Objects;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.AgendamentoAutorizacoes;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoAutorizacoes;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaAutorizacoes;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.SolicitacaoAberturaConta;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.VinculoChavePixAutorizacoes;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ContestacaoAutorizacoes;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.ContratoEmprestimo;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.PropostaCredito;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.SolicitacaoEmissaoAutorizacoes;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.FavoritoAutorizacoes;
import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.DadosClienteAutorizacoes;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.LimitesContaAutorizacoes;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoAutorizacoes;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;
import dev.sauloaraujo.d5.framework.ui.seguranca.AutenticacaoRecursoAbstrato;

public class AutenticacaoRecurso extends AutenticacaoRecursoAbstrato {
	private final CompraCartaoAutorizacoes compraCartao;
	private final FaturaAutorizacoes fatura;
	private final ContestacaoAutorizacoes contestacao;
	private final VinculoChavePixAutorizacoes vinculoChavePix;
	private final DadosClienteAutorizacoes dadosCliente;
	private final LimitesContaAutorizacoes limitesConta;
	private final AgregadoAutorizacoes<SolicitacaoAberturaConta> solicitacaoAberturaConta;
	private final AgregadoAutorizacoes<PropostaCredito> propostaCredito;
	private final AgregadoAutorizacoes<ContratoEmprestimo> contratoEmprestimo;
	private final BoletoAutorizacoes<Boleto> boleto;
	private final AgregadoAutorizacoes<CartaoCredito> cartaoCredito;
	private final AgendamentoAutorizacoes agendamento;
	private final FavoritoAutorizacoes favorito;
	private final SolicitacaoEmissaoAutorizacoes solicitacaoEmissao;

	public AutenticacaoRecurso(String usuario, CompraCartaoAutorizacoes compraCartao, FaturaAutorizacoes fatura,
			ContestacaoAutorizacoes contestacao, VinculoChavePixAutorizacoes vinculoChavePix,
			DadosClienteAutorizacoes dadosCliente, LimitesContaAutorizacoes limitesConta,
			AgregadoAutorizacoes<SolicitacaoAberturaConta> solicitacaoAberturaConta,
			AgregadoAutorizacoes<PropostaCredito> propostaCredito,
			AgregadoAutorizacoes<ContratoEmprestimo> contratoEmprestimo, BoletoAutorizacoes<Boleto> boleto,
			AgregadoAutorizacoes<CartaoCredito> cartaoCredito, AgendamentoAutorizacoes agendamento,
			FavoritoAutorizacoes favorito, SolicitacaoEmissaoAutorizacoes solicitacaoEmissao) {
		super(usuario);
		this.compraCartao = Objects.requireNonNull(compraCartao);
		this.fatura = Objects.requireNonNull(fatura);
		this.contestacao = Objects.requireNonNull(contestacao);
		this.vinculoChavePix = Objects.requireNonNull(vinculoChavePix);
		this.dadosCliente = Objects.requireNonNull(dadosCliente);
		this.limitesConta = Objects.requireNonNull(limitesConta);
		this.solicitacaoAberturaConta = Objects.requireNonNull(solicitacaoAberturaConta);
		this.propostaCredito = Objects.requireNonNull(propostaCredito);
		this.contratoEmprestimo = Objects.requireNonNull(contratoEmprestimo);
		this.boleto = Objects.requireNonNull(boleto);
		this.cartaoCredito = Objects.requireNonNull(cartaoCredito);
		this.agendamento = Objects.requireNonNull(agendamento);
		this.favorito = Objects.requireNonNull(favorito);
		this.solicitacaoEmissao = Objects.requireNonNull(solicitacaoEmissao);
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

	public AgregadoAutorizacoes<SolicitacaoAberturaConta> getSolicitacaoAberturaConta() {
		return solicitacaoAberturaConta;
	}

	public AgregadoAutorizacoes<PropostaCredito> getPropostaCredito() {
		return propostaCredito;
	}

	public AgregadoAutorizacoes<ContratoEmprestimo> getContratoEmprestimo() {
		return contratoEmprestimo;
	}

	public BoletoAutorizacoes<Boleto> getBoleto() {
		return boleto;
	}

	public AgregadoAutorizacoes<CartaoCredito> getCartaoCredito() {
		return cartaoCredito;
	}

	public AgendamentoAutorizacoes getAgendamento() {
		return agendamento;
	}

	public FavoritoAutorizacoes getFavorito() {
		return favorito;
	}

	public SolicitacaoEmissaoAutorizacoes getSolicitacaoEmissao() {
		return solicitacaoEmissao;
	}
}
