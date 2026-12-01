package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Evento do Observer: a ocorrência mudou de situação (na abertura, nas mudanças e no encerramento). Leva
 * o que os observadores precisam saber, sem expor o agregado (F012, RN011 e RN012).
 */
public final class ContestacaoAlterada {
	private final Protocolo protocolo;
	private final String cliente;
	private final ObjetoContestado objeto;
	private final SituacaoContestacao situacao;
	private final LocalDateTime momento;
	private final LocalDate prazoResposta;

	public ContestacaoAlterada(Contestacao contestacao) {
		Objects.requireNonNull(contestacao);
		this.protocolo = contestacao.getProtocolo();
		this.cliente = contestacao.getCliente();
		this.objeto = contestacao.getObjeto();
		this.situacao = contestacao.getSituacao();
		this.momento = contestacao.getHistorico().getLast().getMomento();
		this.prazoResposta = contestacao.getPrazoResposta();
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
}
