package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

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
 * Ocorrência de contestação (F012): o cliente contesta uma transação ou compra sua e recebe um protocolo.
 * A ocorrência guarda o prazo de resposta e o histórico de situações, que só muda pelas transições
 * previstas.
 */
public final class Contestacao implements IAgregado<Protocolo> {
	public static final int MOTIVO_TAMANHO = 500;
	public static final String MOTIVO_OBRIGATORIO = "Descreva o motivo da contestação";
	public static final String TRANSICAO_INVALIDA_MODELO = "A contestação não pode passar de %s para %s";

	private final Protocolo protocolo;
	private final String cliente;
	private final ObjetoContestado objeto;
	private final String motivo;
	private final boolean indicioFraude;
	private final LocalDateTime abertaEm;
	private final LocalDate prazoResposta;
	private final List<MudancaSituacaoContestacao> historico;

	public Contestacao(Protocolo protocolo, String cliente, ObjetoContestado objeto, String motivo,
			boolean indicioFraude, LocalDateTime abertaEm, LocalDate prazoResposta,
			Collection<MudancaSituacaoContestacao> historico) {
		this.protocolo = Objects.requireNonNull(protocolo);
		this.cliente = Validate.notBlank(cliente, "Informe o cliente").strip();
		this.objeto = Objects.requireNonNull(objeto);
		Validate.isTrue(objeto.getTitular().equals(this.cliente), "A transação contestada deve pertencer ao cliente");
		Validate.isTrue(motivo != null && !motivo.isBlank(), MOTIVO_OBRIGATORIO);
		this.motivo = motivo.strip();
		Validate.isTrue(this.motivo.length() <= MOTIVO_TAMANHO, "O motivo deve ter no máximo %s caracteres",
				MOTIVO_TAMANHO);
		this.indicioFraude = indicioFraude;
		this.abertaEm = Objects.requireNonNull(abertaEm);
		this.prazoResposta = Objects.requireNonNull(prazoResposta);
		Validate.isTrue(prazoResposta.isAfter(abertaEm.toLocalDate()), "O prazo de resposta é posterior à abertura");
		this.historico = new ArrayList<>(Objects.requireNonNull(historico));
		validarHistorico();
	}

	/** Abre a ocorrência, já com o protocolo e o prazo de resposta (RN001, RN006 e RN007). */
	public static Contestacao abrir(Protocolo protocolo, String cliente, ObjetoContestado objeto, String motivo,
			boolean indicioFraude, LocalDateTime momento, LocalDate prazoResposta) {
		Validate.isTrue(motivo != null && !motivo.isBlank(), MOTIVO_OBRIGATORIO);
		var abertura = new MudancaSituacaoContestacao(SituacaoContestacao.ABERTA, momento, cliente,
				"Contestação aberta pelo cliente");
		return new Contestacao(protocolo, cliente, objeto, motivo, indicioFraude, momento, prazoResposta,
				List.of(abertura));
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

	public SituacaoContestacao getSituacao() {
		return historico.getLast().getSituacao();
	}

	public List<MudancaSituacaoContestacao> getHistorico() {
		return List.copyOf(historico);
	}
}
