package br.com.cesbank.cesbank.aplicacao.cartoes.fatura;

import java.util.Objects;
import java.util.Optional;

import br.com.cesbank.cesbank.aplicacao.cartoes.fatura.spi.IFaturaAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.Fatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaAutorizacoes;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaServico;

import dev.sauloaraujo.d5.framework.aplicacao.IConsultaResultado;
import dev.sauloaraujo.d5.framework.aplicacao.impl.AgregadoAplicacaoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;

public final class FaturaAplicacaoServico extends
		AgregadoAplicacaoServicoAbstrato<FaturaIdentificador, Fatura, FaturaAutorizacoes, FaturaProjecao, FaturaConsulta> {
	private final FaturaServico servico;
	private final ISegurancaServico segurancaServico;

	public FaturaAplicacaoServico(IFaturaAplicacaoRepositorio repositorio, FaturaServico servico,
			ISegurancaServico segurancaServico) {
		super(repositorio, servico);
		this.servico = Objects.requireNonNull(servico);
		this.segurancaServico = Objects.requireNonNull(segurancaServico);
	}

	/** O cliente só vê as faturas disponíveis dos próprios cartões (RN012). */
	@Override
	public IConsultaResultado<FaturaProjecao> pesquisar(FaturaConsulta consulta) {
		Objects.requireNonNull(consulta);
		return super.pesquisar(consulta.comTitular(segurancaServico.getUsuario()));
	}

	/** A fatura aberta do cartão com a prévia dos lançamentos que vão entrar no fechamento. */
	public Optional<FaturaProjecao> consultarAberta(CartaoCreditoIdentificador cartaoCredito) {
		Objects.requireNonNull(cartaoCredito);
		return servico.buscarAberta(cartaoCredito)
				.map(aberta -> new FaturaProjecao(aberta, servico.preverLancamentos(aberta)));
	}
}
