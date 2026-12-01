package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.util.Objects;
import java.util.Set;

/** Situações da ocorrência e as transições previstas (F012, RN007). */
public enum SituacaoContestacao {
	ABERTA, EM_ANALISE, PROCEDENTE, IMPROCEDENTE, ENCERRADA;

	public boolean podeMudarPara(SituacaoContestacao nova) {
		Objects.requireNonNull(nova);
		var permitidas = switch (this) {
		case ABERTA -> Set.of(EM_ANALISE);
		case EM_ANALISE -> Set.of(PROCEDENTE, IMPROCEDENTE);
		case PROCEDENTE, IMPROCEDENTE -> Set.of(ENCERRADA);
		case ENCERRADA -> Set.<SituacaoContestacao>of();
		};
		return permitidas.contains(nova);
	}

	/** Uma ocorrência está em aberto enquanto não for encerrada (RN004). */
	public boolean isEmAberto() {
		return this != ENCERRADA;
	}
}
