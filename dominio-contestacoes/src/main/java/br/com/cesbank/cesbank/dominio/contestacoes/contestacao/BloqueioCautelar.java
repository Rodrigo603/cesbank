package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.Validate;
import org.jspecify.annotations.Nullable;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;

/**
 * Valor retido na conta que recebeu a transação contestada com indício de fraude. Fica fora do saldo
 * disponível dessa conta até a decisão (F012, RN005).
 */
public final class BloqueioCautelar implements IObjetoValor {
	private final BigDecimal valor;
	private final LocalDateTime bloqueadoEm;
	private final Optional<LocalDateTime> liberadoEm;

	public BloqueioCautelar(BigDecimal valor, LocalDateTime bloqueadoEm, Optional<LocalDateTime> liberadoEm) {
		Objects.requireNonNull(valor);
		Validate.isTrue(valor.signum() > 0, "O valor bloqueado deve ser positivo");
		this.valor = valor.setScale(2);
		this.bloqueadoEm = Objects.requireNonNull(bloqueadoEm).truncatedTo(ChronoUnit.SECONDS);
		this.liberadoEm = Objects.requireNonNull(liberadoEm).map(m -> m.truncatedTo(ChronoUnit.SECONDS));
	}

	public BloqueioCautelar liberar(LocalDateTime momento) {
		Objects.requireNonNull(momento);
		Validate.validState(!isLiberado(), "O bloqueio cautelar já foi liberado");
		return new BloqueioCautelar(valor, bloqueadoEm, Optional.of(momento));
	}

	public boolean isLiberado() {
		return liberadoEm.isPresent();
	}

	public BigDecimal getValor() {
		return valor;
	}

	public LocalDateTime getBloqueadoEm() {
		return bloqueadoEm;
	}

	public Optional<LocalDateTime> getLiberadoEm() {
		return liberadoEm;
	}

	@Override
	public boolean equals(@Nullable Object objeto) {
		return objeto instanceof BloqueioCautelar outro && valor.equals(outro.valor)
				&& bloqueadoEm.equals(outro.bloqueadoEm) && liberadoEm.equals(outro.liberadoEm);
	}

	@Override
	public int hashCode() {
		return Objects.hash(valor, bloqueadoEm, liberadoEm);
	}
}
