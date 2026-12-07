package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ICartaoCreditoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.IContaCorrenteCliente;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoIdentificador;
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

	/** Mais de 5 dias de atraso bloqueiam o cartão (RN009). */
	public static final int DIAS_ATRASO_PARA_BLOQUEIO = 5;

	private static final EncargoFinanceiro ENCARGO_ROTATIVO = new EncargoRotativo();
	private static final EncargoFinanceiro ENCARGO_MORATORIO = new EncargoMoratorio();

	private final IFaturaRepositorio repositorio;
	private final ICompraCartaoRepositorio compraCartaoRepositorio;
	private final ICartaoCreditoRepositorio cartaoCreditoRepositorio;
	private final IRelogio relogio;
	private final IContaCorrenteCliente contaCorrente;

	public FaturaServico(ISegurancaServico segurancaServico, IFaturaRepositorio repositorio,
			ICompraCartaoRepositorio compraCartaoRepositorio, ICartaoCreditoRepositorio cartaoCreditoRepositorio,
			IRelogio relogio, IContaCorrenteCliente contaCorrente) {
		super(segurancaServico, repositorio, IDENTIFICADOR_EXISTENTE_MODELO, IDENTIFICADOR_INEXISTENTE_MODELO);
		this.repositorio = Objects.requireNonNull(repositorio);
		this.compraCartaoRepositorio = Objects.requireNonNull(compraCartaoRepositorio);
		this.cartaoCreditoRepositorio = Objects.requireNonNull(cartaoCreditoRepositorio);
		this.relogio = Objects.requireNonNull(relogio);
		this.contaCorrente = Objects.requireNonNull(contaCorrente);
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
	 * Liquida os pagamentos que já compensaram, marca as faturas vencidas sem o mínimo como em atraso e
	 * fecha, uma a uma, as faturas de ciclos já encerrados, abrindo a do ciclo seguinte. Se o relógio pulou
	 * vários fechamentos, cada ciclo vira uma fatura. Por fim, bloqueia ou desbloqueia o cartão conforme a
	 * inadimplência (RN001, RN007, RN008 e RN009).
	 */
	public int atualizarFaturas(CartaoCreditoIdentificador cartaoCredito) {
		Objects.requireNonNull(cartaoCredito);
		var agora = relogio.agora();
		for (var fatura : repositorio.pesquisarEmCobranca(cartaoCredito)) {
			if (atualizarCobranca(fatura, agora)) {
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
		atualizarBloqueio(cartaoCredito, agora.toLocalDate());
		return fechadas;
	}

	private static boolean atualizarCobranca(Fatura fatura, LocalDateTime agora) {
		var liquidou = fatura.liquidarPagamentos(agora, Fatura.RESPONSAVEL_SISTEMA);
		var atrasou = fatura.verificarAtraso(agora, Fatura.RESPONSAVEL_SISTEMA);
		return liquidou || atrasou;
	}

	/**
	 * O que a fatura anterior deixou sem pagar entra nesta, com os encargos do rotativo do vencimento dela
	 * até este fechamento (RN006). Se ela atrasou, entram também a multa e a mora, mesmo que já tenha sido
	 * paga (RN007).
	 */
	private List<LancamentoFatura> levarSaldoAnterior(Fatura aberta) {
		var encontrada = repositorio.buscarPorCiclo(aberta.getCartaoCredito(), aberta.getCiclo().anterior())
				.filter(Fatura::isDisponivel);
		if (encontrada.isEmpty()) {
			return List.of();
		}
		var anterior = encontrada.get();
		var fechamento = aberta.getDataFechamento();
		atualizarCobranca(anterior, relogio.agora());
		var lancamentos = new ArrayList<LancamentoFatura>();
		if (anterior.podeTransferirCredito()) {
			var credito = anterior.transferirCredito();
			lancamentos.add(new LancamentoFatura(TipoLancamentoFatura.CREDITO_ESTORNO, anterior.getDataVencimento(),
					"Saldo credor da fatura " + anterior.getCiclo().getDescricao(), credito.negate(), Optional.empty()));
		}
		if (anterior.podeTransferirSaldo()) {
			var saldo = anterior.transferirSaldo();
			lancamentos.add(LancamentoFatura.saldoRemanescente(anterior, saldo));
			ENCARGO_ROTATIVO.calcular(saldo, anterior.getDataVencimento(), fechamento, fechamento,
					anterior.getCiclo()).ifPresent(lancamentos::add);
		}
		if (anterior.teveAtraso()) {
			var fimAtraso = anterior.getDataVencimento().plusDays(anterior.calcularDiasAtraso(fechamento));
			ENCARGO_MORATORIO.calcular(anterior.getValorEmAtraso(), anterior.getDataVencimento(), fimAtraso,
					fechamento, anterior.getCiclo()).ifPresent(lancamentos::add);
		}
		repositorio.alterar(anterior);
		return lancamentos;
	}

	/**
	 * Bloqueia o cartão ativo quando alguma fatura passa de 5 dias de atraso sem regularização, e desfaz o
	 * bloqueio quando o atraso é regularizado. Só desbloqueia o que a própria fatura bloqueou: o bloqueio
	 * feito pelo cliente continua (RN009).
	 */
	private void atualizarBloqueio(CartaoCreditoIdentificador cartaoCredito, LocalDate hoje) {
		var inadimplente = repositorio.pesquisarEmCobranca(cartaoCredito).stream()
				.filter(fatura -> fatura.getSituacao() == SituacaoFatura.EM_ATRASO)
				.filter(fatura -> ChronoUnit.DAYS.between(fatura.getDataVencimento(),
						hoje) > DIAS_ATRASO_PARA_BLOQUEIO)
				.filter(fatura -> !regularizadaNaFaturaSeguinte(fatura)).findFirst();
		var bloqueadora = repositorio.buscarQueBloqueouCartao(cartaoCredito);
		var cartao = cartaoCreditoRepositorio.buscarPorIdentificador(cartaoCredito);
		if (inadimplente.isPresent() && bloqueadora.isEmpty()
				&& cartao.getSituacao() == CartaoCredito.Situacao.ATIVO) {
			cartao.bloquear();
			cartaoCreditoRepositorio.alterar(cartao);
			inadimplente.get().registrarBloqueioDoCartao();
			repositorio.alterar(inadimplente.get());
		} else if (inadimplente.isEmpty() && bloqueadora.isPresent()) {
			if (cartao.getSituacao() == CartaoCredito.Situacao.BLOQUEADO) {
				cartao.desbloquear();
				cartaoCreditoRepositorio.alterar(cartao);
			}
			bloqueadora.get().liberarBloqueioDoCartao();
			repositorio.alterar(bloqueadora.get());
		}
	}

	/**
	 * Uma fatura em atraso cujo saldo já foi para a fatura seguinte fica regularizada quando a seguinte
	 * recebe, liquidado, ao menos o seu mínimo, que inclui o saldo levado.
	 */
	private boolean regularizadaNaFaturaSeguinte(Fatura fatura) {
		if (fatura.getSaldoTransferido().isEmpty()) {
			return false;
		}
		return repositorio.buscarPorCiclo(fatura.getCartaoCredito(), fatura.getCiclo().proximo())
				.filter(seguinte -> seguinte.getValorPago().compareTo(seguinte.getValorMinimo()) >= 0).isPresent();
	}

	/**
	 * Tira da cobrança a compra contestada (F012, RN011): ela fica marcada com o protocolo, seus lançamentos
	 * nas faturas em cobrança saem do total e do mínimo, e as parcelas seguintes entram suspensas. É chamada
	 * pela contestação, que já conferiu a titularidade.
	 */
	public void suspenderCobrancaPorContestacao(CompraCartaoIdentificador compra, String protocolo) {
		Objects.requireNonNull(compra);
		var contestada = compraCartaoRepositorio.buscarPorIdentificador(compra);
		contestada.suspenderPorContestacao(protocolo);
		compraCartaoRepositorio.alterar(contestada);
		for (var fatura : repositorio.pesquisarEmCobranca(contestada.getCartaoCredito())) {
			if (fatura.suspenderLancamentosDaCompra(compra)) {
				repositorio.alterar(fatura);
			}
		}
	}

	/**
	 * Devolve à cobrança a compra cuja contestação foi decidida (F012, RN008 e RN011): o que ficou suspenso
	 * nas faturas fechadas volta como cobrança retomada na fatura aberta. Se procedente, entra também o crédito
	 * por estorno no valor devolvido; se improcedente, entram os encargos do rotativo sobre o que estava
	 * suspenso, do vencimento de cada fatura até o próximo fechamento. É chamada pela contestação.
	 */
	public void resolverContestacao(CompraCartaoIdentificador compra, String protocolo, boolean procedente,
			BigDecimal valorDevolvido) {
		Objects.requireNonNull(compra);
		Objects.requireNonNull(valorDevolvido);
		var contestada = compraCartaoRepositorio.buscarPorIdentificador(compra);
		contestada.encerrarContestacao(protocolo);
		compraCartaoRepositorio.alterar(contestada);
		var cartao = contestada.getCartaoCredito();
		var aberta = repositorio.buscarAberta(cartao)
				.orElseThrow(() -> new IllegalStateException("O cartão não tem fatura aberta"));
		var hoje = relogio.hoje();
		var retomado = BigDecimal.ZERO.setScale(2);
		for (var fatura : repositorio.pesquisarDisponiveis(cartao)) {
			var valor = fatura.retomarLancamentosDaCompra(compra);
			if (valor.signum() > 0) {
				repositorio.alterar(fatura);
				retomado = retomado.add(valor);
				if (!procedente && fatura.getDataVencimento().isBefore(aberta.getDataFechamento())) {
					ENCARGO_ROTATIVO.calcular(valor, fatura.getDataVencimento(), aberta.getDataFechamento(),
							aberta.getDataFechamento(), fatura.getCiclo()).ifPresent(aberta::incluirLancamento);
				}
			}
		}
		var estabelecimento = contestada.getEstabelecimento();
		if (retomado.signum() > 0) {
			aberta.incluirLancamento(new LancamentoFatura(TipoLancamentoFatura.COMPRA, hoje,
					"Cobrança retomada após a contestação %s: %s".formatted(protocolo, estabelecimento), retomado,
					Optional.of(compra)));
		}
		if (procedente && valorDevolvido.signum() > 0) {
			aberta.incluirLancamento(new LancamentoFatura(TipoLancamentoFatura.CREDITO_ESTORNO, hoje,
					"Estorno da contestação %s: %s".formatted(protocolo, estabelecimento), valorDevolvido.negate(),
					Optional.of(compra)));
		}
		repositorio.alterar(aberta);
	}

	/**
	 * Registra o pagamento da fatura pelo cliente, na forma escolhida. O valor sai da conta corrente na hora
	 * e o pagamento fica em processamento até a liquidação, no dia seguinte, quando libera o limite (RN005 e
	 * RN008). Sem saldo na conta, nada muda.
	 */
	public Fatura pagar(FaturaIdentificador identificador, FormaPagamento forma, Optional<BigDecimal> valor) {
		Objects.requireNonNull(identificador);
		Objects.requireNonNull(forma);
		Objects.requireNonNull(valor);
		validarAutorizacao(Optional.of(identificador), FaturaAutorizacoes::getPagar);
		validarExistencia(identificador);
		var fatura = repositorio.buscarPorIdentificador(identificador);
		var cliente = getSegurancaServico().getUsuario();
		var aPagar = fatura.calcularPagamento(forma, valor);
		contaCorrente.exigirDebito(cliente, aPagar,
				"FATURA-%s-%d".formatted(identificador, fatura.getPagamentos().size() + 1),
				"Pagamento da fatura %s do cartão".formatted(fatura.getCiclo().getDescricao()));
		fatura.pagar(forma, Optional.of(aPagar), relogio.agora(), cliente);
		repositorio.alterar(fatura);
		return fatura;
	}

	/** Parcelas de todas as compras do cartão que caem no ciclo, menos as antecipadas (RN002 e RN010). */
	private List<LancamentoFatura> comporLancamentos(CartaoCreditoIdentificador cartaoCredito,
			CicloFaturamento ciclo) {
		return compraCartaoRepositorio.pesquisarPorCiclo(cartaoCredito, ciclo).stream()
				.flatMap(compra -> compra.parcelasAFaturar(ciclo).stream()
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
		var previstos = new ArrayList<>(aberta.getLancamentos());
		previstos.addAll(comporLancamentos(aberta.getCartaoCredito(), aberta.getCiclo()));
		previstos.sort(LancamentoFatura.ORDEM);
		return previstos;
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
