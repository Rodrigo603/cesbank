package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.Validate;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoIdentificador;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;

/**
 * Fatura de um ciclo de faturamento do cartão (F011). Nasce aberta e, depois do dia do fechamento,
 * fecha reunindo os lançamentos do ciclo, com valor total e valor mínimo. Recebe pagamentos, que só
 * contam depois de liquidados, e, se não for paga por inteiro, leva o saldo para a fatura seguinte. Cada
 * mudança de situação fica no histórico.
 */
public final class Fatura implements IAgregado<FaturaIdentificador> {
	public static final BigDecimal PERCENTUAL_MINIMO = new BigDecimal("0.15");
	public static final String RESPONSAVEL_SISTEMA = "sistema";
	public static final String TRANSICAO_INVALIDA_MODELO = "A fatura não pode passar de %s para %s";
	public static final String FECHAMENTO_ANTECIPADO_MODELO = "A fatura do ciclo %s só fecha depois de %s";
	public static final String FATURA_ABERTA = "Aguarde o fechamento da fatura para pagar";
	public static final String FATURA_PAGA = "A fatura já está paga";
	public static final String SALDO_TRANSFERIDO = "O saldo desta fatura já foi levado para a fatura seguinte";
	public static final String NADA_A_PAGAR = "Não há valor a pagar nesta fatura: os pagamentos feitos já cobrem o total";
	public static final String ACIMA_DO_DEVIDO_MODELO = "O pagamento não pode passar do valor ainda devido, de %s";
	public static final String ABAIXO_DO_MINIMO_MODELO = "O valor pago é menor que o valor mínimo da fatura, de %s";

	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

	private final Optional<FaturaIdentificador> identificador;
	private final CartaoCreditoIdentificador cartaoCredito;
	private final CicloFaturamento ciclo;
	private final List<LancamentoFatura> lancamentos;
	private final List<MudancaSituacaoFatura> historico;
	private final List<PagamentoFatura> pagamentos;
	private Optional<BigDecimal> saldoTransferido;
	private boolean bloqueouCartao;

	public Fatura(Optional<FaturaIdentificador> identificador, CartaoCreditoIdentificador cartaoCredito,
			CicloFaturamento ciclo, Collection<LancamentoFatura> lancamentos,
			Collection<MudancaSituacaoFatura> historico) {
		this(identificador, cartaoCredito, ciclo, lancamentos, historico, List.of(), Optional.empty(), false);
	}

	public Fatura(Optional<FaturaIdentificador> identificador, CartaoCreditoIdentificador cartaoCredito,
			CicloFaturamento ciclo, Collection<LancamentoFatura> lancamentos,
			Collection<MudancaSituacaoFatura> historico, Collection<PagamentoFatura> pagamentos,
			Optional<BigDecimal> saldoTransferido, boolean bloqueouCartao) {
		this.identificador = Objects.requireNonNull(identificador);
		this.cartaoCredito = Objects.requireNonNull(cartaoCredito);
		this.ciclo = Objects.requireNonNull(ciclo);
		this.lancamentos = new ArrayList<>(Objects.requireNonNull(lancamentos));
		this.historico = new ArrayList<>(Objects.requireNonNull(historico));
		this.pagamentos = new ArrayList<>(Objects.requireNonNull(pagamentos));
		this.saldoTransferido = Objects.requireNonNull(saldoTransferido).map(valor -> valor.setScale(2));
		this.bloqueouCartao = bloqueouCartao;
		validarHistorico();
		Validate.isTrue(getSituacao() != SituacaoFatura.ABERTA || this.pagamentos.isEmpty(),
				"A fatura aberta ainda não recebe pagamentos");
		var pago = somar(this.pagamentos);
		Validate.isTrue(pago.add(this.saldoTransferido.orElse(ZERO).max(ZERO)).compareTo(getValorBruto().max(ZERO)) <= 0,
				"Os pagamentos e o saldo transferido passam do total da fatura");
	}

	/** Abre a fatura do ciclo, sem lançamentos (RN001 e RN011). */
	public static Fatura abrir(CartaoCreditoIdentificador cartaoCredito, CicloFaturamento ciclo,
			LocalDateTime momento, String responsavel) {
		return new Fatura(Optional.empty(), cartaoCredito, ciclo, List.of(),
				List.of(new MudancaSituacaoFatura(SituacaoFatura.ABERTA, momento, responsavel)));
	}

	private void validarHistorico() {
		Validate.notEmpty(historico, "A fatura precisa de histórico de situações");
		Validate.isTrue(historico.getFirst().getSituacao() == SituacaoFatura.ABERTA, "Toda fatura começa aberta");
		for (var i = 1; i < historico.size(); i++) {
			var anterior = historico.get(i - 1);
			var atual = historico.get(i);
			Validate.isTrue(anterior.getSituacao().podeMudarPara(atual.getSituacao()), TRANSICAO_INVALIDA_MODELO,
					anterior.getSituacao(), atual.getSituacao());
			Validate.isTrue(!atual.getMomento().isBefore(anterior.getMomento()),
					"O histórico da fatura está fora de ordem");
		}
	}

	/**
	 * Fecha a fatura com os lançamentos do ciclo. Só é possível depois do dia do fechamento, porque as
	 * compras desse dia ainda entram no ciclo (RN001, RN002 e RN011).
	 */
	public void fechar(Collection<LancamentoFatura> lancamentosDoCiclo, LocalDateTime momento, String responsavel) {
		Objects.requireNonNull(lancamentosDoCiclo);
		Objects.requireNonNull(momento);
		validarTransicao(SituacaoFatura.FECHADA);
		var fechamento = ciclo.getDataFechamento();
		if (!momento.toLocalDate().isAfter(fechamento)) {
			throw new IllegalStateException(FECHAMENTO_ANTECIPADO_MODELO.formatted(ciclo, fechamento.format(DATA)));
		}
		lancamentos.addAll(lancamentosDoCiclo);
		lancamentos.sort(LancamentoFatura.ORDEM);
		mudarSituacao(SituacaoFatura.FECHADA, momento, responsavel);
		if (getValorTotal().signum() <= 0) {
			mudarSituacao(SituacaoFatura.PAGA, momento, responsavel);
		}
	}

	/**
	 * Inclui na fatura aberta um lançamento que não vem das parcelas, como a cobrança retomada ou o crédito
	 * por estorno de uma contestação decidida (F012, RN008 e RN011). Ele entra no fechamento com os demais.
	 */
	public void incluirLancamento(LancamentoFatura lancamento) {
		Objects.requireNonNull(lancamento);
		Validate.validState(getSituacao() == SituacaoFatura.ABERTA, "Só a fatura aberta recebe novos lançamentos");
		lancamentos.add(lancamento);
	}

	/**
	 * Marca como retomados os lançamentos suspensos da compra cuja contestação foi decidida e devolve a soma
	 * deles, que passa a ser cobrada na fatura aberta (F012, RN011).
	 */
	public BigDecimal retomarLancamentosDaCompra(CompraCartaoIdentificador compra) {
		Objects.requireNonNull(compra);
		var soma = ZERO;
		for (var i = 0; i < lancamentos.size(); i++) {
			var lancamento = lancamentos.get(i);
			if (lancamento.isDaCompra(compra) && lancamento.isSuspenso() && !lancamento.isRetomado()) {
				lancamentos.set(i, lancamento.retomar());
				soma = soma.add(lancamento.getValor());
			}
		}
		return soma;
	}

	/** A fatura fechada com total negativo deixou um saldo credor para a seguinte. */
	public boolean podeTransferirCredito() {
		return isDisponivel() && saldoTransferido.isEmpty() && getValorTotal().signum() < 0;
	}

	/** Leva o saldo credor para a fatura seguinte e devolve o valor do crédito, positivo. */
	public BigDecimal transferirCredito() {
		Validate.validState(podeTransferirCredito(), "Esta fatura não tem saldo credor a transferir");
		var total = getValorTotal();
		saldoTransferido = Optional.of(total);
		return total.negate();
	}

	/**
	 * Registra um pagamento, que fica em processamento até a liquidação. A forma de pagamento calcula o
	 * valor; a fatura confere que ele não passa do que ainda é devido e que, somado ao já pago, alcança o
	 * mínimo (RN005).
	 */
	public PagamentoFatura pagar(FormaPagamento forma, Optional<BigDecimal> valorInformado, LocalDateTime momento,
			String responsavel) {
		Objects.requireNonNull(momento);
		var pagamento = new PagamentoFatura(forma, calcularPagamento(forma, valorInformado), momento, responsavel,
				Optional.empty());
		pagamentos.add(pagamento);
		return pagamento;
	}

	/** O valor que o pagamento teria, com todas as validações, sem registrá-lo (RN005). */
	public BigDecimal calcularPagamento(FormaPagamento forma, Optional<BigDecimal> valorInformado) {
		Objects.requireNonNull(forma);
		Objects.requireNonNull(valorInformado);
		switch (getSituacao()) {
		case ABERTA -> throw new IllegalStateException(FATURA_ABERTA);
		case PAGA -> throw new IllegalStateException(FATURA_PAGA);
		case FECHADA, PAGA_PARCIALMENTE, EM_ATRASO -> {
		}
		}
		if (saldoTransferido.isPresent()) {
			throw new IllegalStateException(SALDO_TRANSFERIDO);
		}
		var aPagar = getValorAPagar();
		if (aPagar.signum() == 0) {
			throw new IllegalStateException(NADA_A_PAGAR);
		}
		var valor = Objects.requireNonNull(forma.calcularValor(this, valorInformado));
		Validate.isTrue(valor.signum() > 0, "O valor do pagamento deve ser positivo");
		Validate.isTrue(valor.compareTo(aPagar) <= 0, ACIMA_DO_DEVIDO_MODELO, formatarMoeda(aPagar));
		var minimo = getMinimoAPagar();
		Validate.isTrue(valor.compareTo(minimo) >= 0, ABAIXO_DO_MINIMO_MODELO, formatarMoeda(minimo));
		return valor;
	}

	/**
	 * Liquida os pagamentos que já passaram do prazo de compensação e atualiza a situação: paga, se o total
	 * foi coberto, ou paga parcialmente (RN008 e RN011). Diz se algo mudou.
	 */
	public boolean liquidarPagamentos(LocalDateTime momento, String responsavel) {
		Objects.requireNonNull(momento);
		var mudou = false;
		for (var i = 0; i < pagamentos.size(); i++) {
			var pagamento = pagamentos.get(i);
			if (pagamento.podeLiquidarEm(momento)) {
				pagamentos.set(i, pagamento.liquidar(momento));
				mudou = true;
			}
		}
		if (mudou) {
			var pago = getValorPago();
			var nova = pago.compareTo(getValorTotal()) >= 0 ? SituacaoFatura.PAGA : SituacaoFatura.PAGA_PARCIALMENTE;
			if (nova != getSituacao() && getSituacao().podeMudarPara(nova)) {
				mudarSituacao(nova, momento, responsavel);
			}
		}
		return mudou;
	}

	/**
	 * No dia seguinte ao vencimento, se os pagamentos registrados até o vencimento não cobrem o mínimo, a
	 * fatura fica em atraso (RN007 e RN011). Quem pagou ao menos o mínimo em dia só paga o rotativo. Diz
	 * se a situação mudou.
	 */
	public boolean verificarAtraso(LocalDateTime momento, String responsavel) {
		Objects.requireNonNull(momento);
		if (getSituacao() != SituacaoFatura.FECHADA || !momento.toLocalDate().isAfter(getDataVencimento())) {
			return false;
		}
		if (getPagoAteVencimento().compareTo(getValorMinimo()) >= 0) {
			return false;
		}
		mudarSituacao(SituacaoFatura.EM_ATRASO, momento, responsavel);
		return true;
	}

	/** Pagamentos registrados até o dia do vencimento, inclusive, que contam como pagos em dia. */
	public BigDecimal getPagoAteVencimento() {
		return somar(pagamentos.stream()
				.filter(pagamento -> !pagamento.getMomentoRegistro().toLocalDate().isAfter(getDataVencimento()))
				.toList());
	}

	public boolean teveAtraso() {
		return historico.stream().anyMatch(mudanca -> mudanca.getSituacao() == SituacaoFatura.EM_ATRASO);
	}

	/** O que estava sem pagar no vencimento, base da multa e da mora (RN007). */
	public BigDecimal getValorEmAtraso() {
		return teveAtraso() ? getValorTotal().subtract(getPagoAteVencimento()).max(ZERO) : ZERO;
	}

	/** Dia do pagamento que, depois do vencimento, completou o mínimo e encerrou o atraso. */
	public Optional<LocalDate> getDataRegularizacao() {
		if (!teveAtraso()) {
			return Optional.empty();
		}
		var acumulado = ZERO;
		var ordenados = pagamentos.stream()
				.sorted(Comparator.comparing(PagamentoFatura::getMomentoRegistro)).toList();
		for (var pagamento : ordenados) {
			acumulado = acumulado.add(pagamento.getValor());
			if (acumulado.compareTo(getValorMinimo()) >= 0) {
				return Optional.of(pagamento.getMomentoRegistro().toLocalDate());
			}
		}
		return Optional.empty();
	}

	/** Dias de atraso até a regularização ou, se ela ainda não aconteceu, até a data de referência. */
	public long calcularDiasAtraso(LocalDate referencia) {
		Objects.requireNonNull(referencia);
		if (!teveAtraso()) {
			return 0;
		}
		var fim = getDataRegularizacao().filter(data -> data.isBefore(referencia)).orElse(referencia);
		return Math.max(0, ChronoUnit.DAYS.between(getDataVencimento(), fim));
	}

	/** A fatura registra que foi ela que bloqueou o cartão, para só desfazer o próprio bloqueio (RN009). */
	public void registrarBloqueioDoCartao() {
		Validate.validState(getSituacao() == SituacaoFatura.EM_ATRASO, "Só uma fatura em atraso bloqueia o cartão");
		bloqueouCartao = true;
	}

	public void liberarBloqueioDoCartao() {
		Validate.validState(bloqueouCartao, "Esta fatura não bloqueou o cartão");
		bloqueouCartao = false;
	}

	public boolean isBloqueouCartao() {
		return bloqueouCartao;
	}

	/** Se a fatura fechada ainda deve algo, esse saldo pode ir para a fatura seguinte (RN006). */
	public boolean podeTransferirSaldo() {
		return isDisponivel() && saldoTransferido.isEmpty() && getValorAPagar().signum() > 0;
	}

	/**
	 * Leva o que ainda não foi pago para a fatura seguinte, que vai cobrá-lo com os encargos do rotativo.
	 * Depois disso, esta fatura não recebe mais pagamentos (RN006).
	 */
	public BigDecimal transferirSaldo() {
		Validate.validState(podeTransferirSaldo(), "Esta fatura não tem saldo a transferir");
		var saldo = getValorAPagar();
		saldoTransferido = Optional.of(saldo);
		return saldo;
	}

	private void validarTransicao(SituacaoFatura nova) {
		if (!getSituacao().podeMudarPara(nova)) {
			throw new IllegalStateException(TRANSICAO_INVALIDA_MODELO.formatted(getSituacao(), nova));
		}
	}

	private void mudarSituacao(SituacaoFatura nova, LocalDateTime momento, String responsavel) {
		var mudanca = new MudancaSituacaoFatura(nova, momento, responsavel);
		validarTransicao(nova);
		Validate.validState(!momento.isBefore(historico.getLast().getMomento()),
				"A mudança de situação não pode ser anterior à última registrada");
		historico.add(mudanca);
	}

	private static BigDecimal somar(Collection<PagamentoFatura> pagamentos) {
		return pagamentos.stream().map(PagamentoFatura::getValor).reduce(ZERO, BigDecimal::add);
	}

	static String formatarMoeda(BigDecimal valor) {
		var formato = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.of("pt", "BR")));
		return "R$ " + formato.format(valor);
	}

	/** Soma dos lançamentos do ciclo, sem os suspensos por contestação (RN002 e F012, RN011). */
	public BigDecimal getValorTotal() {
		return lancamentos.stream().filter(lancamento -> !lancamento.isSuspenso()).map(LancamentoFatura::getValor)
				.reduce(ZERO, BigDecimal::add);
	}

	/** Lançamentos em contestação, fora da cobrança até a decisão. */
	public BigDecimal getValorSuspenso() {
		return lancamentos.stream().filter(LancamentoFatura::isSuspenso).map(LancamentoFatura::getValor)
				.reduce(ZERO, BigDecimal::add);
	}

	private BigDecimal getValorBruto() {
		return lancamentos.stream().map(LancamentoFatura::getValor).reduce(ZERO, BigDecimal::add);
	}

	/**
	 * Suspende os lançamentos da compra contestada, se a fatura ainda está em cobrança: fechada, paga
	 * parcialmente ou em atraso, sem o saldo levado para a seguinte (F012, RN011). Diz se algo mudou.
	 */
	public boolean suspenderLancamentosDaCompra(CompraCartaoIdentificador compra) {
		Objects.requireNonNull(compra);
		var emCobranca = switch (getSituacao()) {
		case FECHADA, PAGA_PARCIALMENTE, EM_ATRASO -> saldoTransferido.isEmpty();
		case ABERTA, PAGA -> false;
		};
		if (!emCobranca) {
			return false;
		}
		var mudou = false;
		for (var i = 0; i < lancamentos.size(); i++) {
			var lancamento = lancamentos.get(i);
			if (lancamento.isDaCompra(compra) && !lancamento.isSuspenso()) {
				lancamentos.set(i, lancamento.suspender());
				mudou = true;
			}
		}
		return mudou;
	}

	/** 15% do total, arredondado para baixo em centavos (RN004). */
	public BigDecimal getValorMinimo() {
		var total = getValorTotal();
		if (total.signum() <= 0) {
			return ZERO;
		}
		return total.multiply(PERCENTUAL_MINIMO).setScale(2, RoundingMode.FLOOR);
	}

	/** Pagamentos já liquidados. */
	public BigDecimal getValorPago() {
		return somar(pagamentos.stream().filter(PagamentoFatura::isLiquidado).toList());
	}

	/** Pagamentos registrados que aguardam a liquidação. */
	public BigDecimal getValorEmProcessamento() {
		return somar(pagamentos.stream().filter(pagamento -> !pagamento.isLiquidado()).toList());
	}

	/** O que o cliente ainda pode pagar nesta fatura. */
	public BigDecimal getValorAPagar() {
		if (!isDisponivel() || saldoTransferido.isPresent()) {
			return ZERO;
		}
		return getValorTotal().subtract(somar(pagamentos)).max(ZERO);
	}

	/** O que falta pagar para alcançar o mínimo; zero quando os pagamentos já o alcançaram (RN005). */
	public BigDecimal getMinimoAPagar() {
		return getValorMinimo().subtract(somar(pagamentos)).max(ZERO).min(getValorAPagar());
	}

	/**
	 * Valor que ainda ocupa o limite do cartão: o total menos o que foi liquidado e o que foi levado para
	 * a fatura seguinte. Pagamento em processamento ainda não libera limite (RN008).
	 */
	public BigDecimal getSaldoDevedor() {
		if (!isDisponivel()) {
			return ZERO;
		}
		return getValorTotal().subtract(getValorPago()).subtract(saldoTransferido.orElse(ZERO)).max(ZERO);
	}

	/** A fatura fica disponível ao cliente a partir do fechamento (RN012). */
	public boolean isDisponivel() {
		return getSituacao() != SituacaoFatura.ABERTA;
	}

	public LocalDate getDataDisponibilizacao() {
		return ciclo.getDataFechamento();
	}

	/** Dias entre a disponibilização e o vencimento: 15, ou 13 e 14 quando o fechamento é em fevereiro. */
	public long getDiasAntecedencia() {
		return ChronoUnit.DAYS.between(getDataDisponibilizacao(), getDataVencimento());
	}

	@Override
	public Optional<FaturaIdentificador> getIdentificador() {
		return identificador;
	}

	public CartaoCreditoIdentificador getCartaoCredito() {
		return cartaoCredito;
	}

	public CicloFaturamento getCiclo() {
		return ciclo;
	}

	public SituacaoFatura getSituacao() {
		return historico.getLast().getSituacao();
	}

	public LocalDate getDataFechamento() {
		return ciclo.getDataFechamento();
	}

	public LocalDate getDataVencimento() {
		return ciclo.getDataVencimento();
	}

	public List<LancamentoFatura> getLancamentos() {
		return List.copyOf(lancamentos);
	}

	public List<MudancaSituacaoFatura> getHistorico() {
		return List.copyOf(historico);
	}

	public List<PagamentoFatura> getPagamentos() {
		return List.copyOf(pagamentos);
	}

	public Optional<BigDecimal> getSaldoTransferido() {
		return saldoTransferido;
	}
}
