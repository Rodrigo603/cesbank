package br.com.cesbank.cesbank.infraestrutura.cartoes.fatura;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.dominio.cartoes.fatura.LancamentoFatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.TipoLancamentoFatura;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Embeddable
public class LancamentoFaturaJpa {
	@Column(name = "LFT_TIPO")
	@Enumerated(EnumType.STRING)
	@NotNull
	private TipoLancamentoFatura tipo;

	@Column(name = "LFT_DATA")
	@NotNull
	private LocalDate data;

	@Column(name = "LFT_DESCRICAO")
	@NotNull
	@Size(max = LancamentoFatura.DESCRICAO_TAMANHO)
	private String descricao;

	@Column(name = "LFT_VALOR")
	@NotNull
	private BigDecimal valor;

	/** Compra de origem do lançamento, quando houver (a contestação da F012 vai usar). */
	@Column(name = "CMP_ID")
	private @Nullable Long compra;

	protected LancamentoFaturaJpa() {
	}

	public LancamentoFaturaJpa(TipoLancamentoFatura tipo, LocalDate data, String descricao, BigDecimal valor,
			@Nullable Long compra) {
		this.tipo = tipo;
		this.data = data;
		this.descricao = descricao;
		this.valor = valor;
		this.compra = compra;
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

	public @Nullable Long getCompra() {
		return compra;
	}
}
