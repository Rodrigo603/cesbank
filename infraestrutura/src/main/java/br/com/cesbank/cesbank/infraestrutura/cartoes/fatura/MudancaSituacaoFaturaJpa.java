package br.com.cesbank.cesbank.infraestrutura.cartoes.fatura;

import java.time.LocalDateTime;

import br.com.cesbank.cesbank.dominio.cartoes.fatura.MudancaSituacaoFatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.SituacaoFatura;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Embeddable
public class MudancaSituacaoFaturaJpa {
	@Column(name = "HFT_SITUACAO")
	@Enumerated(EnumType.STRING)
	@NotNull
	private SituacaoFatura situacao;

	@Column(name = "HFT_MOMENTO")
	@NotNull
	private LocalDateTime momento;

	@Column(name = "HFT_RESPONSAVEL")
	@NotNull
	@Size(max = MudancaSituacaoFatura.RESPONSAVEL_TAMANHO)
	private String responsavel;

	protected MudancaSituacaoFaturaJpa() {
	}

	public MudancaSituacaoFaturaJpa(SituacaoFatura situacao, LocalDateTime momento, String responsavel) {
		this.situacao = situacao;
		this.momento = momento;
		this.responsavel = responsavel;
	}

	public SituacaoFatura getSituacao() {
		return situacao;
	}

	public LocalDateTime getMomento() {
		return momento;
	}

	public String getResponsavel() {
		return responsavel;
	}
}
