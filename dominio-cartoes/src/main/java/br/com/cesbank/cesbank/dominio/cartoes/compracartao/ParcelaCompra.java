package br.com.cesbank.cesbank.dominio.cartoes.compracartao;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.Validate;
import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.dominio.cartoes.fatura.CicloFaturamento;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;

/**
 * Parcela de uma compra, lançada na fatura do seu ciclo (F011, RN003). Uma parcela antecipada já foi paga
 * pelo principal e não entra mais em fatura nem ocupa limite (RN010).
 */
public final class ParcelaCompra implements IObjetoValor {
	public static final int QUANTIDADE_MAXIMA = 12;
	public static final BigDecimal TAXA_MENSAL_MAXIMA = new BigDecimal("20.00");
	public static final String QUANTIDADE_MAXIMA_EXCEDIDA = "Uma compra pode ser parcelada em no máximo "
			+ QUANTIDADE_MAXIMA + " parcelas";
	public static final String QUANTIDADE_MINIMA = "Uma compra deve ter ao menos 1 parcela";

	private static final BigDecimal CEM = new BigDecimal("100");
	private static final BigDecimal CENTAVO = new BigDecimal("0.01");

	private final int numero;
	private final int quantidade;
	private final BigDecimal valor;
	private final BigDecimal principal;
	private final BigDecimal encargos;
	private final CicloFaturamento ciclo;
	private final Optional<LocalDate> antecipadaEm;

	public ParcelaCompra(int numero, int quantidade, BigDecimal principal, BigDecimal encargos,
			CicloFaturamento ciclo) {
		this(numero, quantidade, principal, encargos, ciclo, Optional.empty());
	}

	public ParcelaCompra(int numero, int quantidade, BigDecimal principal, BigDecimal encargos,
			CicloFaturamento ciclo, Optional<LocalDate> antecipadaEm) {
		validarQuantidade(quantidade);
		Validate.isTrue(numero >= 1 && numero <= quantidade, "Número de parcela inválido: %s de %s", numero,
				quantidade);
		this.numero = numero;
		this.quantidade = quantidade;
		this.principal = emCentavos(principal, "O principal da parcela");
		this.encargos = emCentavos(encargos, "Os encargos da parcela");
		Validate.isTrue(this.principal.signum() > 0, "O principal da parcela deve ser positivo");
		this.valor = this.principal.add(this.encargos);
		this.ciclo = Objects.requireNonNull(ciclo);
		this.antecipadaEm = Objects.requireNonNull(antecipadaEm);
	}

	/** A mesma parcela, paga antecipadamente na data informada. */
	public ParcelaCompra antecipar(LocalDate data) {
		Objects.requireNonNull(data);
		Validate.validState(!isAntecipada(), "A parcela %s já foi antecipada", numero);
		return new ParcelaCompra(numero, quantidade, principal, encargos, ciclo, Optional.of(data));
	}

	public boolean isAntecipada() {
		return antecipadaEm.isPresent();
	}

	public Optional<LocalDate> getAntecipadaEm() {
		return antecipadaEm;
	}

	static void validarQuantidade(int quantidade) {
		Validate.isTrue(quantidade >= 1, QUANTIDADE_MINIMA);
		Validate.isTrue(quantidade <= QUANTIDADE_MAXIMA, QUANTIDADE_MAXIMA_EXCEDIDA);
	}

	static BigDecimal emCentavos(@Nullable BigDecimal valor, String descricao) {
		Validate.isTrue(valor != null, "%s é obrigatório", descricao);
		Objects.requireNonNull(valor);
		Validate.isTrue(valor.signum() >= 0, "%s não pode ser negativo", descricao);
		Validate.isTrue(valor.stripTrailingZeros().scale() <= 2, "%s deve ter no máximo 2 casas decimais",
				descricao);
		return valor.setScale(2);
	}

	public static BigDecimal validarTaxa(@Nullable BigDecimal taxaMensal) {
		var taxa = emCentavos(Objects.requireNonNullElse(taxaMensal, BigDecimal.ZERO), "A taxa mensal");
		Validate.isTrue(taxa.compareTo(TAXA_MENSAL_MAXIMA) <= 0, "A taxa mensal não pode passar de %s por cento",
				TAXA_MENSAL_MAXIMA);
		return taxa;
	}

	/**
	 * Gera as parcelas de uma compra a partir do ciclo da compra. Sem taxa (ou à vista), as parcelas são
	 * iguais e os centavos que sobram vão para as primeiras. Com taxa mensal, usa a tabela Price, e a
	 * última parcela absorve o arredondamento.
	 */
	public static List<ParcelaCompra> gerar(BigDecimal valor, int quantidade, BigDecimal taxaMensal,
			CicloFaturamento primeiroCiclo) {
		var total = emCentavos(valor, "O valor da compra");
		Validate.isTrue(total.signum() > 0, "O valor da compra deve ser positivo");
		validarQuantidade(quantidade);
		var taxa = validarTaxa(taxaMensal);
		Objects.requireNonNull(primeiroCiclo);

		return taxa.signum() == 0 || quantidade == 1 ? gerarSemJuros(total, quantidade, primeiroCiclo)
				: gerarPrice(total, quantidade, taxa, primeiroCiclo);
	}

	private static List<ParcelaCompra> gerarSemJuros(BigDecimal total, int quantidade, CicloFaturamento ciclo) {
		var base = total.divide(BigDecimal.valueOf(quantidade), 2, RoundingMode.DOWN);
		var sobra = total.subtract(base.multiply(BigDecimal.valueOf(quantidade)));
		var centavosQueSobram = sobra.divide(CENTAVO).intValueExact();
		var parcelas = new ArrayList<ParcelaCompra>();
		for (var i = 0; i < quantidade; i++) {
			var principal = i < centavosQueSobram ? base.add(CENTAVO) : base;
			parcelas.add(new ParcelaCompra(i + 1, quantidade, principal, BigDecimal.ZERO, ciclo.avancar(i)));
		}
		return List.copyOf(parcelas);
	}

	private static List<ParcelaCompra> gerarPrice(BigDecimal total, int quantidade, BigDecimal taxaPercentual,
			CicloFaturamento ciclo) {
		var contexto = MathContext.DECIMAL64;
		var taxa = taxaPercentual.divide(CEM, contexto);
		var fator = BigDecimal.ONE.add(taxa).pow(quantidade, contexto);
		var prestacao = total.multiply(taxa).multiply(fator).divide(fator.subtract(BigDecimal.ONE), contexto)
				.setScale(2, RoundingMode.HALF_UP);

		var parcelas = new ArrayList<ParcelaCompra>();
		var saldo = total;
		for (var i = 0; i < quantidade; i++) {
			var encargos = saldo.multiply(taxa).setScale(2, RoundingMode.HALF_UP);
			var ultima = i == quantidade - 1;
			var principal = ultima ? saldo : prestacao.subtract(encargos);
			parcelas.add(new ParcelaCompra(i + 1, quantidade, principal, encargos, ciclo.avancar(i)));
			saldo = saldo.subtract(principal);
		}
		return List.copyOf(parcelas);
	}

	public int getNumero() {
		return numero;
	}

	public int getQuantidade() {
		return quantidade;
	}

	public BigDecimal getValor() {
		return valor;
	}

	public BigDecimal getPrincipal() {
		return principal;
	}

	public BigDecimal getEncargos() {
		return encargos;
	}

	public CicloFaturamento getCiclo() {
		return ciclo;
	}

	@Override
	public boolean equals(@Nullable Object objeto) {
		if (this == objeto) {
			return true;
		}
		if (objeto == null || getClass() != objeto.getClass()) {
			return false;
		}
		var outra = (ParcelaCompra) objeto;
		return numero == outra.numero && quantidade == outra.quantidade && principal.equals(outra.principal)
				&& encargos.equals(outra.encargos) && ciclo.equals(outra.ciclo) && antecipadaEm.equals(outra.antecipadaEm);
	}

	@Override
	public int hashCode() {
		return Objects.hash(numero, quantidade, principal, encargos, ciclo, antecipadaEm);
	}
}
