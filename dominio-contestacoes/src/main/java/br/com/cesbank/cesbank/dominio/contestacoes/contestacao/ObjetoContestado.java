package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

import org.apache.commons.lang3.Validate;
import org.jspecify.annotations.Nullable;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;

/**
 * A transação ou compra contestada, como o contexto de origem a descreve: referência, titular, descrição,
 * valor e data (F012, RN002 e RN003).
 */
public final class ObjetoContestado implements IObjetoValor {
	public static final int REFERENCIA_TAMANHO = 50;
	public static final int DESCRICAO_TAMANHO = 150;

	private final TipoObjetoContestado tipo;
	private final String referencia;
	private final String titular;
	private final String descricao;
	private final BigDecimal valor;
	private final LocalDate data;

	public ObjetoContestado(TipoObjetoContestado tipo, String referencia, String titular, String descricao,
			BigDecimal valor, LocalDate data) {
		this.tipo = Objects.requireNonNull(tipo);
		this.referencia = Validate.notBlank(referencia, "Informe a transação contestada").strip();
		Validate.isTrue(this.referencia.length() <= REFERENCIA_TAMANHO, "Referência da transação muito longa");
		this.titular = Validate.notBlank(titular, "Informe o titular da transação").strip();
		this.descricao = Validate.notBlank(descricao, "Informe a descrição da transação").strip();
		Validate.isTrue(this.descricao.length() <= DESCRICAO_TAMANHO, "A descrição deve ter no máximo %s caracteres",
				DESCRICAO_TAMANHO);
		Objects.requireNonNull(valor);
		Validate.isTrue(valor.signum() > 0, "O valor contestado deve ser positivo");
		Validate.isTrue(valor.stripTrailingZeros().scale() <= 2,
				"O valor contestado deve ter no máximo 2 casas decimais");
		this.valor = valor.setScale(2);
		this.data = Objects.requireNonNull(data);
	}

	public TipoObjetoContestado getTipo() {
		return tipo;
	}

	public String getReferencia() {
		return referencia;
	}

	public String getTitular() {
		return titular;
	}

	public String getDescricao() {
		return descricao;
	}

	public BigDecimal getValor() {
		return valor;
	}

	public LocalDate getData() {
		return data;
	}

	@Override
	public boolean equals(@Nullable Object objeto) {
		return objeto instanceof ObjetoContestado outro && tipo == outro.tipo && referencia.equals(outro.referencia)
				&& titular.equals(outro.titular) && descricao.equals(outro.descricao) && valor.equals(outro.valor)
				&& data.equals(outro.data);
	}

	@Override
	public int hashCode() {
		return Objects.hash(tipo, referencia, titular, descricao, valor, data);
	}
}
