package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Contestacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ObjetoContestado;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Protocolo;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.SituacaoContestacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.TipoObjetoContestado;

import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Ocorrência de contestação gravada. A situação é derivada do histórico e fica gravada para as consultas. */
@Entity
@Table(name = "CTS_CONTESTACAO")
public class ContestacaoJpa implements IAgregadoJpa<Contestacao> {
	@Id
	@Column(name = "CTS_PROTOCOLO", length = Protocolo.TAMANHO, updatable = false)
	private String protocolo;

	@Column(name = "CTS_CLIENTE", updatable = false)
	@NotNull
	@Size(max = 50)
	private String cliente;

	@Column(name = "CTS_OBJETO_TIPO", columnDefinition = "varchar(20)", updatable = false)
	@Enumerated(EnumType.STRING)
	@NotNull
	private TipoObjetoContestado objetoTipo;

	@Column(name = "CTS_OBJETO_REFERENCIA", updatable = false)
	@NotNull
	@Size(max = ObjetoContestado.REFERENCIA_TAMANHO)
	private String objetoReferencia;

	@Column(name = "CTS_OBJETO_DESCRICAO", length = ObjetoContestado.DESCRICAO_TAMANHO, updatable = false)
	@NotNull
	@Size(max = ObjetoContestado.DESCRICAO_TAMANHO)
	private String objetoDescricao;

	@Column(name = "CTS_OBJETO_VALOR", updatable = false)
	@NotNull
	private BigDecimal objetoValor;

	@Column(name = "CTS_OBJETO_DATA", updatable = false)
	@NotNull
	private LocalDate objetoData;

	@Column(name = "CTS_MOTIVO", length = Contestacao.MOTIVO_TAMANHO, updatable = false)
	@NotNull
	@Size(max = Contestacao.MOTIVO_TAMANHO)
	private String motivo;

	@Column(name = "CTS_INDICIO_FRAUDE", updatable = false)
	private boolean indicioFraude;

	@Column(name = "CTS_ABERTA_EM", updatable = false)
	@NotNull
	private LocalDateTime abertaEm;

	@Column(name = "CTS_PRAZO_RESPOSTA")
	@NotNull
	private LocalDate prazoResposta;

	@Column(name = "CTS_SITUACAO", columnDefinition = "varchar(20)")
	@Enumerated(EnumType.STRING)
	@NotNull
	private SituacaoContestacao situacao;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "HCT_HISTORICO_CONTESTACAO", joinColumns = @JoinColumn(name = "CTS_PROTOCOLO"))
	@OrderColumn(name = "HCT_INDICE")
	@Valid
	private List<MudancaSituacaoContestacaoJpa> historico = new ArrayList<>();

	protected ContestacaoJpa() {
	}

	public ContestacaoJpa(String protocolo, String cliente, TipoObjetoContestado objetoTipo, String objetoReferencia,
			String objetoDescricao, BigDecimal objetoValor, LocalDate objetoData, String motivo,
			boolean indicioFraude, LocalDateTime abertaEm, LocalDate prazoResposta, SituacaoContestacao situacao,
			List<MudancaSituacaoContestacaoJpa> historico) {
		this.protocolo = protocolo;
		this.cliente = cliente;
		this.objetoTipo = objetoTipo;
		this.objetoReferencia = objetoReferencia;
		this.objetoDescricao = objetoDescricao;
		this.objetoValor = objetoValor;
		this.objetoData = objetoData;
		this.motivo = motivo;
		this.indicioFraude = indicioFraude;
		this.abertaEm = abertaEm;
		this.prazoResposta = prazoResposta;
		this.situacao = situacao;
		this.historico = new ArrayList<>(historico);
	}

	public String getProtocolo() {
		return protocolo;
	}

	public String getCliente() {
		return cliente;
	}

	public TipoObjetoContestado getObjetoTipo() {
		return objetoTipo;
	}

	public String getObjetoReferencia() {
		return objetoReferencia;
	}

	public String getObjetoDescricao() {
		return objetoDescricao;
	}

	public BigDecimal getObjetoValor() {
		return objetoValor;
	}

	public LocalDate getObjetoData() {
		return objetoData;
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
		return situacao;
	}

	public List<MudancaSituacaoContestacaoJpa> getHistorico() {
		return historico;
	}
}
