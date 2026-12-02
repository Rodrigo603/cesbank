package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.Validate;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;

/**
 * Ocorrência de contestação (F012): o cliente contesta uma transação ou compra sua e recebe um protocolo. O
 * analista inicia a análise, pode prorrogar o prazo uma vez, decide e encerra. A decisão procedente leva a
 * uma devolução. Cada mudança de situação fica no histórico.
 */
public final class Contestacao implements IAgregado<Protocolo> {
	public static final int MOTIVO_TAMANHO = 500;
	public static final int JUSTIFICATIVA_TAMANHO = 500;
	public static final String MOTIVO_OBRIGATORIO = "Descreva o motivo da contestação";
	public static final String TRANSICAO_INVALIDA_MODELO = "A contestação não pode passar de %s para %s";
	public static final String PRORROGACAO_UNICA = "A prorrogação é admitida uma única vez";
	public static final String PRORROGACAO_SEM_JUSTIFICATIVA = "Justifique a prorrogação";
	public static final String PRORROGACAO_FORA_DE_ANALISE = "Só uma contestação aberta ou em análise pode ser prorrogada";
	public static final String DECISAO_SEM_JUSTIFICATIVA = "Justifique a decisão improcedente";
	public static final String DEVOLUCAO_ACIMA_MODELO = "A devolução não pode passar do valor contestado, de %s";
	public static final String DEVOLUCAO_PENDENTE = "A devolução precisa ser efetivada antes do encerramento";

	private final Protocolo protocolo;
	private final String cliente;
	private final ObjetoContestado objeto;
	private final String motivo;
	private final boolean indicioFraude;
	private final LocalDateTime abertaEm;
	private LocalDate prazoResposta;
	private Optional<String> justificativaProrrogacao;
	private Optional<String> justificativaDecisao;
	private Optional<DevolucaoContestacao> devolucao;
	private Optional<BloqueioCautelar> bloqueio;
	private final List<MudancaSituacaoContestacao> historico;

	public Contestacao(Protocolo protocolo, String cliente, ObjetoContestado objeto, String motivo,
			boolean indicioFraude, LocalDateTime abertaEm, LocalDate prazoResposta,
			Collection<MudancaSituacaoContestacao> historico) {
		this(protocolo, cliente, objeto, motivo, indicioFraude, abertaEm, prazoResposta, Optional.empty(),
				Optional.empty(), Optional.empty(), Optional.empty(), historico);
	}

	public Contestacao(Protocolo protocolo, String cliente, ObjetoContestado objeto, String motivo,
			boolean indicioFraude, LocalDateTime abertaEm, LocalDate prazoResposta,
			Optional<String> justificativaProrrogacao, Optional<String> justificativaDecisao,
			Optional<DevolucaoContestacao> devolucao, Optional<BloqueioCautelar> bloqueio,
			Collection<MudancaSituacaoContestacao> historico) {
		this.protocolo = Objects.requireNonNull(protocolo);
		this.cliente = Validate.notBlank(cliente, "Informe o cliente").strip();
		this.objeto = Objects.requireNonNull(objeto);
		Validate.isTrue(objeto.getTitular().equals(this.cliente), "A transação contestada deve pertencer ao cliente");
		this.motivo = validarTexto(motivo, MOTIVO_OBRIGATORIO, MOTIVO_TAMANHO);
		this.indicioFraude = indicioFraude;
		this.abertaEm = Objects.requireNonNull(abertaEm);
		this.prazoResposta = Objects.requireNonNull(prazoResposta);
		Validate.isTrue(prazoResposta.isAfter(abertaEm.toLocalDate()), "O prazo de resposta é posterior à abertura");
		this.justificativaProrrogacao = Objects.requireNonNull(justificativaProrrogacao);
		this.justificativaDecisao = Objects.requireNonNull(justificativaDecisao);
		this.devolucao = Objects.requireNonNull(devolucao);
		this.bloqueio = Objects.requireNonNull(bloqueio);
		Validate.isTrue(bloqueio.isEmpty() || objeto.getTipo() == TipoObjetoContestado.TRANSACAO_CONTA,
				"Só uma transação da conta tem bloqueio cautelar");
		this.historico = new ArrayList<>(Objects.requireNonNull(historico));
		validarHistorico();
		devolucao.ifPresent(d -> Validate.isTrue(d.getValor().compareTo(objeto.getValor()) <= 0,
				DEVOLUCAO_ACIMA_MODELO, Moeda.formatar(objeto.getValor())));
	}

	/** Abre a ocorrência, já com o protocolo e o prazo de resposta (RN001, RN006 e RN007). */
	public static Contestacao abrir(Protocolo protocolo, String cliente, ObjetoContestado objeto, String motivo,
			boolean indicioFraude, LocalDateTime momento, LocalDate prazoResposta) {
		validarTexto(motivo, MOTIVO_OBRIGATORIO, MOTIVO_TAMANHO);
		var abertura = new MudancaSituacaoContestacao(SituacaoContestacao.ABERTA, momento, cliente,
				"Contestação aberta pelo cliente");
		var bloqueio = indicioFraude && objeto.getTipo() == TipoObjetoContestado.TRANSACAO_CONTA
				? Optional.of(new BloqueioCautelar(objeto.getValor(), momento, Optional.empty()))
				: Optional.<BloqueioCautelar>empty();
		return new Contestacao(protocolo, cliente, objeto, motivo, indicioFraude, momento, prazoResposta,
				Optional.empty(), Optional.empty(), Optional.empty(), bloqueio, List.of(abertura));
	}

	private static String validarTexto(String texto, String mensagem, int tamanho) {
		Validate.isTrue(texto != null && !texto.isBlank(), mensagem);
		var limpo = texto.strip();
		Validate.isTrue(limpo.length() <= tamanho, "O texto deve ter no máximo %s caracteres", tamanho);
		return limpo;
	}

	private void validarHistorico() {
		Validate.notEmpty(historico, "A contestação precisa de histórico de situações");
		Validate.isTrue(historico.getFirst().getSituacao() == SituacaoContestacao.ABERTA,
				"Toda contestação começa aberta");
		for (var i = 1; i < historico.size(); i++) {
			var anterior = historico.get(i - 1).getSituacao();
			var atual = historico.get(i).getSituacao();
			Validate.isTrue(anterior.podeMudarPara(atual), TRANSICAO_INVALIDA_MODELO, anterior, atual);
		}
	}

	/** O analista começa a analisar a ocorrência (RN007). */
	public void iniciarAnalise(LocalDateTime momento, String analista) {
		mudarSituacao(SituacaoContestacao.EM_ANALISE, momento, analista, "Análise iniciada");
	}

	/**
	 * Estende o prazo de resposta uma única vez, por igual período e com justificativa (RN006). O novo prazo é
	 * calculado pelo serviço, que conhece os dias úteis.
	 */
	public void prorrogar(String justificativa, LocalDate novoPrazo) {
		Objects.requireNonNull(novoPrazo);
		var situacao = getSituacao();
		if (situacao != SituacaoContestacao.ABERTA && situacao != SituacaoContestacao.EM_ANALISE) {
			throw new IllegalStateException(PRORROGACAO_FORA_DE_ANALISE);
		}
		if (justificativaProrrogacao.isPresent()) {
			throw new IllegalStateException(PRORROGACAO_UNICA);
		}
		var texto = validarTexto(justificativa, PRORROGACAO_SEM_JUSTIFICATIVA, JUSTIFICATIVA_TAMANHO);
		Validate.isTrue(novoPrazo.isAfter(prazoResposta), "O novo prazo deve ser posterior ao atual");
		justificativaProrrogacao = Optional.of(texto);
		prazoResposta = novoPrazo;
	}

	/** Decide a favor do cliente, com a devolução total ou parcial e o motivo codificado (RN007 e RN008). */
	public void decidirProcedente(MotivoDevolucao motivoDevolucao, BigDecimal valor, LocalDateTime momento,
			String analista) {
		Objects.requireNonNull(motivoDevolucao);
		Objects.requireNonNull(valor);
		validarTransicao(SituacaoContestacao.PROCEDENTE);
		Validate.isTrue(valor.compareTo(objeto.getValor()) <= 0, DEVOLUCAO_ACIMA_MODELO,
				Moeda.formatar(objeto.getValor()));
		var nova = DevolucaoContestacao.solicitar(motivoDevolucao, valor, momento);
		mudarSituacao(SituacaoContestacao.PROCEDENTE, momento, analista, "Devolução de %s (%s)"
				.formatted(Moeda.formatar(nova.getValor()), motivoDevolucao));
		devolucao = Optional.of(nova);
	}

	/** Decide contra o cliente, com justificativa (RN007). */
	public void decidirImprocedente(String justificativa, LocalDateTime momento, String analista) {
		validarTransicao(SituacaoContestacao.IMPROCEDENTE);
		var texto = validarTexto(justificativa, DECISAO_SEM_JUSTIFICATIVA, JUSTIFICATIVA_TAMANHO);
		mudarSituacao(SituacaoContestacao.IMPROCEDENTE, momento, analista, texto);
		justificativaDecisao = Optional.of(texto);
	}

	/** Registra que a devolução aconteceu, dentro do prazo do motivo (RN009). */
	public void efetivarDevolucao(LocalDateTime momento) {
		var atual = devolucao.orElseThrow(() -> new IllegalStateException("Não há devolução a efetivar"));
		devolucao = Optional.of(atual.efetivar(momento));
	}

	/** Libera o valor retido na conta que recebeu a transação, se houver bloqueio em vigor (RN005). */
	public boolean liberarBloqueio(LocalDateTime momento) {
		if (bloqueio.isEmpty() || bloqueio.get().isLiberado()) {
			return false;
		}
		bloqueio = Optional.of(bloqueio.get().liberar(momento));
		return true;
	}

	/** Devolução decidida que ainda não aconteceu. */
	public boolean isDevolucaoPendente() {
		return devolucao.map(d -> !d.isEfetivada()).orElse(false);
	}

	/** Encerra a ocorrência decidida; a procedente só depois de a devolução ser efetivada (RN007). */
	public void encerrar(LocalDateTime momento, String analista) {
		validarTransicao(SituacaoContestacao.ENCERRADA);
		if (getSituacao() == SituacaoContestacao.PROCEDENTE
				&& !devolucao.map(DevolucaoContestacao::isEfetivada).orElse(false)) {
			throw new IllegalStateException(DEVOLUCAO_PENDENTE);
		}
		mudarSituacao(SituacaoContestacao.ENCERRADA, momento, analista, "Ocorrência encerrada");
	}

	/** O prazo de resposta passou sem decisão. */
	public boolean isPrazoVencido(LocalDate hoje) {
		var situacao = getSituacao();
		return (situacao == SituacaoContestacao.ABERTA || situacao == SituacaoContestacao.EM_ANALISE)
				&& hoje.isAfter(prazoResposta);
	}

	private void validarTransicao(SituacaoContestacao nova) {
		if (!getSituacao().podeMudarPara(nova)) {
			throw new IllegalStateException(TRANSICAO_INVALIDA_MODELO.formatted(getSituacao(), nova));
		}
	}

	private void mudarSituacao(SituacaoContestacao nova, LocalDateTime momento, String responsavel, String detalhe) {
		validarTransicao(nova);
		historico.add(new MudancaSituacaoContestacao(nova, momento, responsavel, detalhe));
	}

	@Override
	public Optional<Protocolo> getIdentificador() {
		return Optional.of(protocolo);
	}

	public Protocolo getProtocolo() {
		return protocolo;
	}

	public String getCliente() {
		return cliente;
	}

	public ObjetoContestado getObjeto() {
		return objeto;
	}

	public String getMotivo() {
		return motivo;
	}

	public boolean isIndicioFraude() {
		return indicioFraude;
	}

	public LocalDateTime getAbertaEm() {
		return abertaEm;
	}

	public LocalDate getPrazoResposta() {
		return prazoResposta;
	}

	public boolean isProrrogada() {
		return justificativaProrrogacao.isPresent();
	}

	public Optional<String> getJustificativaProrrogacao() {
		return justificativaProrrogacao;
	}

	public Optional<String> getJustificativaDecisao() {
		return justificativaDecisao;
	}

	public Optional<DevolucaoContestacao> getDevolucao() {
		return devolucao;
	}

	public Optional<BloqueioCautelar> getBloqueio() {
		return bloqueio;
	}

	public SituacaoContestacao getSituacao() {
		return historico.getLast().getSituacao();
	}

	public List<MudancaSituacaoContestacao> getHistorico() {
		return List.copyOf(historico);
	}
}
