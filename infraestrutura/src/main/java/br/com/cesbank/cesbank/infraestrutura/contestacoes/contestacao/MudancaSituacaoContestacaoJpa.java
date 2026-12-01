package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import java.time.LocalDateTime;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.MudancaSituacaoContestacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.SituacaoContestacao;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Embeddable
public class MudancaSituacaoContestacaoJpa {
	@Column(name = "HCT_SITUACAO", columnDefinition = "varchar(20)")
	@Enumerated(EnumType.STRING)
	@NotNull
	private SituacaoContestacao situacao;

	@Column(name = "HCT_MOMENTO")
	@NotNull
	private LocalDateTime momento;

	@Column(name = "HCT_RESPONSAVEL")
	@NotNull
	@Size(max = MudancaSituacaoContestacao.RESPONSAVEL_TAMANHO)
	private String responsavel;

	@Column(name = "HCT_DETALHE", length = MudancaSituacaoContestacao.DETALHE_TAMANHO)
	@NotNull
	@Size(max = MudancaSituacaoContestacao.DETALHE_TAMANHO)
	private String detalhe;

	protected MudancaSituacaoContestacaoJpa() {
	}

	public MudancaSituacaoContestacaoJpa(SituacaoContestacao situacao, LocalDateTime momento, String responsavel,
			String detalhe) {
		this.situacao = situacao;
		this.momento = momento;
		this.responsavel = responsavel;
		this.detalhe = detalhe;
	}

	public SituacaoContestacao getSituacao() {
		return situacao;
	}

	public LocalDateTime getMomento() {
		return momento;
	}

	public String getResponsavel() {
		return responsavel;
	}

	public String getDetalhe() {
		return detalhe;
	}
}
