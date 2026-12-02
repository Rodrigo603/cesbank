package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.Validate;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.IContaContestada;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.IContestacaoRepositorio;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.IObjetosContestaveis;
import br.com.cesbank.cesbank.dominio.contestacoes.diautil.CalendarioDiasUteis;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;

/**
 * Abertura, análise, decisão e encerramento das contestações (F012, RN001 a RN004 e RN006 a RN012). É o
 * sujeito do Observer: a cada mudança, avisa os observadores registrados.
 */
public final class ContestacaoServico
		extends AgregadoServicoAbstrato<Protocolo, Contestacao, ContestacaoAutorizacoes> {
	public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Não existe contestação com o protocolo %s";
	public static final String IDENTIFICADOR_EXISTENTE_MODELO = "Já existe uma contestação com o protocolo %s";
	public static final String TRANSACAO_INVALIDA = "A transação contestada deve existir e pertencer ao cliente";
	public static final String PRAZO_ENCERRADO_MODELO = "O prazo para contestar, de 80 dias contados da data da transação, terminou em %s";
	public static final String JA_EM_ABERTO_MODELO = "Já existe a contestação %s em aberto para esta transação";
	public static final String DEVOLUCAO_INCOMPLETA = "Informe o motivo e o valor da devolução";
	public static final int PRAZO_CONTESTACAO_DIAS = 80;
	public static final int PRAZO_ANALISE_DIAS_UTEIS = 10;

	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private final IContestacaoRepositorio repositorio;
	private final IObjetosContestaveis objetosContestaveis;
	private final IContaContestada contaContestada;
	private final IRelogio relogio;
	private final CalendarioDiasUteis calendario = new CalendarioDiasUteis();
	private final List<IContestacaoAlteradaObserver> observadores = new ArrayList<>();

	public ContestacaoServico(ISegurancaServico segurancaServico, IContestacaoRepositorio repositorio,
			IObjetosContestaveis objetosContestaveis, IContaContestada contaContestada, IRelogio relogio) {
		super(segurancaServico, repositorio, IDENTIFICADOR_EXISTENTE_MODELO, IDENTIFICADOR_INEXISTENTE_MODELO);
		this.repositorio = Objects.requireNonNull(repositorio);
		this.objetosContestaveis = Objects.requireNonNull(objetosContestaveis);
		this.contaContestada = Objects.requireNonNull(contaContestada);
		this.relogio = Objects.requireNonNull(relogio);
	}

	public void adicionarObservador(IContestacaoAlteradaObserver observador) {
		observadores.add(Objects.requireNonNull(observador));
	}

	private void notificarObservadores(Contestacao contestacao, TipoAlteracaoContestacao tipo, LocalDateTime momento) {
		var evento = new ContestacaoAlterada(contestacao, tipo, momento);
		for (var observador : observadores) {
			observador.observarContestacaoAlterada(evento);
		}
	}

	/**
	 * O cliente abre e consulta as próprias contestações; o analista consulta todas e conduz a análise.
	 * Ninguém inclui, altera ou exclui diretamente: a ocorrência só muda pelos comandos do processo.
	 */
	@Override
	public ContestacaoAutorizacoes criarAutorizacoes(Optional<Protocolo> identificador) {
		Objects.requireNonNull(identificador);
		var seguranca = getSegurancaServico();
		var analista = seguranca.possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
		var cliente = seguranca.possuiAutorizacao(Autorizacao.USUARIO.name()) && !analista;
		var doCliente = cliente && identificador.map(this::pertenceAoUsuario).orElse(true);
		return new ContestacaoAutorizacoes(false, doCliente || analista, false, false, cliente, analista);
	}

	private boolean pertenceAoUsuario(Protocolo protocolo) {
		return !repositorio.existePorIdentificador(protocolo)
				|| repositorio.buscarPorIdentificador(protocolo).getCliente().equals(getSegurancaServico().getUsuario());
	}

	/**
	 * Abre a contestação de uma transação do cliente: confere a titularidade, o prazo de 80 dias e se já
	 * existe ocorrência em aberto, emite o protocolo, calcula o prazo de resposta em dias úteis e avisa os
	 * observadores (RN001 a RN004, RN006, RN011 e RN012).
	 */
	public Contestacao abrir(TipoObjetoContestado tipo, String referencia, String motivo, boolean indicioFraude) {
		Objects.requireNonNull(tipo);
		Objects.requireNonNull(referencia);
		validarAutorizacao(Optional.empty(), ContestacaoAutorizacoes::getAbrir);
		Validate.isTrue(motivo != null && !motivo.isBlank(), Contestacao.MOTIVO_OBRIGATORIO);
		var cliente = getSegurancaServico().getUsuario();
		var objeto = objetosContestaveis.buscar(tipo, referencia).filter(o -> o.getTitular().equals(cliente))
				.orElseThrow(() -> new IllegalArgumentException(TRANSACAO_INVALIDA));

		var agora = relogio.agora();
		var limite = objeto.getData().plusDays(PRAZO_CONTESTACAO_DIAS);
		if (ChronoUnit.DAYS.between(objeto.getData(), agora.toLocalDate()) > PRAZO_CONTESTACAO_DIAS) {
			throw new IllegalStateException(PRAZO_ENCERRADO_MODELO.formatted(limite.format(DATA)));
		}
		repositorio.buscarEmAberto(tipo, objeto.getReferencia()).ifPresent(aberta -> {
			throw new IllegalStateException(JA_EM_ABERTO_MODELO.formatted(aberta.getProtocolo()));
		});

		var ano = agora.getYear();
		var sequencial = repositorio.buscarUltimoProtocolo(ano).map(Protocolo::getSequencial).orElse(0L) + 1;
		var prazo = calendario.somarDiasUteis(agora.toLocalDate(), PRAZO_ANALISE_DIAS_UTEIS);
		var contestacao = Contestacao.abrir(Protocolo.de(ano, sequencial), cliente, objeto, motivo, indicioFraude,
				agora, prazo);
		var incluida = repositorio.incluir(contestacao);
		notificarObservadores(incluida, TipoAlteracaoContestacao.SITUACAO, agora);
		return incluida;
	}

	/** O analista começa a analisar a ocorrência (RN007). */
	public Contestacao iniciarAnalise(Protocolo protocolo) {
		var contestacao = buscarParaAnalise(protocolo);
		var agora = relogio.agora();
		contestacao.iniciarAnalise(agora, getSegurancaServico().getUsuario());
		return salvarENotificar(contestacao, TipoAlteracaoContestacao.SITUACAO, agora);
	}

	/** Prorroga o prazo uma única vez, por mais 10 dias úteis contados do prazo atual (RN006). */
	public Contestacao prorrogar(Protocolo protocolo, String justificativa) {
		var contestacao = buscarParaAnalise(protocolo);
		var novoPrazo = calendario.somarDiasUteis(contestacao.getPrazoResposta(), PRAZO_ANALISE_DIAS_UTEIS);
		contestacao.prorrogar(justificativa, novoPrazo);
		return salvarENotificar(contestacao, TipoAlteracaoContestacao.PRORROGACAO, relogio.agora());
	}

	/**
	 * Registra a decisão. Procedente exige o motivo e o valor da devolução; improcedente exige justificativa.
	 * A devolução numa compra do cartão vira crédito por estorno na fatura, efetivado na hora pela cobrança
	 * (RN007, RN008, RN009 e RN011).
	 */
	public Contestacao decidir(Protocolo protocolo, boolean procedente, Optional<MotivoDevolucao> motivo,
			Optional<BigDecimal> valor, String justificativa) {
		Objects.requireNonNull(motivo);
		Objects.requireNonNull(valor);
		var contestacao = buscarParaAnalise(protocolo);
		var agora = relogio.agora();
		var analista = getSegurancaServico().getUsuario();
		if (procedente) {
			Validate.isTrue(motivo.isPresent() && valor.isPresent(), DEVOLUCAO_INCOMPLETA);
			contestacao.decidirProcedente(motivo.orElseThrow(), valor.orElseThrow(), agora, analista);
		} else {
			contestacao.decidirImprocedente(justificativa, agora, analista);
			contestacao.liberarBloqueio(agora);
		}
		salvarENotificar(contestacao, TipoAlteracaoContestacao.SITUACAO, agora);
		if (procedente && contestacao.getObjeto().getTipo() == TipoObjetoContestado.COMPRA_CARTAO) {
			contestacao.efetivarDevolucao(agora);
			salvarENotificar(contestacao, TipoAlteracaoContestacao.DEVOLUCAO_EFETIVADA, agora);
		}
		return contestacao;
	}

	/**
	 * Rotina do sistema: efetiva as devoluções pendentes das transações da conta, dentro do prazo do motivo.
	 * A conta que recebeu é debitada, já sem o bloqueio cautelar, e a de origem é creditada (RN008 e RN009).
	 * Uma devolução que não pode ser feita agora, por exemplo por falta de saldo, fica pendente. Devolve
	 * quantas foram efetivadas.
	 */
	public int efetivarDevolucoesPendentes() {
		var efetivadas = 0;
		for (var contestacao : repositorio.pesquisarDevolucoesPendentes()) {
			if (contestacao.getObjeto().getTipo() != TipoObjetoContestado.TRANSACAO_CONTA) {
				continue;
			}
			var agora = relogio.agora();
			var devolucao = contestacao.getDevolucao().orElseThrow();
			var bloqueado = contestacao.getBloqueio().filter(b -> !b.isLiberado()).map(BloqueioCautelar::getValor)
					.orElse(BigDecimal.ZERO);
			if (!devolucao.podeEfetivarEm(agora)) {
				continue;
			}
			try {
				contaContestada.devolver(contestacao.getObjeto().getReferencia(), devolucao.getValor(),
						devolucao.getMotivo(), bloqueado);
			} catch (IllegalStateException | IllegalArgumentException falha) {
				continue;
			}
			contestacao.efetivarDevolucao(agora);
			contestacao.liberarBloqueio(agora);
			salvarENotificar(contestacao, TipoAlteracaoContestacao.DEVOLUCAO_EFETIVADA, agora);
			efetivadas++;
		}
		return efetivadas;
	}

	/** Encerra a ocorrência decidida (RN007 e RN012). */
	public Contestacao encerrar(Protocolo protocolo) {
		var contestacao = buscarParaAnalise(protocolo);
		var agora = relogio.agora();
		contestacao.encerrar(agora, getSegurancaServico().getUsuario());
		return salvarENotificar(contestacao, TipoAlteracaoContestacao.SITUACAO, agora);
	}

	private Contestacao buscarParaAnalise(Protocolo protocolo) {
		Objects.requireNonNull(protocolo);
		validarAutorizacao(Optional.of(protocolo), ContestacaoAutorizacoes::getAnalisar);
		validarExistencia(protocolo);
		return repositorio.buscarPorIdentificador(protocolo);
	}

	private Contestacao salvarENotificar(Contestacao contestacao, TipoAlteracaoContestacao tipo,
			LocalDateTime momento) {
		repositorio.alterar(contestacao);
		notificarObservadores(contestacao, tipo, momento);
		return contestacao;
	}
}
