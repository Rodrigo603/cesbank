package br.com.cesbank.cesbank.infraestrutura.cartoes.fatura;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.dominio.cartoes.fatura.FormaPagamento;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.PagamentoFatura;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Embeddable
public class PagamentoFaturaJpa {
	@Column(name = "PGF_FORMA")
	@Enumerated(EnumType.STRING)
	@NotNull
	private FormaPagamento forma;

	@Column(name = "PGF_VALOR")
	@NotNull
	private BigDecimal valor;

	@Column(name = "PGF_MOMENTO_REGISTRO")
	@NotNull
	private LocalDateTime momentoRegistro;

	@Column(name = "PGF_RESPONSAVEL")
	@NotNull
	@Size(max = PagamentoFatura.RESPONSAVEL_TAMANHO)
	private String responsavel;

	@Column(name = "PGF_MOMENTO_LIQUIDACAO")
	private @Nullable LocalDateTime momentoLiquidacao;

	protected PagamentoFaturaJpa() {
	}

	public PagamentoFaturaJpa(FormaPagamento forma, BigDecimal valor, LocalDateTime momentoRegistro,
			String responsavel, @Nullable LocalDateTime momentoLiquidacao) {
		this.forma = forma;
		this.valor = valor;
		this.momentoRegistro = momentoRegistro;
		this.responsavel = responsavel;
		this.momentoLiquidacao = momentoLiquidacao;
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

	public @Nullable LocalDateTime getMomentoLiquidacao() {
		return momentoLiquidacao;
	}
}
