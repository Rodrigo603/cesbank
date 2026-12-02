package br.com.cesbank.cesbank.infraestrutura.investimentos.aplicacao;

import br.com.cesbank.cesbank.dominio.investimentos.aplicacao.*;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.infraestrutura.investimentos.produtoinvestimento.ProdutoInvestimentoJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.ContaBancariaJpa;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(
    name = "APL_APLICACAO",
    indexes = {
      @Index(columnList = "APL_CLIENTE, APL_SITUACAO"),
      @Index(columnList = "CBA_ID, PIN_ID, APL_SITUACAO")
    })
public class AplicacaoJpa implements IAgregadoJpa<Aplicacao> {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "APL_ID")
  private @Nullable Long identificador;

  @Version
  @Column(name = "APL_VERSAO")
  private @Nullable Long versao;

  @NotNull
  @Column(name = "APL_CLIENTE", columnDefinition = "text", updatable = false)
  private String cliente;

  @NotNull
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "CBA_ID", updatable = false)
  private ContaBancariaJpa conta;

  @NotNull
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "PIN_ID", updatable = false)
  private ProdutoInvestimentoJpa produto;

  @NotNull
  @Enumerated(EnumType.STRING)
  @Column(name = "APL_TIPO_ATIVO", length = 5, updatable = false)
  private TipoAtivo tipoAtivo;

  @Enumerated(EnumType.STRING)
  @Column(name = "APL_TIPO_RENTABILIDADE", length = 14, updatable = false)
  private @Nullable TipoRentabilidade tipoRentabilidade;

  @Column(name = "APL_TAXA", precision = 9, scale = 4, updatable = false)
  private @Nullable BigDecimal taxa;

  @Column(name = "APL_CARENCIA_ATE", updatable = false)
  private @Nullable LocalDate carenciaAte;

  @NotNull
  @Column(name = "APL_DATA_APLICACAO", updatable = false)
  private LocalDate dataAplicacao;

  @NotNull
  @Column(name = "APL_PRINCIPAL", precision = 17, scale = 2)
  private BigDecimal principal;

  @NotNull
  @Size(max = 3)
  @Column(name = "APL_MOEDA", columnDefinition = "char(3)", updatable = false)
  private String moeda;

  @NotNull
  @Column(name = "APL_FATOR", precision = 24, scale = Aplicacao.CASAS_FATOR)
  private BigDecimal fator;

  @NotNull
  @Column(name = "APL_APURADO_ATE")
  private LocalDate apuradoAte;

  @Size(max = ProdutoInvestimento.TAMANHO_CODIGO)
  @Column(name = "APL_CODIGO_NEGOCIACAO", updatable = false)
  private @Nullable String codigoNegociacao;

  @Column(name = "APL_QUANTIDADE")
  private long quantidade;

  @NotNull
  @Column(name = "APL_PRECO_MEDIO", precision = 17, scale = 2)
  private BigDecimal precoMedio;

  @NotNull
  @Enumerated(EnumType.STRING)
  @Column(name = "APL_SITUACAO", length = 22)
  private SituacaoAplicacao situacao;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "ARG_APLICACAO_RESGATE", joinColumns = @JoinColumn(name = "APL_ID"))
  @OrderColumn(name = "ARG_INDICE")
  private List<RegistroResgateJpa> resgates = new ArrayList<>();

  @SuppressWarnings("NullAway.Init")
  protected AplicacaoJpa() {}

  public static AplicacaoJpa de(
      Aplicacao a, ContaBancariaJpa conta, ProdutoInvestimentoJpa produto) {
    Objects.requireNonNull(a);
    var j = new AplicacaoJpa();
    j.identificador = a.getIdentificador().map(i -> Long.valueOf(i.toString())).orElse(null);
    j.cliente = a.getCliente();
    j.conta = Objects.requireNonNull(conta);
    j.produto = Objects.requireNonNull(produto);
    j.tipoAtivo = a.getTipoAtivo();
    j.tipoRentabilidade = a.getRentabilidade().map(Rentabilidade::tipo).orElse(null);
    j.taxa = a.getRentabilidade().map(Rentabilidade::taxa).orElse(null);
    j.carenciaAte = a.getCarenciaAte().orElse(null);
    j.dataAplicacao = a.getDataAplicacao();
    j.principal = a.getPrincipal().valor();
    j.moeda = a.getPrincipal().moeda();
    j.fator = a.getFator();
    j.apuradoAte = a.getApuradoAte();
    j.codigoNegociacao = a.getCodigoNegociacao().orElse(null);
    j.quantidade = a.getQuantidade();
    j.precoMedio = a.getPrecoMedio().valor();
    j.situacao = a.getSituacao();
    j.resgates = new ArrayList<>(a.getResgates().stream().map(RegistroResgateJpa::de).toList());
    return j;
  }

  public Aplicacao paraDominio() {
    return new Aplicacao(
        Optional.ofNullable(identificador).map(i -> new AplicacaoIdentificador(i.toString())),
        cliente,
        new ContaBancariaIdentificador(Objects.requireNonNull(conta.getIdentificador()).toString()),
        new ProdutoInvestimentoIdentificador(
            Objects.requireNonNull(produto.getIdentificador()).toString()),
        tipoAtivo,
        tipoRentabilidade == null
            ? Optional.empty()
            : Optional.of(new Rentabilidade(tipoRentabilidade, Objects.requireNonNull(taxa))),
        Optional.ofNullable(carenciaAte),
        dataAplicacao,
        new Dinheiro(principal, moeda),
        fator,
        apuradoAte,
        Optional.ofNullable(codigoNegociacao),
        quantidade,
        new Dinheiro(precoMedio, moeda),
        situacao,
        resgates.stream().map(r -> r.paraDominio(moeda)).toList());
  }

  public @Nullable Long getVersao() {
    return versao;
  }

  public void definirVersao(@Nullable Long versao) {
    this.versao = versao;
  }
}
