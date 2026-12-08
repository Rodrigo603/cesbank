package br.com.cesbank.cesbank.infraestrutura.credito.contratoemprestimo;

import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.*;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.*;
import br.com.cesbank.cesbank.infraestrutura.credito.propostacredito.PropostaCreditoJpa;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "CEM_CONTRATO")
public class ContratoEmprestimoJpa implements IAgregadoJpa<ContratoEmprestimo> {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "CEM_ID")
  private @Nullable Long identificador;

  @Version
  @Column(name = "CEM_VERSAO")
  private @Nullable Long versao;

  @NotNull
  @Column(name = "CEM_CLIENTE", columnDefinition = "text")
  private String cliente;

  @NotNull
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "PCE_ID", unique = true)
  private PropostaCreditoJpa proposta;

  @Column(name = "CEM_CONTA", columnDefinition = "text")
  private @Nullable String conta;

  @Embedded private CondicoesEmprestimoDados condicoes;

  @ElementCollection
  @CollectionTable(name = "CEP_PARCELA", joinColumns = @JoinColumn(name = "CEM_ID"))
  @OrderColumn(name = "CEP_INDICE")
  private List<ParcelaEmprestimoDados> parcelas;

  @ElementCollection
  @CollectionTable(name = "CEH_HISTORICO", joinColumns = @JoinColumn(name = "CEM_ID"))
  @OrderColumn(name = "CEH_INDICE")
  private List<HistoricoContratoDados> historico;

  @NotNull
  @Column(name = "CEM_SITUACAO", columnDefinition = "text")
  private String situacao;

  @NotNull
  @Column(name = "CEM_MULTA", precision = 20, scale = 10)
  private BigDecimal multa;

  @NotNull
  @Column(name = "CEM_MORAMENSAL", precision = 20, scale = 10)
  private BigDecimal moraMensal;

  @ElementCollection
  @CollectionTable(name = "CEC_COMANDO", joinColumns = @JoinColumn(name = "CEM_ID"))
  @Column(name = "CEC_COMANDO")
  private Set<String> comandosProcessados;

  @NotNull
  @Column(name = "CEM_AMORTIZADOANTECIPADAMENTE", precision = 17, scale = 2)
  private BigDecimal amortizadoAntecipadamente;

  @NotNull
  @Column(name = "CEM_DATAULTIMAAMORTIZACAO")
  private LocalDate dataUltimaAmortizacao;

  @NotNull
  @Column(name = "CEM_VALOR", precision = 17, scale = 2)
  private BigDecimal valor;

  @NotNull
  @Column(name = "CEM_SALDOPRINCIPAL", precision = 17, scale = 2)
  private BigDecimal saldoPrincipal;

  @Column(name = "CEM_PROXIMOVENCIMENTO")
  private @Nullable LocalDate proximoVencimento;

  @SuppressWarnings("NullAway.Init")
  protected ContratoEmprestimoJpa() {}

  public ContratoEmprestimoJpa(
      @Nullable Long identificador,
      String cliente,
      PropostaCreditoJpa proposta,
      @Nullable String conta,
      CondicoesEmprestimoDados condicoes,
      List<ParcelaEmprestimoDados> parcelas,
      List<HistoricoContratoDados> historico,
      String situacao,
      BigDecimal multa,
      BigDecimal moraMensal,
      Set<String> comandosProcessados,
      BigDecimal amortizadoAntecipadamente,
      LocalDate dataUltimaAmortizacao,
      BigDecimal valor,
      BigDecimal saldoPrincipal,
      @Nullable LocalDate proximoVencimento) {
    this.identificador = identificador;
    this.cliente = cliente;
    this.proposta = proposta;
    this.conta = conta;
    this.condicoes = condicoes;
    this.parcelas = new ArrayList<>(parcelas);
    this.historico = new ArrayList<>(historico);
    this.situacao = situacao;
    this.multa = multa;
    this.moraMensal = moraMensal;
    this.comandosProcessados = new HashSet<>(comandosProcessados);
    this.amortizadoAntecipadamente = amortizadoAntecipadamente;
    this.dataUltimaAmortizacao = dataUltimaAmortizacao;
    this.valor = valor;
    this.saldoPrincipal = saldoPrincipal;
    this.proximoVencimento = proximoVencimento;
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

  public static ContratoEmprestimoJpa de(ContratoEmprestimo c, PropostaCreditoJpa proposta) {
    return new ContratoEmprestimoJpa(
        c.getIdentificador().map(x -> Long.valueOf(x.toString())).orElse(null),
        c.getCliente(),
        proposta,
        c.getContaVinculada().orElse(null),
        CondicoesEmprestimoDados.de(c.getCondicoes()),
        c.getParcelas().stream().map(ParcelaEmprestimoDados::de).toList(),
        c.getHistorico().stream().map(HistoricoContratoDados::de).toList(),
        c.getSituacao().name(),
        c.getMulta(),
        c.getMoraMensal(),
        c.getComandosProcessados(),
        c.getAmortizadoAntecipadamente(),
        c.getDataUltimaAmortizacao(),
        c.getCondicoes().valor(),
        c.saldoPrincipal(),
        c.getParcelas().stream()
            .filter(ParcelaEmprestimo::pendente)
            .map(ParcelaEmprestimo::vencimento)
            .min(LocalDate::compareTo)
            .orElse(null));
  }

  public ContratoEmprestimo paraDominio() {
    return ContratoEmprestimo.reconstituir(
        Optional.of(
            new ContratoEmprestimoIdentificador(Objects.requireNonNull(identificador).toString())),
        cliente,
        Objects.requireNonNull(proposta.getIdentificador()).toString(),
        Optional.ofNullable(conta),
        condicoes.paraDominio(),
        parcelas.stream().map(ParcelaEmprestimoDados::paraDominio).toList(),
        historico.stream().map(HistoricoContratoDados::paraDominio).toList(),
        SituacaoContrato.valueOf(situacao),
        multa,
        moraMensal,
        Set.copyOf(comandosProcessados),
        amortizadoAntecipadamente,
        dataUltimaAmortizacao);
  }

  @Embeddable
  public static class CondicoesEmprestimoDados {
    @NotNull
    @Column(name = "CEM_CONDICOES_VALOR", precision = 17, scale = 2)
    private BigDecimal valor;

    @NotNull
    @Column(name = "CEM_CONDICOES_MESES")
    private int meses;

    @NotNull
    @Column(name = "CEM_CONDICOES_JUROSMENSAIS", precision = 20, scale = 10)
    private BigDecimal jurosMensais;

    @NotNull
    @Column(name = "CEM_CONDICOES_CONTRATACAO")
    private LocalDate contratacao;

    @NotNull
    @Column(name = "CEM_CONDICOES_PRIMEIROVENCIMENTO")
    private LocalDate primeiroVencimento;

    @NotNull
    @Column(name = "CEM_CONDICOES_TARIFA", precision = 17, scale = 2)
    private BigDecimal tarifa;

    @NotNull
    @Column(name = "CEM_CONDICOES_ALIQUOTAFIXA", precision = 20, scale = 10)
    private BigDecimal aliquotaFixa;

    @NotNull
    @Column(name = "CEM_CONDICOES_ALIQUOTADIARIA", precision = 20, scale = 10)
    private BigDecimal aliquotaDiaria;

    @NotNull
    @Column(name = "CEM_CONDICOES_TETODIASTRIBUTO")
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
  public static class ParcelaEmprestimoDados {
    @NotNull
    @Column(name = "CEP_NUMERO")
    private int numero;

    @NotNull
    @Column(name = "CEP_VENCIMENTO")
    private LocalDate vencimento;

    @NotNull
    @Column(name = "CEP_VALOR", precision = 17, scale = 2)
    private BigDecimal valor;

    @NotNull
    @Column(name = "CEP_JUROS", precision = 17, scale = 2)
    private BigDecimal juros;

    @NotNull
    @Column(name = "CEP_AMORTIZACAO", precision = 17, scale = 2)
    private BigDecimal amortizacao;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "CEP_SITUACAO")
    private SituacaoParcela situacao;

    @Column(name = "CEP_OPERACAO", columnDefinition = "text")
    private @Nullable String operacao;

    @SuppressWarnings("NullAway.Init")
    protected ParcelaEmprestimoDados() {}

    public ParcelaEmprestimoDados(
        int numero,
        LocalDate vencimento,
        BigDecimal valor,
        BigDecimal juros,
        BigDecimal amortizacao,
        SituacaoParcela situacao,
        @Nullable String operacao) {
      this.numero = numero;
      this.vencimento = vencimento;
      this.valor = valor;
      this.juros = juros;
      this.amortizacao = amortizacao;
      this.situacao = situacao;
      this.operacao = operacao;
    }

    public static ParcelaEmprestimoDados de(ParcelaEmprestimo d) {
      return new ParcelaEmprestimoDados(
          d.numero(),
          d.vencimento(),
          d.valor(),
          d.juros(),
          d.amortizacao(),
          d.situacao(),
          d.operacao().orElse(null));
    }

    public ParcelaEmprestimo paraDominio() {
      return new ParcelaEmprestimo(
          numero, vencimento, valor, juros, amortizacao, situacao, Optional.ofNullable(operacao));
    }
  }

  @Embeddable
  public static class HistoricoContratoDados {
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "CEH_SITUACAO")
    private SituacaoContrato situacao;

    @NotNull
    @Column(name = "CEH_MOTIVO", columnDefinition = "text")
    private String motivo;

    @NotNull
    @Column(name = "CEH_INSTANTE")
    private Instant instante;

    @SuppressWarnings("NullAway.Init")
    protected HistoricoContratoDados() {}

    public HistoricoContratoDados(SituacaoContrato situacao, String motivo, Instant instante) {
      this.situacao = situacao;
      this.motivo = motivo;
      this.instante = instante;
    }

    public static HistoricoContratoDados de(HistoricoContrato d) {
      return new HistoricoContratoDados(d.situacao(), d.motivo(), d.instante());
    }

    public HistoricoContrato paraDominio() {
      return new HistoricoContrato(situacao, motivo, instante);
    }
  }
}
