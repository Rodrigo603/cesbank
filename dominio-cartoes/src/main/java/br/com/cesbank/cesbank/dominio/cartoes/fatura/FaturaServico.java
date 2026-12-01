package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ICartaoCreditoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.spi.ICompraCartaoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.spi.IFaturaRepositorio;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;

/**
 * Abertura, fechamento, pagamento e consulta das faturas do cartão (F011, RN001, RN002, RN004, RN005,
 * RN006, RN008, RN011 e RN012).
 */
public final class FaturaServico extends AgregadoServicoAbstrato<FaturaIdentificador, Fatura, FaturaAutorizacoes> {
	public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Não existe fatura com o identificador %s";
	public static final String IDENTIFICADOR_EXISTENTE_MODELO = "Já existe uma fatura com o identificador %s";
	public static final String CARTAO_INEXISTENTE_MODELO = "Não existe cartão de crédito com o identificador %s";
	public static final String CARTAO_DE_OUTRO_CLIENTE = "Ação não autorizada";

	private static final EncargoFinanceiro ENCARGO_ROTATIVO = new EncargoRotativo();

	private final IFaturaRepositorio repositorio;
	private final ICompraCartaoRepositorio compraCartaoRepositorio;
	private final ICartaoCreditoRepositorio cartaoCreditoRepositorio;
	private final IRelogio relogio;

	public FaturaServico(ISegurancaServico segurancaServico, IFaturaRepositorio repositorio,
			ICompraCartaoRepositorio compraCartaoRepositorio, ICartaoCreditoRepositorio cartaoCreditoRepositorio,
			IRelogio relogio) {
		super(segurancaServico, repositorio, IDENTIFICADOR_EXISTENTE_MODELO, IDENTIFICADOR_INEXISTENTE_MODELO);
		this.repositorio = Objects.requireNonNull(repositorio);
		this.compraCartaoRepositorio = Objects.requireNonNull(compraCartaoRepositorio);
		this.cartaoCreditoRepositorio = Objects.requireNonNull(cartaoCreditoRepositorio);
		this.relogio = Objects.requireNonNull(relogio);
	}

	/** Faturas só nascem e mudam pelas regras do ciclo: o cliente consulta e paga as dos seus cartões. */
	@Override
	public FaturaAutorizacoes criarAutorizacoes(Optional<FaturaIdentificador> identificador) {
		Objects.requireNonNull(identificador);
		var cliente = getSegurancaServico().possuiAutorizacao(Autorizacao.USUARIO.name());
		var doCliente = cliente && identificador.map(this::pertenceAoUsuario).orElse(true);
		return new FaturaAutorizacoes(false, doCliente, false, false, doCliente);
	}

	private boolean pertenceAoUsuario(FaturaIdentificador identificador) {
		if (!repositorio.existePorIdentificador(identificador)) {
			return true;
		}
		var fatura = repositorio.buscarPorIdentificador(identificador);
		return cartaoCreditoRepositorio.buscarPorIdentificador(fatura.getCartaoCredito()).getTitular()
				.equals(getSegurancaServico().getUsuario());
	}

	/**
	 * Rotina do sistema, sem usuário: para cada cartão, abre a fatura do ciclo corrente e fecha as que já
	 * passaram do dia do fechamento. Devolve quantas faturas foram fechadas.
	 */
	public int atualizarFaturas() {
		return cartaoCreditoRepositorio.listarIdentificadores().stream().mapToInt(this::atualizarFaturas).sum();
	}

	/**
	 * Liquida os pagamentos que já compensaram e fecha, uma a uma, as faturas de ciclos já encerrados,
	 * abrindo a do ciclo seguinte. Se o relógio pulou vários fechamentos, cada ciclo vira uma fatura (RN001
	 * e RN008).
	 */
	public int atualizarFaturas(CartaoCreditoIdentificador cartaoCredito) {
		Objects.requireNonNull(cartaoCredito);
		var agora = relogio.agora();
		for (var fatura : repositorio.pesquisarEmCobranca(cartaoCredito)) {
			if (fatura.liquidarPagamentos(agora, Fatura.RESPONSAVEL_SISTEMA)) {
				repositorio.alterar(fatura);
			}
		}
		var cicloAtual = CicloFaturamento.daData(agora.toLocalDate());
		var aberta = repositorio.buscarAberta(cartaoCredito).orElseGet(
				() -> repositorio.incluir(Fatura.abrir(cartaoCredito, cicloAtual, agora, Fatura.RESPONSAVEL_SISTEMA)));
		var fechadas = 0;
		while (aberta.getCiclo().isAntesDe(cicloAtual)) {
			var lancamentos = new ArrayList<>(comporLancamentos(cartaoCredito, aberta.getCiclo()));
			lancamentos.addAll(levarSaldoAnterior(aberta));
			aberta.fechar(lancamentos, agora, Fatura.RESPONSAVEL_SISTEMA);
			repositorio.alterar(aberta);
			fechadas++;
			aberta = repositorio.incluir(
					Fatura.abrir(cartaoCredito, aberta.getCiclo().proximo(), agora, Fatura.RESPONSAVEL_SISTEMA));
		}
		return fechadas;
	}

	/**
	 * O que a fatura anterior deixou sem pagar entra nesta, com os encargos do rotativo do vencimento dela
	 * até este fechamento (RN006).
	 */
	private List<LancamentoFatura> levarSaldoAnterior(Fatura aberta) {
		var anterior = repositorio.buscarPorCiclo(aberta.getCartaoCredito(), aberta.getCiclo().anterior())
				.filter(Fatura::podeTransferirSaldo);
		if (anterior.isEmpty()) {
			return List.of();
		}
		var fatura = anterior.get();
		var saldo = fatura.transferirSaldo();
		repositorio.alterar(fatura);
		var lancamentos = new ArrayList<LancamentoFatura>();
		lancamentos.add(LancamentoFatura.saldoRemanescente(fatura, saldo));
		ENCARGO_ROTATIVO.calcular(saldo, fatura.getDataVencimento(), aberta.getDataFechamento(),
				aberta.getDataFechamento(), fatura.getCiclo()).ifPresent(lancamentos::add);
		return lancamentos;
	}

	/**
	 * Registra o pagamento da fatura pelo cliente, na forma escolhida. Ele fica em processamento até a
	 * liquidação, no dia seguinte (RN005 e RN008).
	 */
	public Fatura pagar(FaturaIdentificador identificador, FormaPagamento forma, Optional<BigDecimal> valor) {
		Objects.requireNonNull(identificador);
		Objects.requireNonNull(forma);
		Objects.requireNonNull(valor);
		validarAutorizacao(Optional.of(identificador), FaturaAutorizacoes::getPagar);
		validarExistencia(identificador);
		var fatura = repositorio.buscarPorIdentificador(identificador);
		fatura.pagar(forma, valor, relogio.agora(), getSegurancaServico().getUsuario());
		repositorio.alterar(fatura);
		return fatura;
	}

	/** Parcelas de todas as compras do cartão que caem no ciclo (RN002). */
	private List<LancamentoFatura> comporLancamentos(CartaoCreditoIdentificador cartaoCredito,
			CicloFaturamento ciclo) {
		return compraCartaoRepositorio.pesquisarPorCiclo(cartaoCredito, ciclo).stream()
				.flatMap(compra -> compra.getParcelas().stream().filter(parcela -> parcela.getCiclo().equals(ciclo))
						.map(parcela -> LancamentoFatura.daParcela(compra, parcela)))
				.sorted(LancamentoFatura.ORDEM).toList();
	}

	/**
	 * A fatura aberta do cartão do cliente autenticado. Fica vazia só entre a criação do cartão e a
	 * primeira execução da rotina de faturas.
	 */
	public Optional<Fatura> buscarAberta(CartaoCreditoIdentificador cartaoCredito) {
		Objects.requireNonNull(cartaoCredito);
		validarCartaoDoUsuario(cartaoCredito);
		return repositorio.buscarAberta(cartaoCredito);
	}

	/**
	 * Prévia dos lançamentos da fatura aberta. A fatura só reúne os lançamentos no fechamento; até lá o
	 * cliente acompanha o que vai entrar nela.
	 */
	public List<LancamentoFatura> preverLancamentos(Fatura aberta) {
		Objects.requireNonNull(aberta);
		validarCartaoDoUsuario(aberta.getCartaoCredito());
		return comporLancamentos(aberta.getCartaoCredito(), aberta.getCiclo());
	}

	private void validarCartaoDoUsuario(CartaoCreditoIdentificador cartaoCredito) {
		validarAutorizacao(Optional.empty(), FaturaAutorizacoes::getBuscar);
		validarExistencia(cartaoCreditoRepositorio::existePorIdentificador, cartaoCredito, CARTAO_INEXISTENTE_MODELO);
		var cartao = cartaoCreditoRepositorio.buscarPorIdentificador(cartaoCredito);
		if (!cartao.getTitular().equals(getSegurancaServico().getUsuario())) {
			throw new NaoAutorizadoExcecao(CARTAO_DE_OUTRO_CLIENTE);
		}
	}
}
