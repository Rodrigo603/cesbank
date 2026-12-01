package br.com.cesbank.cesbank.infraestrutura.cartoes.compracartao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra.Canal;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartao;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.CartaoCreditoJpa;

import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "CMP_COMPRA_CARTAO")
public class CompraCartaoJpa implements IAgregadoJpa<CompraCartao> {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "CMP_ID", updatable = false)
	private @Nullable Long identificador;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "CCR_ID", updatable = false)
	@NotNull
	private CartaoCreditoJpa cartaoCredito;

	@Column(name = "CMP_AUTORIZACAO", unique = true, updatable = false)
	@NotNull
	@Size(max = AutorizacaoCompraIdentificador.TAMANHO)
	private String autorizacaoCompra;

	@Column(name = "CMP_ESTABELECIMENTO")
	@NotNull
	@Size(max = CompraCartao.ESTABELECIMENTO_TAMANHO)
	private String estabelecimento;

	@Column(name = "CMP_VALOR")
	@NotNull
	private BigDecimal valor;

	@Column(name = "CMP_TAXA_MENSAL")
	@NotNull
	private BigDecimal taxaMensal;

	@Column(name = "CMP_CANAL")
	@Enumerated(EnumType.STRING)
	@NotNull
	private Canal canal;

	@Column(name = "CMP_DATA")
	@NotNull
	private LocalDate dataCompra;

	/** Coleção pequena e sempre exibida com a compra: carregada junto para dispensar sessão aberta. */
	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "PCC_PARCELA_COMPRA", joinColumns = @JoinColumn(name = "CMP_ID"))
	@OrderColumn(name = "PCC_INDICE")
	@Valid
	private List<ParcelaCompraJpa> parcelas = new ArrayList<>();

	/** Protocolo da contestação (F012) que suspendeu a compra da cobrança, se houver. */
	@Column(name = "CMP_CONTESTACAO")
	@Size(max = 15)
	private @Nullable String contestacao;

	protected CompraCartaoJpa() {
	}

	public CompraCartaoJpa(@Nullable Long identificador, CartaoCreditoJpa cartaoCredito, String autorizacaoCompra,
			String estabelecimento, BigDecimal valor, BigDecimal taxaMensal, Canal canal, LocalDate dataCompra,
			List<ParcelaCompraJpa> parcelas, @Nullable String contestacao) {
		this.identificador = identificador;
		this.cartaoCredito = cartaoCredito;
		this.autorizacaoCompra = autorizacaoCompra;
		this.estabelecimento = estabelecimento;
		this.valor = valor;
		this.taxaMensal = taxaMensal;
		this.canal = canal;
		this.dataCompra = dataCompra;
		this.parcelas = new ArrayList<>(parcelas);
		this.contestacao = contestacao;
	}

	public @Nullable String getContestacao() {
		return contestacao;
	}

	public @Nullable Long getIdentificador() {
		return identificador;
	}

	public CartaoCreditoJpa getCartaoCredito() {
		return cartaoCredito;
	}

	public String getAutorizacaoCompra() {
		return autorizacaoCompra;
	}

	public String getEstabelecimento() {
		return estabelecimento;
	}

	public BigDecimal getValor() {
		return valor;
	}

	public BigDecimal getTaxaMensal() {
		return taxaMensal;
	}

	public Canal getCanal() {
		return canal;
	}

	public LocalDate getDataCompra() {
		return dataCompra;
	}

	public List<ParcelaCompraJpa> getParcelas() {
		return parcelas;
	}
}
