package br.com.cesbank.cesbank.dominio.cartoes.compracartao;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.apache.commons.lang3.Validate;
import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.dominio.cartoes.fatura.CicloFaturamento;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;

/** Uma das opções mostradas na simulação de parcelamento (F011, RN003). */
public final class OpcaoParcelamento implements IObjetoValor {
	private final int quantidade;
	private final BigDecimal valorParcela;
	private final BigDecimal total;
	private final BigDecimal encargos;

	public OpcaoParcelamento(List<ParcelaCompra> parcelas) {
		Objects.requireNonNull(parcelas);
		Validate.notEmpty(parcelas, "A opção de parcelamento precisa de parcelas");
		var primeira = parcelas.getFirst();
		this.quantidade = primeira.getQuantidade();
		this.valorParcela = primeira.getValor();
		this.total = parcelas.stream().map(ParcelaCompra::getValor).reduce(BigDecimal.ZERO, BigDecimal::add);
		this.encargos = parcelas.stream().map(ParcelaCompra::getEncargos).reduce(BigDecimal.ZERO,
				BigDecimal::add);
	}

	public static List<OpcaoParcelamento> simular(BigDecimal valor, BigDecimal taxaMensal,
			CicloFaturamento ciclo) {
		var opcoes = new ArrayList<OpcaoParcelamento>();
		for (var quantidade = 1; quantidade <= ParcelaCompra.QUANTIDADE_MAXIMA; quantidade++) {
			opcoes.add(new OpcaoParcelamento(ParcelaCompra.gerar(valor, quantidade, taxaMensal, ciclo)));
		}
		return List.copyOf(opcoes);
	}

	public int getQuantidade() {
		return quantidade;
	}

	public BigDecimal getValorParcela() {
		return valorParcela;
	}

	public BigDecimal getTotal() {
		return total;
	}

	public BigDecimal getEncargos() {
		return encargos;
	}

	@Override
	public boolean equals(@Nullable Object objeto) {
		if (this == objeto) {
			return true;
		}
		if (objeto == null || getClass() != objeto.getClass()) {
			return false;
		}
		var outra = (OpcaoParcelamento) objeto;
		return quantidade == outra.quantidade && valorParcela.equals(outra.valorParcela)
				&& total.equals(outra.total);
	}

	@Override
	public int hashCode() {
		return Objects.hash(quantidade, valorParcela, total);
	}
}
