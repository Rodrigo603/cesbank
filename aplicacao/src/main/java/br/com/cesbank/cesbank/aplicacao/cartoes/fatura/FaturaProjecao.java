package br.com.cesbank.cesbank.aplicacao.cartoes.fatura;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.CicloFaturamento;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.Fatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.LancamentoFatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.MudancaSituacaoFatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.PagamentoFatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.SituacaoFatura;

import dev.sauloaraujo.d5.framework.aplicacao.IProjecao;

/**
 * Fatura exibida ao cliente, com lançamentos e histórico. Na fatura aberta, os lançamentos são a prévia
 * do que vai entrar no fechamento, o total é parcial e ainda não há valor mínimo.
 */
public final class FaturaProjecao implements IProjecao<Fatura> {
	private final FaturaIdentificador identificador;
	private final CartaoCreditoIdentificador cartaoCredito;
	private final CicloFaturamento ciclo;
	private final SituacaoFatura situacao;
	private final LocalDate dataFechamento;
	private final LocalDate dataVencimento;
	private final boolean disponivel;
	private final LocalDate dataDisponibilizacao;
	private final long diasAntecedencia;
	private final BigDecimal valorTotal;
	private final @Nullable BigDecimal valorMinimo;
	private final List<LancamentoFatura> lancamentos;
	private final List<MudancaSituacaoFatura> historico;
	private final BigDecimal valorPago;
	private final BigDecimal valorEmProcessamento;
	private final BigDecimal valorAPagar;
	private final BigDecimal minimoAPagar;
	private final @Nullable BigDecimal saldoTransferido;
	private final List<PagamentoFatura> pagamentos;
	private final boolean bloqueouCartao;

	/** Fatura já disponível, com os lançamentos reunidos no fechamento. */
	public FaturaProjecao(Fatura fatura) {
		this(fatura, fatura.getLancamentos());
	}

	/** Fatura com os lançamentos informados; para a aberta, a prévia calculada pelo domínio. */
	public FaturaProjecao(Fatura fatura, List<LancamentoFatura> lancamentos) {
		Objects.requireNonNull(fatura);
		Objects.requireNonNull(lancamentos);
		this.identificador = fatura.getIdentificador().orElseThrow();
		this.cartaoCredito = fatura.getCartaoCredito();
		this.ciclo = fatura.getCiclo();
		this.situacao = fatura.getSituacao();
		this.dataFechamento = fatura.getDataFechamento();
		this.dataVencimento = fatura.getDataVencimento();
		this.disponivel = fatura.isDisponivel();
		this.dataDisponibilizacao = fatura.getDataDisponibilizacao();
		this.diasAntecedencia = fatura.getDiasAntecedencia();
		this.lancamentos = List.copyOf(lancamentos);
		this.valorTotal = disponivel ? fatura.getValorTotal()
				: lancamentos.stream().filter(lancamento -> !lancamento.isSuspenso()).map(LancamentoFatura::getValor).reduce(BigDecimal.ZERO.setScale(2),
						BigDecimal::add);
		this.valorMinimo = disponivel ? fatura.getValorMinimo() : null;
		this.historico = fatura.getHistorico();
		this.valorPago = fatura.getValorPago();
		this.valorEmProcessamento = fatura.getValorEmProcessamento();
		this.valorAPagar = fatura.getValorAPagar();
		this.minimoAPagar = fatura.getMinimoAPagar();
		this.saldoTransferido = fatura.getSaldoTransferido().orElse(null);
		this.pagamentos = fatura.getPagamentos();
		this.bloqueouCartao = fatura.isBloqueouCartao();
	}

	/** A fatura em atraso bloqueou o cartão; ele volta quando o atraso for regularizado (RN009). */
	public boolean isBloqueouCartao() {
		return bloqueouCartao;
	}

	public BigDecimal getValorPago() {
		return valorPago;
	}

	public BigDecimal getValorEmProcessamento() {
		return valorEmProcessamento;
	}

	/** O que ainda pode ser pago nesta fatura; zero quando ela não aceita mais pagamento. */
	public BigDecimal getValorAPagar() {
		return valorAPagar;
	}

	public BigDecimal getMinimoAPagar() {
		return minimoAPagar;
	}

	public @Nullable BigDecimal getSaldoTransferido() {
		return saldoTransferido;
	}

	public List<PagamentoFatura> getPagamentos() {
		return pagamentos;
	}

	public FaturaIdentificador getIdentificador() {
		return identificador;
	}

	public CartaoCreditoIdentificador getCartaoCredito() {
		return cartaoCredito;
	}

	public CicloFaturamento getCiclo() {
		return ciclo;
	}

	public SituacaoFatura getSituacao() {
		return situacao;
	}

	public LocalDate getDataFechamento() {
		return dataFechamento;
	}

	public LocalDate getDataVencimento() {
		return dataVencimento;
	}

	public boolean isDisponivel() {
		return disponivel;
	}

	public LocalDate getDataDisponibilizacao() {
		return dataDisponibilizacao;
	}

	public long getDiasAntecedencia() {
		return diasAntecedencia;
	}

	public BigDecimal getValorTotal() {
		return valorTotal;
	}

	public @Nullable BigDecimal getValorMinimo() {
		return valorMinimo;
	}

	public List<LancamentoFatura> getLancamentos() {
		return lancamentos;
	}

	public List<MudancaSituacaoFatura> getHistorico() {
		return historico;
	}
}
