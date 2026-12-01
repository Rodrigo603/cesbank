package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.Validate;

/**
 * Template method do cálculo de encargos sobre um valor não pago (F011, RN006 e RN007). O esqueleto é o
 * mesmo para o rotativo e para o atraso: uma parcela fixa (como a multa) mais juros mensais proporcionais
 * aos dias, num mês comercial de 30 dias, arredondados em centavos. Cada encargo define a taxa, a parcela
 * fixa e a descrição.
 */
public abstract class EncargoFinanceiro {
	private static final BigDecimal CEM = new BigDecimal("100");
	private static final BigDecimal DIAS_MES = new BigDecimal("30");

	/** Lançamento do encargo, ou vazio se não houver o que cobrar. */
	public final Optional<LancamentoFatura> calcular(BigDecimal base, LocalDate inicio, LocalDate fim,
			LocalDate dataLancamento, CicloFaturamento origem) {
		Objects.requireNonNull(base);
		Objects.requireNonNull(inicio);
		Objects.requireNonNull(fim);
		Objects.requireNonNull(dataLancamento);
		Objects.requireNonNull(origem);
		Validate.isTrue(!fim.isBefore(inicio), "O fim do período de encargos é anterior ao início");
		if (base.signum() <= 0) {
			return Optional.empty();
		}
		var dias = ChronoUnit.DAYS.between(inicio, fim);
		var juros = base.multiply(getTaxaMensal()).multiply(BigDecimal.valueOf(dias))
				.divide(CEM.multiply(DIAS_MES), 10, RoundingMode.HALF_UP);
		var valor = calcularParcelaFixa(base).add(juros).setScale(2, RoundingMode.HALF_UP);
		if (valor.signum() == 0) {
			return Optional.empty();
		}
		return Optional.of(new LancamentoFatura(TipoLancamentoFatura.ENCARGO, dataLancamento,
				descrever(origem, dias), valor, Optional.empty()));
	}

	/** Taxa de juros, em percentual ao mês. */
	protected abstract BigDecimal getTaxaMensal();

	protected abstract String descrever(CicloFaturamento origem, long dias);

	/** Valor cobrado uma vez, independente dos dias. Por padrão, nenhum. */
	protected BigDecimal calcularParcelaFixa(BigDecimal base) {
		return BigDecimal.ZERO;
	}
}
