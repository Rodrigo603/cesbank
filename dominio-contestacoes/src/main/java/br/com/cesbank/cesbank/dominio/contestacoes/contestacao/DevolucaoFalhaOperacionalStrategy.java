package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.time.LocalDateTime;
import java.util.Objects;

/** Falha operacional da instituição (BE08): efetivar em até 48 horas a partir da identificação da falha. */
public final class DevolucaoFalhaOperacionalStrategy implements IPrazoDevolucaoStrategy {
	public static final long HORAS_PARA_EFETIVAR = 48;

	@Override
	public PrazosDevolucao calcular(LocalDateTime referencia) {
		Objects.requireNonNull(referencia);
		var limite = referencia.plusHours(HORAS_PARA_EFETIVAR);
		return new PrazosDevolucao(limite, limite);
	}
}
