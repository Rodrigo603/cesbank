package br.com.cesbank.cesbank.infraestrutura.credito.propostacredito;

import br.com.cesbank.cesbank.dominio.credito.propostacredito.*;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "PCE_PROPOSTA")
public class PropostaCreditoJpa implements IAgregadoJpa<PropostaCredito> {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "PCE_ID")
  private @Nullable Long identificador;

  @Version
  @Column(name = "PCE_VERSAO")
  private @Nullable Long versao;

  @NotNull
  @Column(name = "PCE_CLIENTE", columnDefinition = "text")
  private String cliente;

  @Embedded private CondicoesEmprestimoDados condicoes;
  @Embedded private PoliticaCreditoDados politica;

  @NotNull
  @Column(name = "PCE_EXPIRAEM")
  private Instant expiraEm;

  @NotNull
  @Column(name = "PCE_SITUACAO", columnDefinition = "text")
  private String situacao;

  @Embedded private @Nullable DecisaoCreditoDados decisao;

  @Column(name = "PCE_CONTRATO", columnDefinition = "text")
  private @Nullable String contrato;

  @SuppressWarnings("NullAway.Init")
  protected PropostaCreditoJpa() {}

  public PropostaCreditoJpa(
      @Nullable Long identificador,
      String cliente,
      CondicoesEmprestimoDados condicoes,
      PoliticaCreditoDados politica,
      Instant expiraEm,
      String situacao,
      @Nullable DecisaoCreditoDados decisao,
      @Nullable String contrato) {
    this.identificador = identificador;
    this.cliente = cliente;
    this.condicoes = condicoes;
    this.politica = politica;
    this.expiraEm = expiraEm;
    this.situacao = situacao;
    this.decisao = decisao;
    this.contrato = contrato;
  }

  public @Nullable Long getIdentificador() {
    return identificador;
  }

  public @Nullable Long getVersao() {
    return versao;
  }

  void definirVersao(@Nullable Long versao) {
    this.versao = versao;
  }

  public static PropostaCreditoJpa de(PropostaCredito c) {
    return new PropostaCreditoJpa(
        c.getIdentificador().map(x -> Long.valueOf(x.toString())).orElse(null),
        c.getCliente(),
        CondicoesEmprestimoDados.de(c.getCondicoes()),
        PoliticaCreditoDados.de(c.getPolitica()),
        c.getExpiraEm(),
        c.getSituacao(),
        c.getDecisao().map(DecisaoCreditoDados::de).orElse(null),
        c.getContrato().orElse(null));
  }

  public PropostaCredito paraDominio() {
    return new PropostaCredito(
        Optional.of(
            new PropostaCreditoIdentificador(Objects.requireNonNull(identificador).toString())),
        cliente,
        condicoes.paraDominio(),
        politica.paraDominio(),
        expiraEm,
        situacao,
        Optional.ofNullable(decisao).map(DecisaoCreditoDados::paraDominio),
        Optional.ofNullable(contrato));
  }

  @Embeddable
  public static class CondicoesEmprestimoDados {
    @NotNull
    @Column(name = "PCE_CONDICOES_VALOR", precision = 17, scale = 2)
    private BigDecimal valor;

    @NotNull
    @Column(name = "PCE_CONDICOES_MESES")
    private int meses;

    @NotNull
    @Column(name = "PCE_CONDICOES_JUROSMENSAIS", precision = 20, scale = 10)
    private BigDecimal jurosMensais;

    @NotNull
    @Column(name = "PCE_CONDICOES_CONTRATACAO")
    private LocalDate contratacao;

    @NotNull
    @Column(name = "PCE_CONDICOES_PRIMEIROVENCIMENTO")
    private LocalDate primeiroVencimento;

    @NotNull
    @Column(name = "PCE_CONDICOES_TARIFA", precision = 17, scale = 2)
    private BigDecimal tarifa;

    @NotNull
    @Column(name = "PCE_CONDICOES_ALIQUOTAFIXA", precision = 20, scale = 10)
    private BigDecimal aliquotaFixa;

    @NotNull
    @Column(name = "PCE_CONDICOES_ALIQUOTADIARIA", precision = 20, scale = 10)
    private BigDecimal aliquotaDiaria;

    @NotNull
    @Column(name = "PCE_CONDICOES_TETODIASTRIBUTO")
    private int tetoDiasTributo;

    @SuppressWarnings("NullAway.Init")
    protected CondicoesEmprestimoDados() {}

    public CondicoesEmprestimoDados(
        BigDecimal valor,
        int meses,
        BigDecimal jurosMensais,
        LocalDate contratacao,
        LocalDate primeiroVencimento,
        BigDecimal tarifa,
        BigDecimal aliquotaFixa,
        BigDecimal aliquotaDiaria,
        int tetoDiasTributo) {
      this.valor = valor;
      this.meses = meses;
      this.jurosMensais = jurosMensais;
      this.contratacao = contratacao;
      this.primeiroVencimento = primeiroVencimento;
      this.tarifa = tarifa;
      this.aliquotaFixa = aliquotaFixa;
      this.aliquotaDiaria = aliquotaDiaria;
      this.tetoDiasTributo = tetoDiasTributo;
    }

    public static CondicoesEmprestimoDados de(CondicoesEmprestimo d) {
      return new CondicoesEmprestimoDados(
          d.valor(),
          d.meses(),
          d.jurosMensais(),
          d.contratacao(),
          d.primeiroVencimento(),
          d.tarifa(),
          d.aliquotaFixa(),
          d.aliquotaDiaria(),
          d.tetoDiasTributo());
    }

    public CondicoesEmprestimo paraDominio() {
      return new CondicoesEmprestimo(
          valor,
          meses,
          jurosMensais,
          contratacao,
          primeiroVencimento,
          tarifa,
          aliquotaFixa,
          aliquotaDiaria,
          tetoDiasTributo);
    }
  }

  @Embeddable
  public static class PoliticaCreditoDados {
    @NotNull
    @Column(name = "PCE_POLITICA_VALORMINIMO", precision = 17, scale = 2)
    private BigDecimal valorMinimo;

    @NotNull
    @Column(name = "PCE_POLITICA_VALORMAXIMO", precision = 17, scale = 2)
    private BigDecimal valorMaximo;

    @NotNull
    @Column(name = "PCE_POLITICA_MESESMINIMOS")
    private int mesesMinimos;

    @NotNull
    @Column(name = "PCE_POLITICA_MESESMAXIMOS")
    private int mesesMaximos;

    @NotNull
    @Column(name = "PCE_POLITICA_JUROSMENSAIS", precision = 20, scale = 10)
    private BigDecimal jurosMensais;

    @NotNull
    @Column(name = "PCE_POLITICA_COMPROMETIMENTOMAXIMO", precision = 20, scale = 10)
    private BigDecimal comprometimentoMaximo;

    @NotNull
    @Column(name = "PCE_POLITICA_VALIDADEMINUTOS")
    private int validadeMinutos;

    @NotNull
    @Column(name = "PCE_POLITICA_CARENCIADIAS")
    private int carenciaDias;

    @NotNull
    @Column(name = "PCE_POLITICA_TARIFA", precision = 17, scale = 2)
    private BigDecimal tarifa;

    @NotNull
    @Column(name = "PCE_POLITICA_ALIQUOTAFIXA", precision = 20, scale = 10)
    private BigDecimal aliquotaFixa;

    @NotNull
    @Column(name = "PCE_POLITICA_ALIQUOTADIARIA", precision = 20, scale = 10)
    private BigDecimal aliquotaDiaria;

    @NotNull
    @Column(name = "PCE_POLITICA_TETODIASTRIBUTO")
    private int tetoDiasTributo;

    @NotNull
    @Column(name = "PCE_POLITICA_MULTA", precision = 20, scale = 10)
    private BigDecimal multa;

    @NotNull
    @Column(name = "PCE_POLITICA_MORAMENSAL", precision = 20, scale = 10)
    private BigDecimal moraMensal;

    @SuppressWarnings("NullAway.Init")
    protected PoliticaCreditoDados() {}

    public PoliticaCreditoDados(
        BigDecimal valorMinimo,
        BigDecimal valorMaximo,
        int mesesMinimos,
        int mesesMaximos,
        BigDecimal jurosMensais,
        BigDecimal comprometimentoMaximo,
        int validadeMinutos,
        int carenciaDias,
        BigDecimal tarifa,
        BigDecimal aliquotaFixa,
        BigDecimal aliquotaDiaria,
        int tetoDiasTributo,
        BigDecimal multa,
        BigDecimal moraMensal) {
      this.valorMinimo = valorMinimo;
      this.valorMaximo = valorMaximo;
      this.mesesMinimos = mesesMinimos;
      this.mesesMaximos = mesesMaximos;
      this.jurosMensais = jurosMensais;
      this.comprometimentoMaximo = comprometimentoMaximo;
      this.validadeMinutos = validadeMinutos;
      this.carenciaDias = carenciaDias;
      this.tarifa = tarifa;
      this.aliquotaFixa = aliquotaFixa;
      this.aliquotaDiaria = aliquotaDiaria;
      this.tetoDiasTributo = tetoDiasTributo;
      this.multa = multa;
      this.moraMensal = moraMensal;
    }

    public static PoliticaCreditoDados de(PoliticaCredito d) {
      return new PoliticaCreditoDados(
          d.valorMinimo(),
          d.valorMaximo(),
          d.mesesMinimos(),
          d.mesesMaximos(),
          d.jurosMensais(),
          d.comprometimentoMaximo(),
          d.validadeMinutos(),
          d.carenciaDias(),
          d.tarifa(),
          d.aliquotaFixa(),
          d.aliquotaDiaria(),
          d.tetoDiasTributo(),
          d.multa(),
          d.moraMensal());
    }

    public PoliticaCredito paraDominio() {
      return new PoliticaCredito(
          valorMinimo,
          valorMaximo,
          mesesMinimos,
          mesesMaximos,
          jurosMensais,
          comprometimentoMaximo,
          validadeMinutos,
          carenciaDias,
          tarifa,
          aliquotaFixa,
          aliquotaDiaria,
          tetoDiasTributo,
          multa,
          moraMensal);
    }
  }

  @Embeddable
  public static class DecisaoCreditoDados {
    @Column(name = "PCE_DECISAO_RESULTADO", columnDefinition = "text")
    private @Nullable String resultado;

    @Column(name = "PCE_DECISAO_MOTIVO", columnDefinition = "text")
    private @Nullable String motivo;

    @Column(name = "PCE_DECISAO_INSTANTE")
    private @Nullable Instant instante;

    @SuppressWarnings("NullAway.Init")
    protected DecisaoCreditoDados() {}

    public DecisaoCreditoDados(
        @Nullable String resultado, @Nullable String motivo, @Nullable Instant instante) {
      this.resultado = resultado;
      this.motivo = motivo;
      this.instante = instante;
    }

    public static DecisaoCreditoDados de(DecisaoCredito d) {
      return new DecisaoCreditoDados(d.resultado(), d.motivo(), d.instante());
    }

    public DecisaoCredito paraDominio() {
      return new DecisaoCredito(
          Objects.requireNonNull(resultado),
          Objects.requireNonNull(motivo),
          Objects.requireNonNull(instante));
    }
  }
}
