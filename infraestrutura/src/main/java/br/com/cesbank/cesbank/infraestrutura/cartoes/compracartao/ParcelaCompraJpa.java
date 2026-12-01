package br.com.cesbank.cesbank.infraestrutura.cartoes.compracartao;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.dominio.cartoes.fatura.CicloFaturamento;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Embeddable
public class ParcelaCompraJpa {
	@Column(name = "PCC_NUMERO")
	private int numero;

	@Column(name = "PCC_QUANTIDADE")
	private int quantidade;

	@Column(name = "PCC_PRINCIPAL")
	@NotNull
	private BigDecimal principal;

	@Column(name = "PCC_ENCARGOS")
	@NotNull
	private BigDecimal encargos;

	@Column(name = "PCC_CICLO")
	@NotNull
	@Size(max = CicloFaturamento.TAMANHO)
	private String ciclo;

	@Column(name = "PCC_ANTECIPADA_EM")
	private @Nullable LocalDate antecipadaEm;

	protected ParcelaCompraJpa() {
	}

	public ParcelaCompraJpa(int numero, int quantidade, BigDecimal principal, BigDecimal encargos, String ciclo,
			@Nullable LocalDate antecipadaEm) {
		this.numero = numero;
		this.quantidade = quantidade;
		this.principal = principal;
		this.encargos = encargos;
		this.ciclo = ciclo;
		this.antecipadaEm = antecipadaEm;
	}

	public @Nullable LocalDate getAntecipadaEm() {
		return antecipadaEm;
	}

	public int getNumero() {
		return numero;
	}

	public int getQuantidade() {
		return quantidade;
	}

	public BigDecimal getPrincipal() {
		return principal;
	}

	public BigDecimal getEncargos() {
		return encargos;
	}

	public String getCiclo() {
		return ciclo;
	}
}
