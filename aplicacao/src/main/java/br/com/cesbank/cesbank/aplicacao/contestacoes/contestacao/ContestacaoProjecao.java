package br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.BloqueioCautelar;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Contestacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.DevolucaoContestacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.MudancaSituacaoContestacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ObjetoContestado;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Protocolo;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.SituacaoContestacao;

import dev.sauloaraujo.d5.framework.aplicacao.IProjecao;

/** Ocorrência exibida ao cliente e ao analista, com o objeto contestado e o histórico (F012, RN012). */
public final class ContestacaoProjecao implements IProjecao<Contestacao> {
	private final Protocolo protocolo;
	private final String cliente;
	private final ObjetoContestado objeto;
	private final String motivo;
	private final boolean indicioFraude;
	private final LocalDateTime abertaEm;
	private final LocalDate prazoResposta;
	private final SituacaoContestacao situacao;
	private final List<MudancaSituacaoContestacao> historico;
	private final @Nullable String justificativaProrrogacao;
	private final @Nullable String justificativaDecisao;
	private final @Nullable DevolucaoContestacao devolucao;
	private final @Nullable BloqueioCautelar bloqueio;

	public ContestacaoProjecao(Contestacao contestacao) {
		Objects.requireNonNull(contestacao);
		this.protocolo = contestacao.getProtocolo();
		this.cliente = contestacao.getCliente();
		this.objeto = contestacao.getObjeto();
		this.motivo = contestacao.getMotivo();
		this.indicioFraude = contestacao.isIndicioFraude();
		this.abertaEm = contestacao.getAbertaEm();
		this.prazoResposta = contestacao.getPrazoResposta();
		this.situacao = contestacao.getSituacao();
		this.historico = contestacao.getHistorico();
		this.justificativaProrrogacao = contestacao.getJustificativaProrrogacao().orElse(null);
		this.justificativaDecisao = contestacao.getJustificativaDecisao().orElse(null);
		this.devolucao = contestacao.getDevolucao().orElse(null);
		this.bloqueio = contestacao.getBloqueio().orElse(null);
	}

	/** Valor retido na conta que recebeu a transação contestada com indício de fraude (RN005). */
	public @Nullable BloqueioCautelar getBloqueio() {
		return bloqueio;
	}

	public boolean isProrrogada() {
		return justificativaProrrogacao != null;
	}

	public @Nullable String getJustificativaProrrogacao() {
		return justificativaProrrogacao;
	}

	public @Nullable String getJustificativaDecisao() {
		return justificativaDecisao;
	}

	public @Nullable DevolucaoContestacao getDevolucao() {
		return devolucao;
	}

	public Protocolo getProtocolo() {
		return protocolo;
	}

	public String getCliente() {
		return cliente;
	}

	public ObjetoContestado getObjeto() {
		return objeto;
	}

	public String getMotivo() {
		return motivo;
	}

	public boolean isIndicioFraude() {
		return indicioFraude;
	}

	public LocalDateTime getAbertaEm() {
		return abertaEm;
	}

	public LocalDate getPrazoResposta() {
		return prazoResposta;
	}

	public SituacaoContestacao getSituacao() {
		return situacao;
	}

	public List<MudancaSituacaoContestacao> getHistorico() {
		return historico;
	}
}
