package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.Validate;
import org.jspecify.annotations.Nullable;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;

/**
 * Devolução decidida na contestação procedente: valor total ou parcial, motivo codificado e prazos de
 * início e efetivação conforme o motivo (F012, RN008 e RN009).
 */
public final class DevolucaoContestacao implements IObjetoValor {
	public static final String FORA_DO_PRAZO_MODELO = "A devolução deveria ter sido efetivada até %s";

	private final MotivoDevolucao motivo;
	private final BigDecimal valor;
	private final LocalDateTime solicitadaEm;
	private final PrazosDevolucao prazos;
	private final Optional<LocalDateTime> efetivadaEm;

	public DevolucaoContestacao(MotivoDevolucao motivo, BigDecimal valor, LocalDateTime solicitadaEm,
			PrazosDevolucao prazos, Optional<LocalDateTime> efetivadaEm) {
		this.motivo = Objects.requireNonNull(motivo);
		Objects.requireNonNull(valor);
		Validate.isTrue(valor.signum() > 0, "O valor da devolução deve ser positivo");
		Validate.isTrue(valor.stripTrailingZeros().scale() <= 2, "O valor da devolução deve ter no máximo 2 casas decimais");
		this.valor = valor.setScale(2);
		this.solicitadaEm = Objects.requireNonNull(solicitadaEm).truncatedTo(ChronoUnit.SECONDS);
		this.prazos = Objects.requireNonNull(prazos);
		this.efetivadaEm = Objects.requireNonNull(efetivadaEm).map(momento -> momento.truncatedTo(ChronoUnit.SECONDS));
	}

	/** Solicita a devolução, com os prazos calculados pela estratégia do motivo a partir da decisão. */
	public static DevolucaoContestacao solicitar(MotivoDevolucao motivo, BigDecimal valor, LocalDateTime decisao) {
		Objects.requireNonNull(motivo);
		return new DevolucaoContestacao(motivo, valor, decisao, motivo.calcularPrazos(decisao), Optional.empty());
	}

	/** Efetiva a devolução dentro do prazo do motivo (RN009). */
	public DevolucaoContestacao efetivar(LocalDateTime momento) {
		Objects.requireNonNull(momento);
		Validate.validState(!isEfetivada(), "A devolução já foi efetivada");
		if (momento.isAfter(prazos.efetivarAte())) {
			throw new IllegalStateException(FORA_DO_PRAZO_MODELO
					.formatted(prazos.efetivarAte().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))));
		}
		return new DevolucaoContestacao(motivo, valor, solicitadaEm, prazos, Optional.of(momento));
	}

	/** Ainda pendente e dentro do prazo do motivo. */
	public boolean podeEfetivarEm(LocalDateTime momento) {
		return !isEfetivada() && !Objects.requireNonNull(momento).isAfter(prazos.efetivarAte());
	}

	public boolean isEfetivada() {
		return efetivadaEm.isPresent();
	}

	public MotivoDevolucao getMotivo() {
		return motivo;
	}

	public BigDecimal getValor() {
		return valor;
	}

	public LocalDateTime getSolicitadaEm() {
		return solicitadaEm;
	}

	public LocalDateTime getIniciarAte() {
		return prazos.iniciarAte();
	}

	public LocalDateTime getEfetivarAte() {
		return prazos.efetivarAte();
	}

	public Optional<LocalDateTime> getEfetivadaEm() {
		return efetivadaEm;
	}

	@Override
	public boolean equals(@Nullable Object objeto) {
		return objeto instanceof DevolucaoContestacao outra && motivo == outra.motivo && valor.equals(outra.valor)
				&& solicitadaEm.equals(outra.solicitadaEm) && prazos.equals(outra.prazos)
				&& efetivadaEm.equals(outra.efetivadaEm);
	}

	@Override
	public int hashCode() {
		return Objects.hash(motivo, valor, solicitadaEm, prazos, efetivadaEm);
	}
}
