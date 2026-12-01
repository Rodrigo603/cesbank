package br.com.cesbank.cesbank.infraestrutura.investimentos.aplicacao;

import br.com.cesbank.cesbank.dominio.investimentos.aplicacao.RegistroResgate;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

@Embeddable
public class RegistroResgateJpa {
  @NotNull
  @Column(name = "ARG_DATA")
  private LocalDate data;

  @NotNull
  @Column(name = "ARG_VALOR_BRUTO", precision = 17, scale = 2)
  private BigDecimal valorBruto;

  @NotNull
  @Column(name = "ARG_IMPOSTO_RENDA", precision = 17, scale = 2)
  private BigDecimal impostoRenda;

  @NotNull
  @Column(name = "ARG_IOF", precision = 17, scale = 2)
  private BigDecimal iof;

  @NotNull
  @Column(name = "ARG_CUSTOS", precision = 17, scale = 2)
  private BigDecimal custos;

  @NotNull
  @Column(name = "ARG_VALOR_LIQUIDO", precision = 17, scale = 2)
  private BigDecimal valorLiquido;

  @Column(name = "ARG_QUANTIDADE")
  private long quantidade;

  @SuppressWarnings("NullAway.Init")
  protected RegistroResgateJpa() {}

  public static RegistroResgateJpa de(RegistroResgate r) {
    Objects.requireNonNull(r);
    var j = new RegistroResgateJpa();
    j.data = r.data();
    j.valorBruto = r.valorBruto().valor();
    j.impostoRenda = r.impostoRenda().valor();
    j.iof = r.iof().valor();
    j.custos = r.custos().valor();
    j.valorLiquido = r.valorLiquido().valor();
    j.quantidade = r.quantidade();
    return j;
  }

  public RegistroResgate paraDominio(String moeda) {
    return new RegistroResgate(
        data,
        new Dinheiro(valorBruto, moeda),
        new Dinheiro(impostoRenda, moeda),
        new Dinheiro(iof, moeda),
        new Dinheiro(custos, moeda),
        new Dinheiro(valorLiquido, moeda),
        quantidade);
  }
}
