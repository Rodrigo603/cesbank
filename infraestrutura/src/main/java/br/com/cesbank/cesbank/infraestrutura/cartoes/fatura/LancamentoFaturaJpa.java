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

	/** Em contestação (F012): fica na fatura, fora do total e do mínimo. */
	@Column(name = "LFT_SUSPENSO", columnDefinition = "boolean default false not null")
	private boolean suspenso;

	protected LancamentoFaturaJpa() {
	}

	public LancamentoFaturaJpa(TipoLancamentoFatura tipo, LocalDate data, String descricao, BigDecimal valor,
			@Nullable Long compra, boolean suspenso) {
		this.tipo = tipo;
		this.data = data;
		this.descricao = descricao;
		this.valor = valor;
		this.compra = compra;
		this.suspenso = suspenso;
	}

	public boolean isSuspenso() {
		return suspenso;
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
