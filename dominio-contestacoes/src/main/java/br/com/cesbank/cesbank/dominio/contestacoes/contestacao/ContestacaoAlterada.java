package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * Evento do Observer: a ocorrência mudou (na abertura, nas mudanças de situação, na prorrogação e na
 * efetivação da devolução). Leva o que os observadores precisam saber, sem expor o agregado (F012, RN011 e
 * RN012).
 */
public final class ContestacaoAlterada {
	private final TipoAlteracaoContestacao tipo;
	private final Protocolo protocolo;
	private final String cliente;
	private final ObjetoContestado objeto;
	private final SituacaoContestacao situacao;
	private final LocalDateTime momento;
	private final LocalDate prazoResposta;
	private final Optional<String> justificativa;
	private final Optional<DevolucaoContestacao> devolucao;
	private final Optional<BloqueioCautelar> bloqueio;

	public ContestacaoAlterada(Contestacao contestacao, TipoAlteracaoContestacao tipo, LocalDateTime momento) {
		Objects.requireNonNull(contestacao);
		this.tipo = Objects.requireNonNull(tipo);
		this.protocolo = contestacao.getProtocolo();
		this.cliente = contestacao.getCliente();
		this.objeto = contestacao.getObjeto();
		this.situacao = contestacao.getSituacao();
		this.momento = Objects.requireNonNull(momento);
		this.prazoResposta = contestacao.getPrazoResposta();
		this.justificativa = switch (tipo) {
		case PRORROGACAO -> contestacao.getJustificativaProrrogacao();
		case SITUACAO -> contestacao.getJustificativaDecisao().filter(texto -> situacao == SituacaoContestacao.IMPROCEDENTE);
		case DEVOLUCAO_EFETIVADA -> Optional.empty();
		};
		this.devolucao = contestacao.getDevolucao();
		this.bloqueio = contestacao.getBloqueio();
	}

	public TipoAlteracaoContestacao getTipo() {
		return tipo;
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

	public SituacaoContestacao getSituacao() {
		return situacao;
	}

	public LocalDateTime getMomento() {
		return momento;
	}

	public LocalDate getPrazoResposta() {
		return prazoResposta;
	}

	public Optional<String> getJustificativa() {
		return justificativa;
	}

	public Optional<BloqueioCautelar> getBloqueio() {
		return bloqueio;
	}

	public Optional<DevolucaoContestacao> getDevolucao() {
		return devolucao;
	}
}
