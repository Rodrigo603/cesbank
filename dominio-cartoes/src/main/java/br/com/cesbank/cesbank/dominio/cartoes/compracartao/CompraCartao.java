package br.com.cesbank.cesbank.dominio.cartoes.compracartao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.Validate;

import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra.Canal;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.CicloFaturamento;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;

/** Compra confirmada no cartão de crédito, à vista ou parcelada (F011). */
public final class CompraCartao implements IAgregado<CompraCartaoIdentificador> {
	public static final int ESTABELECIMENTO_TAMANHO = 100;
	public static final String PARCELA_FATURADA_MODELO = "A parcela %s já foi faturada e não pode ser antecipada";

	private final Optional<CompraCartaoIdentificador> identificador;
	private final CartaoCreditoIdentificador cartaoCredito;
	private final AutorizacaoCompraIdentificador autorizacaoCompra;
	private final String estabelecimento;
	private final BigDecimal valor;
	private final BigDecimal taxaMensal;
	private final Canal canal;
	private final LocalDate dataCompra;
	private final List<ParcelaCompra> parcelas;
	private Optional<String> contestacao;

	public CompraCartao(Optional<CompraCartaoIdentificador> identificador, CartaoCreditoIdentificador cartaoCredito,
			AutorizacaoCompraIdentificador autorizacaoCompra, String estabelecimento, BigDecimal valor,
			BigDecimal taxaMensal, Canal canal, LocalDate dataCompra, List<ParcelaCompra> parcelas) {
		this(identificador, cartaoCredito, autorizacaoCompra, estabelecimento, valor, taxaMensal, canal, dataCompra,
				parcelas, Optional.empty());
	}

	public CompraCartao(Optional<CompraCartaoIdentificador> identificador, CartaoCreditoIdentificador cartaoCredito,
			AutorizacaoCompraIdentificador autorizacaoCompra, String estabelecimento, BigDecimal valor,
			BigDecimal taxaMensal, Canal canal, LocalDate dataCompra, List<ParcelaCompra> parcelas,
			Optional<String> contestacao) {
		this.identificador = Objects.requireNonNull(identificador);
		this.cartaoCredito = Objects.requireNonNull(cartaoCredito);
		this.autorizacaoCompra = Objects.requireNonNull(autorizacaoCompra);
		this.estabelecimento = Validate.notBlank(estabelecimento, "Informe o estabelecimento").strip();
		Validate.isTrue(this.estabelecimento.length() <= ESTABELECIMENTO_TAMANHO,
				"O estabelecimento deve ter no máximo %s caracteres", ESTABELECIMENTO_TAMANHO);
		this.valor = ParcelaCompra.emCentavos(valor, "O valor da compra");
		Validate.isTrue(this.valor.signum() > 0, "O valor da compra deve ser positivo");
		this.taxaMensal = ParcelaCompra.validarTaxa(taxaMensal);
		this.canal = Objects.requireNonNull(canal);
		this.dataCompra = Objects.requireNonNull(dataCompra);
		this.parcelas = new ArrayList<>(Objects.requireNonNull(parcelas));
		validarParcelas();
		this.contestacao = Objects.requireNonNull(contestacao);
	}

	/**
	 * A compra contestada (F012) sai da cobrança até a decisão: seus lançamentos ficam suspensos nas
	 * faturas em cobrança e as parcelas seguintes entram suspensas (F012, RN011).
	 */
	public void suspenderPorContestacao(String protocolo) {
		Validate.notBlank(protocolo, "Informe o protocolo da contestação");
		contestacao.ifPresent(atual -> {
			throw new IllegalStateException("A compra já está em contestação: " + atual);
		});
		contestacao = Optional.of(protocolo.strip());
	}

	/** A contestação foi decidida: a compra volta à cobrança normal (F012, RN011). */
	public void encerrarContestacao(String protocolo) {
		if (!contestacao.equals(Optional.of(protocolo))) {
			throw new IllegalStateException("A compra não está em contestação pelo protocolo " + protocolo);
		}
		contestacao = Optional.empty();
	}

	public boolean isContestada() {
		return contestacao.isPresent();
	}

	public Optional<String> getContestacao() {
		return contestacao;
	}

	/** Cria a compra com as parcelas calculadas a partir do ciclo da data da compra (RN001 e RN003). */
	public static CompraCartao realizar(CartaoCreditoIdentificador cartaoCredito,
			AutorizacaoCompraIdentificador autorizacaoCompra, String estabelecimento, BigDecimal valor,
			int quantidadeParcelas, BigDecimal taxaMensal, Canal canal, LocalDate dataCompra) {
		Objects.requireNonNull(dataCompra);
		var parcelas = ParcelaCompra.gerar(valor, quantidadeParcelas, taxaMensal, CicloFaturamento.daData(dataCompra));
		return new CompraCartao(Optional.empty(), cartaoCredito, autorizacaoCompra, estabelecimento, valor,
				taxaMensal, canal, dataCompra, parcelas);
	}

	private void validarParcelas() {
		Validate.notEmpty(parcelas, "A compra precisa de ao menos uma parcela");
		var quantidade = parcelas.size();
		var cicloEsperado = CicloFaturamento.daData(dataCompra);
		for (var i = 0; i < quantidade; i++) {
			var parcela = parcelas.get(i);
			Validate.isTrue(parcela.getNumero() == i + 1 && parcela.getQuantidade() == quantidade,
					"As parcelas da compra estão fora de ordem");
			Validate.isTrue(parcela.getCiclo().equals(cicloEsperado),
					"A parcela %s deveria estar no ciclo %s", parcela.getNumero(), cicloEsperado);
			cicloEsperado = cicloEsperado.proximo();
		}
		var principal = parcelas.stream().map(ParcelaCompra::getPrincipal).reduce(BigDecimal.ZERO, BigDecimal::add);
		Validate.isTrue(principal.compareTo(valor) == 0, "A soma do principal das parcelas difere do valor da compra");
	}

	/** Valor total que o cliente vai pagar, com os encargos de parcelamento. */
	public BigDecimal calcularTotal() {
		return parcelas.stream().map(ParcelaCompra::getValor).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	/**
	 * Principal das parcelas do ciclo informado em diante, que ainda não foram faturadas nem antecipadas
	 * (RN003 e RN010).
	 */
	public BigDecimal calcularPrincipalAPartirDo(CicloFaturamento ciclo) {
		Objects.requireNonNull(ciclo);
		return parcelas.stream().filter(parcela -> !parcela.getCiclo().isAntesDe(ciclo))
				.filter(parcela -> !parcela.isAntecipada()).map(ParcelaCompra::getPrincipal)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	/** Parcelas que entram na fatura do ciclo: as do ciclo que não foram antecipadas (RN002 e RN010). */
	public List<ParcelaCompra> parcelasAFaturar(CicloFaturamento ciclo) {
		Objects.requireNonNull(ciclo);
		return parcelas.stream().filter(parcela -> parcela.getCiclo().equals(ciclo))
				.filter(parcela -> !parcela.isAntecipada()).toList();
	}

	/** Compras com alguma parcela a faturar no ciclo entram na fatura desse ciclo (RN002). */
	public boolean temParcelaNoCiclo(CicloFaturamento ciclo) {
		return !parcelasAFaturar(ciclo).isEmpty();
	}

	/**
	 * Antecipa uma parcela que ainda não foi faturada: o cliente paga só o principal e ganha de desconto os
	 * encargos que ainda não correram (RN010).
	 */
	public ParcelaCompra anteciparParcela(int numero, CicloFaturamento cicloAberto, LocalDate data) {
		var antecipada = simularAntecipacao(numero, cicloAberto, data);
		parcelas.set(numero - 1, antecipada);
		return antecipada;
	}

	/** Como a parcela ficaria antecipada, com todas as validações, sem mudar a compra. */
	public ParcelaCompra simularAntecipacao(int numero, CicloFaturamento cicloAberto, LocalDate data) {
		Objects.requireNonNull(cicloAberto);
		Objects.requireNonNull(data);
		Validate.isTrue(numero >= 1 && numero <= parcelas.size(), "A compra não tem a parcela %s", numero);
		var parcela = parcelas.get(numero - 1);
		Validate.validState(!parcela.getCiclo().isAntesDe(cicloAberto), PARCELA_FATURADA_MODELO, numero);
		return parcela.antecipar(data);
	}

	@Override
	public Optional<CompraCartaoIdentificador> getIdentificador() {
		return identificador;
	}

	public CartaoCreditoIdentificador getCartaoCredito() {
		return cartaoCredito;
	}

	public AutorizacaoCompraIdentificador getAutorizacaoCompra() {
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

	public int getQuantidadeParcelas() {
		return parcelas.size();
	}

	public List<ParcelaCompra> getParcelas() {
		return List.copyOf(parcelas);
	}
}
