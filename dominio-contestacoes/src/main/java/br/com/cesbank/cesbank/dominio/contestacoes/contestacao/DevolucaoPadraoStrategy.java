package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Demais motivos (MD06 e FR01): iniciar em até 72 horas depois da conclusão da análise e efetivar em até 6
 * horas depois de iniciada.
 */
public final class DevolucaoPadraoStrategy implements IPrazoDevolucaoStrategy {
	public static final long HORAS_PARA_INICIAR = 72;
	public static final long HORAS_PARA_EFETIVAR = 6;

	@Override
	public PrazosDevolucao calcular(LocalDateTime referencia) {
		Objects.requireNonNull(referencia);
		var iniciarAte = referencia.plusHours(HORAS_PARA_INICIAR);
		return new PrazosDevolucao(iniciarAte, iniciarAte.plusHours(HORAS_PARA_EFETIVAR));
	}
}
