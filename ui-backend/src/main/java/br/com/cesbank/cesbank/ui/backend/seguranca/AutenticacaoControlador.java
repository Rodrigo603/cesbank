package br.com.cesbank.cesbank.ui.backend.seguranca;

import java.util.Objects;
import java.util.Optional;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.AgendamentoServico;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoServico;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoServico;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaServico;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.SolicitacaoAberturaContaServico;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.VinculoChavePixServico;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ContestacaoServico;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.ContratoEmprestimoServico;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.PropostaCreditoServico;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.SolicitacaoEmissaoServico;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.FavoritoServico;
import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.DadosClienteServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.LimitesContaServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoServico;

import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import dev.sauloaraujo.d5.framework.ui.Backend;
import dev.sauloaraujo.d5.framework.ui.seguranca.AutenticacaoControladorAbstrato;

@RestController
@RequestMapping(Backend.PREFIXO + "autenticacao")
public class AutenticacaoControlador extends AutenticacaoControladorAbstrato {
	private final CompraCartaoServico compraCartaoServico;
	private final FaturaServico faturaServico;
	private final ContestacaoServico contestacaoServico;
	private final VinculoChavePixServico vinculoChavePixServico;
	private final DadosClienteServico dadosClienteServico;
	private final LimitesContaServico limitesContaServico;
	private final SolicitacaoAberturaContaServico solicitacaoAberturaContaServico;
	private final PropostaCreditoServico propostaCreditoServico;
	private final ContratoEmprestimoServico contratoEmprestimoServico;
	private final BoletoServico boletoServico;
	private final CartaoCreditoServico cartaoCreditoServico;
	private final AgendamentoServico agendamentoServico;
	private final FavoritoServico favoritoServico;
	private final SolicitacaoEmissaoServico solicitacaoEmissaoServico;

	public AutenticacaoControlador(ISegurancaServico segurancaServico, CompraCartaoServico compraCartaoServico,
			FaturaServico faturaServico, ContestacaoServico contestacaoServico,
			VinculoChavePixServico vinculoChavePixServico, DadosClienteServico dadosClienteServico,
			LimitesContaServico limitesContaServico,
			SolicitacaoAberturaContaServico solicitacaoAberturaContaServico,
			PropostaCreditoServico propostaCreditoServico,
			ContratoEmprestimoServico contratoEmprestimoServico, BoletoServico boletoServico,
			CartaoCreditoServico cartaoCreditoServico, AgendamentoServico agendamentoServico,
			FavoritoServico favoritoServico, SolicitacaoEmissaoServico solicitacaoEmissaoServico) {
		super(segurancaServico);
		this.compraCartaoServico = Objects.requireNonNull(compraCartaoServico);
		this.faturaServico = Objects.requireNonNull(faturaServico);
		this.contestacaoServico = Objects.requireNonNull(contestacaoServico);
		this.vinculoChavePixServico = Objects.requireNonNull(vinculoChavePixServico);
		this.dadosClienteServico = Objects.requireNonNull(dadosClienteServico);
		this.limitesContaServico = Objects.requireNonNull(limitesContaServico);
		this.solicitacaoAberturaContaServico = Objects.requireNonNull(solicitacaoAberturaContaServico);
		this.propostaCreditoServico = Objects.requireNonNull(propostaCreditoServico);
		this.contratoEmprestimoServico = Objects.requireNonNull(contratoEmprestimoServico);
		this.boletoServico = Objects.requireNonNull(boletoServico);
		this.cartaoCreditoServico = Objects.requireNonNull(cartaoCreditoServico);
		this.agendamentoServico = Objects.requireNonNull(agendamentoServico);
		this.favoritoServico = Objects.requireNonNull(favoritoServico);
		this.solicitacaoEmissaoServico = Objects.requireNonNull(solicitacaoEmissaoServico);
	}

	@Override
	protected AutenticacaoRecurso recurso() {
		var compraCartao = compraCartaoServico.criarAutorizacoes(Optional.empty());
		var fatura = faturaServico.criarAutorizacoes(Optional.empty());
		var contestacao = contestacaoServico.criarAutorizacoes(Optional.empty());
		var vinculoChavePix = vinculoChavePixServico.criarAutorizacoes(Optional.empty());
		var dadosCliente = dadosClienteServico.criarAutorizacoes(Optional.empty());
		var limitesConta = limitesContaServico.criarAutorizacoes(Optional.empty());
		var solicitacaoAberturaConta = solicitacaoAberturaContaServico.criarAutorizacoes(Optional.empty());
		var propostaCredito = propostaCreditoServico.criarAutorizacoes(Optional.empty());
		var contratoEmprestimo = contratoEmprestimoServico.criarAutorizacoes(Optional.empty());
		var agendamento = agendamentoServico.criarAutorizacoes(Optional.empty());
		var favorito = favoritoServico.criarAutorizacoes(Optional.empty());
		var solicitacaoEmissao = solicitacaoEmissaoServico.criarAutorizacoes(Optional.empty());
		return new AutenticacaoRecurso(segurancaServico.getUsuario(), compraCartao, fatura, contestacao,
				vinculoChavePix, dadosCliente, limitesConta, solicitacaoAberturaConta, propostaCredito,
				contratoEmprestimo, boletoServico.criarAutorizacoes(Optional.empty()),
				cartaoCreditoServico.criarAutorizacoes(Optional.empty()),
				agendamentoServico.criarAutorizacoes(Optional.empty()),
				favoritoServico.criarAutorizacoes(Optional.empty()),
				solicitacaoEmissaoServico.criarAutorizacoes(Optional.empty()));
	}
}
