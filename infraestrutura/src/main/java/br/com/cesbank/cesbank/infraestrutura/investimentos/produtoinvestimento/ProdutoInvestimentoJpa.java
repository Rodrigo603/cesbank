package br.com.cesbank.cesbank.infraestrutura.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "PIN_PRODUTO_INVESTIMENTO")
public class ProdutoInvestimentoJpa implements IAgregadoJpa<ProdutoInvestimento> {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "PIN_ID")
  private @Nullable Long identificador;

  @Version
  @Column(name = "PIN_VERSAO")
  private @Nullable Long versao;

  @NotNull
  @Size(max = ProdutoInvestimento.TAMANHO_NOME)
  @Column(name = "PIN_NOME", unique = true)
  private String nome;

  @NotNull
  @Enumerated(EnumType.STRING)
  @Column(name = "PIN_TIPO_ATIVO", length = 5)
  private TipoAtivo tipoAtivo;

  @Enumerated(EnumType.STRING)
  @Column(name = "PIN_TIPO_RENTABILIDADE", length = 14)
  private @Nullable TipoRentabilidade tipoRentabilidade;

  @Column(name = "PIN_TAXA", precision = 9, scale = 4)
  private @Nullable BigDecimal taxa;

  @NotNull
  @Enumerated(EnumType.STRING)
  @Column(name = "PIN_LIQUIDEZ", length = 8)
  private Liquidez liquidez;

  @Column(name = "PIN_CARENCIA_DIAS")
  private int carenciaDias;

  @NotNull
  @Column(name = "PIN_APLICACAO_MINIMA", precision = 17, scale = 2)
  private BigDecimal aplicacaoMinima;

  @NotNull
  @Size(max = 3)
  @Column(name = "PIN_MOEDA", columnDefinition = "char(3)")
  private String moeda;

  @Size(max = ProdutoInvestimento.TAMANHO_CODIGO)
  @Column(name = "PIN_CODIGO_NEGOCIACAO")
  private @Nullable String codigoNegociacao;

  @Column(name = "PIN_DISPONIVEL")
  private boolean disponivel;

  @SuppressWarnings("NullAway.Init")
  protected ProdutoInvestimentoJpa() {}

  public static ProdutoInvestimentoJpa de(ProdutoInvestimento p) {
    Objects.requireNonNull(p);
    var j = new ProdutoInvestimentoJpa();
    j.identificador = p.getIdentificador().map(i -> Long.valueOf(i.toString())).orElse(null);
    j.nome = p.getNome();
    j.tipoAtivo = p.getTipoAtivo();
    j.tipoRentabilidade = p.getRentabilidade().map(Rentabilidade::tipo).orElse(null);
    j.taxa = p.getRentabilidade().map(Rentabilidade::taxa).orElse(null);
    j.liquidez = p.getLiquidez();
    j.carenciaDias = p.getCarenciaDias();
    j.aplicacaoMinima = p.getAplicacaoMinima().valor();
    j.moeda = p.getAplicacaoMinima().moeda();
    j.codigoNegociacao = p.getCodigoNegociacao().orElse(null);
    j.disponivel = p.isDisponivel();
    return j;
  }

  public ProdutoInvestimento paraDominio() {
    return new ProdutoInvestimento(
        Optional.ofNullable(identificador)
            .map(i -> new ProdutoInvestimentoIdentificador(i.toString())),
        nome,
        tipoAtivo,
        tipoRentabilidade == null
            ? Optional.empty()
            : Optional.of(new Rentabilidade(tipoRentabilidade, Objects.requireNonNull(taxa))),
        liquidez,
        carenciaDias,
        new Dinheiro(aplicacaoMinima, moeda),
        Optional.ofNullable(codigoNegociacao),
        disponivel);
  }

  public @Nullable Long getIdentificador() {
    return identificador;
  }

  public @Nullable Long getVersao() {
    return versao;
  }

  public void definirVersao(@Nullable Long versao) {
    this.versao = versao;
  }
}
