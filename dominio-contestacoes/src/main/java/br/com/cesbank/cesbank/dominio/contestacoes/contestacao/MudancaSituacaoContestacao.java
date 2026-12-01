package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

import org.apache.commons.lang3.Validate;
import org.jspecify.annotations.Nullable;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;

/** Registro de uma mudança de situação da ocorrência: data, hora, responsável e detalhe (F012, RN007). */
public final class MudancaSituacaoContestacao implements IObjetoValor {
	public static final int RESPONSAVEL_TAMANHO = 50;
	public static final int DETALHE_TAMANHO = 500;

	private final SituacaoContestacao situacao;
	private final LocalDateTime momento;
	private final String responsavel;
	private final String detalhe;

	public MudancaSituacaoContestacao(SituacaoContestacao situacao, LocalDateTime momento, String responsavel,
			String detalhe) {
		this.situacao = Objects.requireNonNull(situacao);
		this.momento = Objects.requireNonNull(momento).truncatedTo(ChronoUnit.SECONDS);
		this.responsavel = Validate.notBlank(responsavel, "Informe o responsável pela mudança").strip();
		Validate.isTrue(this.responsavel.length() <= RESPONSAVEL_TAMANHO, "Responsável muito longo");
		this.detalhe = Objects.requireNonNull(detalhe).strip();
		Validate.isTrue(this.detalhe.length() <= DETALHE_TAMANHO, "O detalhe deve ter no máximo %s caracteres",
				DETALHE_TAMANHO);
	}

	public SituacaoContestacao getSituacao() {
		return situacao;
	}

	public LocalDateTime getMomento() {
		return momento;
	}

	public String getResponsavel() {
		return responsavel;
	}

	public String getDetalhe() {
		return detalhe;
	}

	@Override
	public boolean equals(@Nullable Object objeto) {
		return objeto instanceof MudancaSituacaoContestacao outra && situacao == outra.situacao
				&& momento.equals(outra.momento) && responsavel.equals(outra.responsavel)
				&& detalhe.equals(outra.detalhe);
	}

	@Override
	public int hashCode() {
		return Objects.hash(situacao, momento, responsavel, detalhe);
	}
}
