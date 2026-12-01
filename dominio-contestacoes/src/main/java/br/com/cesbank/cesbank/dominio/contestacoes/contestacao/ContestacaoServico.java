package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.Validate;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.IContestacaoRepositorio;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.IObjetosContestaveis;
import br.com.cesbank.cesbank.dominio.contestacoes.diautil.CalendarioDiasUteis;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;

/**
 * Abertura e consulta das contestações (F012, RN001 a RN004, RN006, RN011 e RN012). É o sujeito do
 * Observer: a cada mudança de situação, avisa os observadores registrados.
 */
public final class ContestacaoServico
		extends AgregadoServicoAbstrato<Protocolo, Contestacao, ContestacaoAutorizacoes> {
	public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Não existe contestação com o protocolo %s";
	public static final String IDENTIFICADOR_EXISTENTE_MODELO = "Já existe uma contestação com o protocolo %s";
	public static final String TRANSACAO_INVALIDA = "A transação contestada deve existir e pertencer ao cliente";
	public static final String PRAZO_ENCERRADO_MODELO = "O prazo para contestar, de 80 dias contados da data da transação, terminou em %s";
	public static final String JA_EM_ABERTO_MODELO = "Já existe a contestação %s em aberto para esta transação";
	public static final int PRAZO_CONTESTACAO_DIAS = 80;
	public static final int PRAZO_ANALISE_DIAS_UTEIS = 10;

	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private final IContestacaoRepositorio repositorio;
	private final IObjetosContestaveis objetosContestaveis;
	private final IRelogio relogio;
	private final CalendarioDiasUteis calendario = new CalendarioDiasUteis();
	private final List<IContestacaoAlteradaObserver> observadores = new ArrayList<>();

	public ContestacaoServico(ISegurancaServico segurancaServico, IContestacaoRepositorio repositorio,
			IObjetosContestaveis objetosContestaveis, IRelogio relogio) {
		super(segurancaServico, repositorio, IDENTIFICADOR_EXISTENTE_MODELO, IDENTIFICADOR_INEXISTENTE_MODELO);
		this.repositorio = Objects.requireNonNull(repositorio);
		this.objetosContestaveis = Objects.requireNonNull(objetosContestaveis);
		this.relogio = Objects.requireNonNull(relogio);
	}

	public void adicionarObservador(IContestacaoAlteradaObserver observador) {
		observadores.add(Objects.requireNonNull(observador));
	}

	private void notificarObservadores(Contestacao contestacao) {
		var evento = new ContestacaoAlterada(contestacao);
		for (var observador : observadores) {
			observador.observarContestacaoAlterada(evento);
		}
	}

	/**
	 * O cliente abre e consulta as próprias contestações; o analista consulta todas. Ninguém inclui, altera
	 * ou exclui diretamente: a ocorrência só muda pelos comandos do processo.
	 */
	@Override
	public ContestacaoAutorizacoes criarAutorizacoes(Optional<Protocolo> identificador) {
		Objects.requireNonNull(identificador);
		var seguranca = getSegurancaServico();
		var analista = seguranca.possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
		var cliente = seguranca.possuiAutorizacao(Autorizacao.USUARIO.name()) && !analista;
		var doCliente = cliente && identificador.map(this::pertenceAoUsuario).orElse(true);
		return new ContestacaoAutorizacoes(false, doCliente || analista, false, false, cliente);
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
		notificarObservadores(incluida);
		return incluida;
	}
}
