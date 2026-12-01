package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.Validate;
import org.jspecify.annotations.Nullable;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;

/**
 * Pagamento da fatura. Fica em processamento até a liquidação, no dia seguinte ao registro, como a
 * compensação de um boleto; só então reduz o saldo e recompõe o limite (F011, RN005 e RN008).
 */
public final class PagamentoFatura implements IObjetoValor {
	public static final int DIAS_PARA_LIQUIDACAO = 1;
	public static final int RESPONSAVEL_TAMANHO = 50;

	private final FormaPagamento forma;
	private final BigDecimal valor;
	private final LocalDateTime momentoRegistro;
	private final String responsavel;
	private final Optional<LocalDateTime> momentoLiquidacao;

	public PagamentoFatura(FormaPagamento forma, BigDecimal valor, LocalDateTime momentoRegistro, String responsavel,
			Optional<LocalDateTime> momentoLiquidacao) {
		this.forma = Objects.requireNonNull(forma);
		Objects.requireNonNull(valor);
		Validate.isTrue(valor.signum() > 0, "O valor do pagamento deve ser positivo");
		Validate.isTrue(valor.stripTrailingZeros().scale() <= 2,
				"O valor do pagamento deve ter no máximo 2 casas decimais");
		this.valor = valor.setScale(2);
		this.momentoRegistro = Objects.requireNonNull(momentoRegistro).truncatedTo(ChronoUnit.SECONDS);
		this.responsavel = Validate.notBlank(responsavel, "Informe quem fez o pagamento").strip();
		Validate.isTrue(this.responsavel.length() <= RESPONSAVEL_TAMANHO,
				"O responsável deve ter no máximo %s caracteres", RESPONSAVEL_TAMANHO);
		this.momentoLiquidacao = Objects.requireNonNull(momentoLiquidacao)
				.map(momento -> momento.truncatedTo(ChronoUnit.SECONDS));
		this.momentoLiquidacao.ifPresent(momento -> Validate.isTrue(!momento.isBefore(this.momentoRegistro),
				"A liquidação não pode ser anterior ao pagamento"));
	}

	public boolean isLiquidado() {
		return momentoLiquidacao.isPresent();
	}

	public LocalDate getDataPrevistaLiquidacao() {
		return momentoRegistro.toLocalDate().plusDays(DIAS_PARA_LIQUIDACAO);
	}

	public boolean podeLiquidarEm(LocalDateTime momento) {
		return !isLiquidado() && !momento.toLocalDate().isBefore(getDataPrevistaLiquidacao());
	}

	public PagamentoFatura liquidar(LocalDateTime momento) {
		Validate.validState(!isLiquidado(), "O pagamento já foi liquidado");
		return new PagamentoFatura(forma, valor, momentoRegistro, responsavel, Optional.of(momento));
	}

	public FormaPagamento getForma() {
		return forma;
	}

	public BigDecimal getValor() {
		return valor;
	}

	public LocalDateTime getMomentoRegistro() {
		return momentoRegistro;
	}

	public String getResponsavel() {
		return responsavel;
	}

	public Optional<LocalDateTime> getMomentoLiquidacao() {
		return momentoLiquidacao;
	}

	@Override
	public boolean equals(@Nullable Object objeto) {
		return objeto instanceof PagamentoFatura outro && forma == outro.forma && valor.equals(outro.valor)
				&& momentoRegistro.equals(outro.momentoRegistro) && responsavel.equals(outro.responsavel)
				&& momentoLiquidacao.equals(outro.momentoLiquidacao);
	}

	@Override
	public int hashCode() {
		return Objects.hash(forma, valor, momentoRegistro, responsavel, momentoLiquidacao);
	}
}
