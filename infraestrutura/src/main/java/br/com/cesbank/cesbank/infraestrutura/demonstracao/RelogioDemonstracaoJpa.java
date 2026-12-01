package br.com.cesbank.cesbank.infraestrutura.demonstracao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Dias avançados no relógio da demonstração, numa única linha. */
@Entity
@Table(name = "DMO_RELOGIO")
public class RelogioDemonstracaoJpa {
	public static final int LINHA_UNICA = 1;

	@Id
	@Column(name = "DMO_ID")
	private int identificador = LINHA_UNICA;

	@Column(name = "DMO_DIAS_AVANCADOS")
	private long diasAvancados;

	protected RelogioDemonstracaoJpa() {
	}

	public RelogioDemonstracaoJpa(long diasAvancados) {
		this.diasAvancados = diasAvancados;
	}

	public long getDiasAvancados() {
		return diasAvancados;
	}
}
