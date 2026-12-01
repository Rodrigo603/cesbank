package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.Validate;
import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartao;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.ParcelaCompra;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;

/**
 * Lançamento da fatura: compra à vista, parcela, encargo, tarifa ou crédito por estorno (F011, RN002).
 * O crédito tem valor negativo; os demais, positivo.
 */
public final class LancamentoFatura implements IObjetoValor {
	public static final int DESCRICAO_TAMANHO = 150;
	public static final Comparator<LancamentoFatura> ORDEM = Comparator.comparing(LancamentoFatura::getData)
			.thenComparing(LancamentoFatura::getDescricao);

	private final TipoLancamentoFatura tipo;
	private final LocalDate data;
	private final String descricao;
	private final BigDecimal valor;
	private final Optional<CompraCartaoIdentificador> compra;
	private final boolean suspenso;
	private final boolean retomado;

	public LancamentoFatura(TipoLancamentoFatura tipo, LocalDate data, String descricao, BigDecimal valor,
			Optional<CompraCartaoIdentificador> compra) {
		this(tipo, data, descricao, valor, compra, false, false);
	}

	public LancamentoFatura(TipoLancamentoFatura tipo, LocalDate data, String descricao, BigDecimal valor,
			Optional<CompraCartaoIdentificador> compra, boolean suspenso) {
		this(tipo, data, descricao, valor, compra, suspenso, false);
	}

	/**
	 * O lançamento suspenso está em contestação (F012): fica na fatura, mas fora do total e do mínimo. Depois
	 * da decisão, ele é retomado: a cobrança passa para a fatura aberta e ele continua fora desta.
	 */
	public LancamentoFatura(TipoLancamentoFatura tipo, LocalDate data, String descricao, BigDecimal valor,
			Optional<CompraCartaoIdentificador> compra, boolean suspenso, boolean retomado) {
		this.tipo = Objects.requireNonNull(tipo);
		this.data = Objects.requireNonNull(data);
		this.descricao = Validate.notBlank(descricao, "Informe a descrição do lançamento").strip();
		Validate.isTrue(this.descricao.length() <= DESCRICAO_TAMANHO,
				"A descrição do lançamento deve ter no máximo %s caracteres", DESCRICAO_TAMANHO);
		Objects.requireNonNull(valor);
		Validate.isTrue(valor.stripTrailingZeros().scale() <= 2, "O valor do lançamento deve ter no máximo 2 casas decimais");
		this.valor = valor.setScale(2);
		Validate.isTrue(tipo.isCredito() ? this.valor.signum() < 0 : this.valor.signum() > 0,
				tipo.isCredito() ? "O crédito deve ter valor negativo" : "O lançamento deve ter valor positivo");
		this.compra = Objects.requireNonNull(compra);
		Validate.isTrue(tipo != TipoLancamentoFatura.COMPRA || compra.isPresent(),
				"O lançamento de compra precisa indicar a compra");
		Validate.isTrue(!suspenso || compra.isPresent(), "Só lançamentos de compra são suspensos por contestação");
		this.suspenso = suspenso;
		Validate.isTrue(!retomado || suspenso, "Só um lançamento suspenso pode ser retomado");
		this.retomado = retomado;
	}

	public LancamentoFatura suspender() {
		return new LancamentoFatura(tipo, data, descricao, valor, compra, true, false);
	}

	public LancamentoFatura retomar() {
		Validate.validState(suspenso && !retomado, "Só um lançamento suspenso pode ser retomado");
		return new LancamentoFatura(tipo, data, descricao, valor, compra, true, true);
	}

	public boolean isRetomado() {
		return retomado;
	}

	public boolean isSuspenso() {
		return suspenso;
	}

	public boolean isDaCompra(CompraCartaoIdentificador identificador) {
		return compra.filter(identificador::equals).isPresent();
	}

	/** Lançamento de uma parcela; a compra à vista aparece só com o nome do estabelecimento. */
	public static LancamentoFatura daParcela(CompraCartao compra, ParcelaCompra parcela) {
		Objects.requireNonNull(compra);
		Objects.requireNonNull(parcela);
		var descricao = parcela.getQuantidade() == 1 ? compra.getEstabelecimento()
				: "%s, parcela %d de %d".formatted(compra.getEstabelecimento(), parcela.getNumero(),
						parcela.getQuantidade());
		return new LancamentoFatura(TipoLancamentoFatura.COMPRA, compra.getDataCompra(), descricao,
				parcela.getValor(), compra.getIdentificador(), compra.isContestada());
	}

	/** O que ficou sem pagar na fatura anterior, lançado na data do vencimento dela (RN006). */
	public static LancamentoFatura saldoRemanescente(Fatura anterior, BigDecimal valor) {
		Objects.requireNonNull(anterior);
		return new LancamentoFatura(TipoLancamentoFatura.SALDO_REMANESCENTE, anterior.getDataVencimento(),
				"Saldo remanescente da fatura " + anterior.getCiclo().getDescricao(), valor, Optional.empty());
	}

	public TipoLancamentoFatura getTipo() {
		return tipo;
	}

	public LocalDate getData() {
		return data;
	}

	public String getDescricao() {
		return descricao;
	}

	public BigDecimal getValor() {
		return valor;
	}

	public Optional<CompraCartaoIdentificador> getCompra() {
		return compra;
	}

	@Override
	public boolean equals(@Nullable Object objeto) {
		return objeto instanceof LancamentoFatura outro && tipo == outro.tipo && data.equals(outro.data)
				&& descricao.equals(outro.descricao) && valor.equals(outro.valor) && compra.equals(outro.compra)
				&& suspenso == outro.suspenso && retomado == outro.retomado;
	}

	@Override
	public int hashCode() {
		return Objects.hash(tipo, data, descricao, valor, compra, suspenso, retomado);
	}
}
