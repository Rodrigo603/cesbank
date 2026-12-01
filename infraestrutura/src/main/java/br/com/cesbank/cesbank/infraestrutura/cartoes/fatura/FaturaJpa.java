package br.com.cesbank.cesbank.infraestrutura.cartoes.fatura;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.dominio.cartoes.fatura.CicloFaturamento;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.Fatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.SituacaoFatura;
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
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Fatura gravada. Situação, total, mínimo e saldo devedor são derivados do agregado e ficam gravados
 * para as consultas e somas feitas no banco.
 */
@Entity
@Table(name = "FAT_FATURA", uniqueConstraints = @UniqueConstraint(columnNames = { "CCR_ID", "FAT_CICLO" }))
public class FaturaJpa implements IAgregadoJpa<Fatura> {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "FAT_ID", updatable = false)
	private @Nullable Long identificador;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "CCR_ID", updatable = false)
	@NotNull
	private CartaoCreditoJpa cartaoCredito;

	@Column(name = "FAT_CICLO", updatable = false)
	@NotNull
	@Size(max = CicloFaturamento.TAMANHO)
	private String ciclo;

	@Column(name = "FAT_SITUACAO")
	@Enumerated(EnumType.STRING)
	@NotNull
	private SituacaoFatura situacao;

	@Column(name = "FAT_VALOR_TOTAL")
	@NotNull
	private BigDecimal valorTotal;

	@Column(name = "FAT_VALOR_MINIMO")
	@NotNull
	private BigDecimal valorMinimo;

	@Column(name = "FAT_SALDO_DEVEDOR")
	@NotNull
	private BigDecimal saldoDevedor;

	/** Saldo levado para a fatura seguinte (RN006); vazio enquanto não foi transferido. */
	@Column(name = "FAT_SALDO_TRANSFERIDO")
	private @Nullable BigDecimal saldoTransferido;

	/** A fatura em atraso que bloqueou o cartão, para só desfazer o próprio bloqueio (RN009). */
	@Column(name = "FAT_BLOQUEOU_CARTAO", columnDefinition = "boolean default false not null")
	private boolean bloqueouCartao;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "LFT_LANCAMENTO_FATURA", joinColumns = @JoinColumn(name = "FAT_ID"))
	@OrderColumn(name = "LFT_INDICE")
	@Valid
	private List<LancamentoFaturaJpa> lancamentos = new ArrayList<>();

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "HFT_HISTORICO_FATURA", joinColumns = @JoinColumn(name = "FAT_ID"))
	@OrderColumn(name = "HFT_INDICE")
	@Valid
	private List<MudancaSituacaoFaturaJpa> historico = new ArrayList<>();

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "PGF_PAGAMENTO_FATURA", joinColumns = @JoinColumn(name = "FAT_ID"))
	@OrderColumn(name = "PGF_INDICE")
	@Valid
	private List<PagamentoFaturaJpa> pagamentos = new ArrayList<>();

	protected FaturaJpa() {
	}

	public FaturaJpa(@Nullable Long identificador, CartaoCreditoJpa cartaoCredito, String ciclo,
			SituacaoFatura situacao, BigDecimal valorTotal, BigDecimal valorMinimo, BigDecimal saldoDevedor,
			@Nullable BigDecimal saldoTransferido, boolean bloqueouCartao, List<LancamentoFaturaJpa> lancamentos,
			List<MudancaSituacaoFaturaJpa> historico, List<PagamentoFaturaJpa> pagamentos) {
		this.identificador = identificador;
		this.cartaoCredito = cartaoCredito;
		this.ciclo = ciclo;
		this.situacao = situacao;
		this.valorTotal = valorTotal;
		this.valorMinimo = valorMinimo;
		this.saldoDevedor = saldoDevedor;
		this.saldoTransferido = saldoTransferido;
		this.bloqueouCartao = bloqueouCartao;
		this.lancamentos = new ArrayList<>(lancamentos);
		this.historico = new ArrayList<>(historico);
		this.pagamentos = new ArrayList<>(pagamentos);
	}

	public @Nullable BigDecimal getSaldoTransferido() {
		return saldoTransferido;
	}

	public boolean isBloqueouCartao() {
		return bloqueouCartao;
	}

	public List<PagamentoFaturaJpa> getPagamentos() {
		return pagamentos;
	}

	public @Nullable Long getIdentificador() {
		return identificador;
	}

	public CartaoCreditoJpa getCartaoCredito() {
		return cartaoCredito;
	}

	public String getCiclo() {
		return ciclo;
	}

	public SituacaoFatura getSituacao() {
		return situacao;
	}

	public BigDecimal getValorTotal() {
		return valorTotal;
	}

	public BigDecimal getValorMinimo() {
		return valorMinimo;
	}

	public BigDecimal getSaldoDevedor() {
		return saldoDevedor;
	}

	public List<LancamentoFaturaJpa> getLancamentos() {
		return lancamentos;
	}

	public List<MudancaSituacaoFaturaJpa> getHistorico() {
		return historico;
	}
}
