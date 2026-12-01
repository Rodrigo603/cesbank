package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

import org.apache.commons.lang3.Validate;
import org.jspecify.annotations.Nullable;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;

/** Registro de uma mudança de situação da fatura, com data, hora (em segundos) e responsável (F011, RN011). */
public final class MudancaSituacaoFatura implements IObjetoValor {
	public static final int RESPONSAVEL_TAMANHO = 50;

	private final SituacaoFatura situacao;
	private final LocalDateTime momento;
	private final String responsavel;

	public MudancaSituacaoFatura(SituacaoFatura situacao, LocalDateTime momento, String responsavel) {
		this.situacao = Objects.requireNonNull(situacao);
		this.momento = Objects.requireNonNull(momento).truncatedTo(ChronoUnit.SECONDS);
		this.responsavel = Validate.notBlank(responsavel, "Informe o responsável pela mudança de situação").strip();
		Validate.isTrue(this.responsavel.length() <= RESPONSAVEL_TAMANHO,
				"O responsável deve ter no máximo %s caracteres", RESPONSAVEL_TAMANHO);
	}

	public SituacaoFatura getSituacao() {
		return situacao;
	}

	public LocalDateTime getMomento() {
		return momento;
	}

	public String getResponsavel() {
		return responsavel;
	}

	@Override
	public boolean equals(@Nullable Object objeto) {
		return objeto instanceof MudancaSituacaoFatura outra && situacao == outra.situacao
				&& momento.equals(outra.momento) && responsavel.equals(outra.responsavel);
	}

	@Override
	public int hashCode() {
		return Objects.hash(situacao, momento, responsavel);
	}
}
