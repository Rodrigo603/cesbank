package br.com.cesbank.cesbank.dominio.cartoes.compracartao;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.apache.commons.lang3.Validate;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra.Canal;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.spi.IAutorizacaoCompraRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ICartaoCreditoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.IContaCorrenteCliente;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.spi.ICompraCartaoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.CicloFaturamento;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.Fatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.spi.IFaturaRepositorio;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;

/** Simulação e realização de compras no cartão de crédito (F011, RN001 e RN003). */
public final class CompraCartaoServico
		extends AgregadoServicoAbstrato<CompraCartaoIdentificador, CompraCartao, CompraCartaoAutorizacoes> {
	public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Não existe compra com o identificador %s";
	public static final String IDENTIFICADOR_EXISTENTE_MODELO = "Já existe uma compra com o identificador %s";
	public static final String CARTAO_INEXISTENTE_MODELO = "Não existe cartão de crédito com o identificador %s";
	public static final String CARTAO_DE_OUTRO_CLIENTE = "Ação não autorizada";
	/** Acima deste valor, a compra por aproximação exige a senha do cartão (F010). */
	public static final BigDecimal TETO_APROXIMACAO_SEM_SENHA = new BigDecimal("200.00");
	/** Tempo da reserva de limite da autorização (F010). */
	public static final long HORAS_RESERVA = 48;

	private final ICompraCartaoRepositorio repositorio;
	private final ICartaoCreditoRepositorio cartaoCreditoRepositorio;
	private final IFaturaRepositorio faturaRepositorio;
	private final IRelogio relogio;
	private final IContaCorrenteCliente contaCorrente;
	private final IAutorizacaoCompraRepositorio autorizacaoCompraRepositorio;

	public CompraCartaoServico(ISegurancaServico segurancaServico, ICompraCartaoRepositorio repositorio,
			ICartaoCreditoRepositorio cartaoCreditoRepositorio, IFaturaRepositorio faturaRepositorio,
			IRelogio relogio, IContaCorrenteCliente contaCorrente,
			IAutorizacaoCompraRepositorio autorizacaoCompraRepositorio) {
		super(segurancaServico, repositorio, IDENTIFICADOR_EXISTENTE_MODELO, IDENTIFICADOR_INEXISTENTE_MODELO);
		this.repositorio = Objects.requireNonNull(repositorio);
		this.cartaoCreditoRepositorio = Objects.requireNonNull(cartaoCreditoRepositorio);
		this.faturaRepositorio = Objects.requireNonNull(faturaRepositorio);
		this.relogio = Objects.requireNonNull(relogio);
		this.contaCorrente = Objects.requireNonNull(contaCorrente);
		this.autorizacaoCompraRepositorio = Objects.requireNonNull(autorizacaoCompraRepositorio);
	}

	/**
	 * Compras só entram pela ação comprar, que passa pela autorização do cartão. Por isso a inclusão
	 * direta, a alteração e a exclusão nunca são permitidas.
	 */
	@Override
	public CompraCartaoAutorizacoes criarAutorizacoes(Optional<CompraCartaoIdentificador> identificador) {
		Objects.requireNonNull(identificador);
		var cliente = getSegurancaServico().possuiAutorizacao(Autorizacao.USUARIO.name());
		var doCliente = cliente && identificador.map(this::pertenceAoUsuario).orElse(true);
		return new CompraCartaoAutorizacoes(false, doCliente, false, false, cliente, doCliente);
	}

	private boolean pertenceAoUsuario(CompraCartaoIdentificador identificador) {
		if (!repositorio.existePorIdentificador(identificador)) {
			return true;
		}
		var compra = repositorio.buscarPorIdentificador(identificador);
		return cartaoCreditoRepositorio.buscarPorIdentificador(compra.getCartaoCredito()).getTitular()
				.equals(getSegurancaServico().getUsuario());
	}

	/** Opções de 1 a 12 parcelas para o valor e a taxa informados, sem comprometer o limite. */
	public List<OpcaoParcelamento> simular(BigDecimal valor, BigDecimal taxaMensal) {
		Objects.requireNonNull(valor);
		validarAutorizacao(Optional.empty(), CompraCartaoAutorizacoes::getComprar);
		return OpcaoParcelamento.simular(valor, taxaMensal, CicloFaturamento.daData(relogio.hoje()));
	}

	/**
	 * Autoriza a compra no cartão (regras de situação, validade, canal e limite da F010), confirma a
	 * autorização e registra a compra com as parcelas nos seus ciclos. As reservas ainda válidas e as
	 * compras confirmadas na F010 ocupam o limite junto com as da F011.
	 */
	public CompraCartao comprar(CartaoCreditoIdentificador cartaoCredito, String estabelecimento, BigDecimal valor,
			int quantidadeParcelas, BigDecimal taxaMensal, Canal canal) {
		Objects.requireNonNull(cartaoCredito);
		Objects.requireNonNull(canal);
		Validate.notBlank(estabelecimento, "Informe o estabelecimento");
		var hoje = relogio.hoje();
		var compraProposta = CompraCartao.realizar(cartaoCredito, new AutorizacaoCompraIdentificador(novoUuid()),
				estabelecimento, valor, quantidadeParcelas, taxaMensal, canal, hoje);

		validarAutorizacao(Optional.empty(), CompraCartaoAutorizacoes::getComprar);
		validarExistencia(cartaoCreditoRepositorio::existePorIdentificador, cartaoCredito, CARTAO_INEXISTENTE_MODELO);
		var cartao = validarTitular(cartaoCreditoRepositorio.bloquear(cartaoCredito));

		var agora = relogio.agoraNoFuso();
		var autorizacoes = autorizacaoCompraRepositorio.listarDoCartao(cartaoCredito);
		var utilizado = calcularUtilizado(cartaoCredito, autorizacoes);
		var autorizacao = cartao.autorizarCompra(compraProposta.getAutorizacaoCompra(), compraProposta.getValor(),
				canal, Optional.empty(), agora, agora.plusHours(HORAS_RESERVA).toInstant(), TETO_APROXIMACAO_SEM_SENHA,
				false, utilizado, autorizacoes);
		autorizacao.confirmar(agora.toInstant());

		return repositorio.incluir(compraProposta);
	}

	/**
	 * Antecipa uma parcela ainda não faturada: o cliente paga o principal, ganha de desconto os encargos e
	 * o limite correspondente é liberado na hora (RN010). O principal sai da conta corrente neste momento;
	 * sem saldo, nada muda.
	 */
	public ParcelaCompra anteciparParcela(CompraCartaoIdentificador identificador, int numero) {
		Objects.requireNonNull(identificador);
		validarAutorizacao(Optional.of(identificador), CompraCartaoAutorizacoes::getAntecipar);
		validarExistencia(identificador);
		var compra = repositorio.buscarPorIdentificador(identificador);
		var hoje = relogio.hoje();
		var cicloAberto = calcularCicloAberto(compra.getCartaoCredito());
		var simulada = compra.simularAntecipacao(numero, cicloAberto, hoje);
		contaCorrente.exigirDebito(getSegurancaServico().getUsuario(), simulada.getPrincipal(),
				"ANTECIPACAO-%s-%d".formatted(identificador, numero),
				"Antecipação da parcela %d de %d de %s".formatted(numero, simulada.getQuantidade(),
						compra.getEstabelecimento()));
		var antecipada = compra.anteciparParcela(numero, cicloAberto, hoje);
		repositorio.alterar(compra);
		return antecipada;
	}

	/**
	 * Limite disponível do cartão, descontado o que está em uso e as reservas da F010 ainda válidas, que o
	 * próprio cartão desconta (RN003).
	 */
	public BigDecimal calcularLimiteDisponivel(CartaoCreditoIdentificador cartaoCredito) {
		Objects.requireNonNull(cartaoCredito);
		validarAutorizacao(Optional.empty(), CompraCartaoAutorizacoes::getBuscar);
		var cartao = buscarCartaoDoUsuario(cartaoCredito);
		var autorizacoes = autorizacaoCompraRepositorio.listarDoCartao(cartaoCredito);
		var utilizado = calcularUtilizado(cartaoCredito, autorizacoes);
		return cartao.calcularLimiteDisponivel(relogio.agoraNoFuso().toInstant(), utilizado, autorizacoes);
	}

	/**
	 * Valor em uso no cartão: o saldo das faturas fechadas e não pagas, que já inclui os encargos das
	 * parcelas faturadas, mais o principal das parcelas que ainda vão ser faturadas (RN003). Os encargos
	 * das parcelas futuras ainda não correram e por isso não ocupam o limite. Soma ainda as compras
	 * confirmadas na F010 que não viraram compra da F011; as que viraram já estão nas parcelas.
	 */
	private BigDecimal calcularUtilizado(CartaoCreditoIdentificador cartaoCredito,
			List<AutorizacaoCompra> autorizacoes) {
		var jaComprado = repositorio.listarAutorizacoesDoCartao(cartaoCredito);
		var confirmadoSoNaF010 = autorizacoes.stream()
				.filter(a -> a.getSituacao() == AutorizacaoCompra.Situacao.CONFIRMADA)
				.filter(a -> !jaComprado.contains(a.getIdentificador().orElseThrow()))
				.map(AutorizacaoCompra::getValor).reduce(BigDecimal.ZERO, BigDecimal::add);
		return repositorio.somarPrincipalAPartirDoCiclo(cartaoCredito, calcularCicloAberto(cartaoCredito))
				.add(faturaRepositorio.somarSaldoDevedor(cartaoCredito)).add(confirmadoSoNaF010).setScale(2);
	}

	/** O ciclo da fatura aberta: tudo dele em diante ainda não foi faturado. */
	private CicloFaturamento calcularCicloAberto(CartaoCreditoIdentificador cartaoCredito) {
		return faturaRepositorio.buscarAberta(cartaoCredito).map(Fatura::getCiclo)
				.orElseGet(() -> CicloFaturamento.daData(relogio.hoje()));
	}

	private CartaoCredito buscarCartaoDoUsuario(CartaoCreditoIdentificador cartaoCredito) {
		validarExistencia(cartaoCreditoRepositorio::existePorIdentificador, cartaoCredito, CARTAO_INEXISTENTE_MODELO);
		return validarTitular(cartaoCreditoRepositorio.buscarPorIdentificador(cartaoCredito));
	}

	private CartaoCredito validarTitular(CartaoCredito cartao) {
		if (!cartao.getTitular().equals(getSegurancaServico().getUsuario())) {
			throw new NaoAutorizadoExcecao(CARTAO_DE_OUTRO_CLIENTE);
		}
		return cartao;
	}

	private static String novoUuid() {
		return UUID.randomUUID().toString();
	}
}
