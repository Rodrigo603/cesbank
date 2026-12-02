package br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.spi.IContestacaoAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Contestacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ContestacaoAutorizacoes;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ContestacaoServico;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Protocolo;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

import dev.sauloaraujo.d5.framework.aplicacao.IConsultaResultado;
import dev.sauloaraujo.d5.framework.aplicacao.impl.AgregadoAplicacaoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;

public final class ContestacaoAplicacaoServico extends
		AgregadoAplicacaoServicoAbstrato<Protocolo, Contestacao, ContestacaoAutorizacoes, ContestacaoProjecao, ContestacaoConsulta> {
	private final IContestacaoAplicacaoRepositorio repositorio;
	private final ISegurancaServico segurancaServico;
	private final IRelogio relogio;

	public ContestacaoAplicacaoServico(IContestacaoAplicacaoRepositorio repositorio, ContestacaoServico servico,
			ISegurancaServico segurancaServico, IRelogio relogio) {
		super(repositorio, servico);
		this.repositorio = Objects.requireNonNull(repositorio);
		this.segurancaServico = Objects.requireNonNull(segurancaServico);
		this.relogio = Objects.requireNonNull(relogio);
	}

	/** O cliente só vê as próprias contestações; o analista vê todas. */
	@Override
	public IConsultaResultado<ContestacaoProjecao> pesquisar(ContestacaoConsulta consulta) {
		Objects.requireNonNull(consulta);
		var analista = segurancaServico.possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
		return super.pesquisar(consulta.comCliente(analista ? Optional.empty() : Optional.of(segurancaServico.getUsuario())));
	}

	public List<NotificacaoCliente> listarNotificacoes() {
		return repositorio.listarNotificacoes(segurancaServico.getUsuario());
	}

	/** Compras dos últimos 80 dias, o prazo para contestar (RN003). */
	public List<TransacaoContestavel> listarComprasContestaveis() {
		var desde = relogio.hoje().minusDays(ContestacaoServico.PRAZO_CONTESTACAO_DIAS);
		return repositorio.listarComprasContestaveis(segurancaServico.getUsuario(), desde);
	}

	/** Transferências efetivadas dos últimos 80 dias (RN003). */
	public List<TransacaoContestavel> listarTransacoesContestaveis() {
		var desde = relogio.hoje().minusDays(ContestacaoServico.PRAZO_CONTESTACAO_DIAS);
		return repositorio.listarTransacoesContestaveis(segurancaServico.getUsuario(), desde);
	}
}
