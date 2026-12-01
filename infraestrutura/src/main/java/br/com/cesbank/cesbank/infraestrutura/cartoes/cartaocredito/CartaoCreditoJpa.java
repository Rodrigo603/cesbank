package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito;

import java.math.BigDecimal;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.Situacao;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;

import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Persistência provisória do cartão da F010, criada pela F011 para que as compras e a demonstração
 * funcionem. Grava só o que o construtor e a situação do cartão precisam.
 */
@Entity
@Table(name = "CCR_CARTAO_CREDITO")
public class CartaoCreditoJpa implements IAgregadoJpa<CartaoCredito> {
	@Id
	@Column(name = "CCR_ID", updatable = false)
	@NotNull
	@Size(max = CartaoCreditoIdentificador.TAMANHO)
	private String identificador;

	@Column(name = "CCR_TITULAR")
	@NotNull
	@Size(max = 50)
	private String titular;

	@Column(name = "CCR_CONTA")
	@NotNull
	@Size(max = 30)
	private String conta;

	@Column(name = "CCR_CRITERIO_EMISSAO")
	@NotNull
	@Size(max = 200)
	private String criterioEmissao;

	@Column(name = "CCR_SITUACAO")
	@Enumerated(EnumType.STRING)
	@NotNull
	private Situacao situacao;

	@Column(name = "CCR_VALIDADE")
	@NotNull
	@Size(max = 7)
	private String validade;

	@Column(name = "CCR_LIMITE_TOTAL")
	@NotNull
	private BigDecimal limiteTotal;

	@Column(name = "CCR_LIMITE_PRESENCIAL")
	@NotNull
	private BigDecimal limitePresencial;

	@Column(name = "CCR_LIMITE_NAO_PRESENCIAL")
	@NotNull
	private BigDecimal limiteNaoPresencial;

	@Column(name = "CCR_LIMITE_APROXIMACAO")
	@NotNull
	private BigDecimal limiteAproximacao;

	protected CartaoCreditoJpa() {
	}

	public CartaoCreditoJpa(String identificador, String titular, String conta, String criterioEmissao,
			Situacao situacao, String validade, BigDecimal limiteTotal, BigDecimal limitePresencial,
			BigDecimal limiteNaoPresencial, BigDecimal limiteAproximacao) {
		this.identificador = identificador;
		this.titular = titular;
		this.conta = conta;
		this.criterioEmissao = criterioEmissao;
		this.situacao = situacao;
		this.validade = validade;
		this.limiteTotal = limiteTotal;
		this.limitePresencial = limitePresencial;
		this.limiteNaoPresencial = limiteNaoPresencial;
		this.limiteAproximacao = limiteAproximacao;
	}

	public String getIdentificador() {
		return identificador;
	}

	public String getTitular() {
		return titular;
	}

	public String getConta() {
		return conta;
	}

	public String getCriterioEmissao() {
		return criterioEmissao;
	}

	public Situacao getSituacao() {
		return situacao;
	}

	public String getValidade() {
		return validade;
	}

	public BigDecimal getLimiteTotal() {
		return limiteTotal;
	}

	public BigDecimal getLimitePresencial() {
		return limitePresencial;
	}

	public BigDecimal getLimiteNaoPresencial() {
		return limiteNaoPresencial;
	}

	public BigDecimal getLimiteAproximacao() {
		return limiteAproximacao;
	}
}
