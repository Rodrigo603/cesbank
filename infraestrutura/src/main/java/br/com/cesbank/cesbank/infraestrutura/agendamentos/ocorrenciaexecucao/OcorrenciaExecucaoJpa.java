package br.com.cesbank.cesbank.infraestrutura.agendamentos.ocorrenciaexecucao;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.*;
import br.com.cesbank.cesbank.infraestrutura.agendamentos.agendamento.AgendamentoJpa;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(
    name = "OCE_OCORRENCIA",
    uniqueConstraints = @UniqueConstraint(columnNames = {"AGD_ID", "OCE_NUMERO"}),
    indexes = @Index(name = "OCE_TRABALHO", columnList = "OCE_SITUACAO,OCE_PROXIMA"))
public class OcorrenciaExecucaoJpa implements IAgregadoJpa<OcorrenciaExecucao> {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "OCE_ID")
  private @Nullable Long identificador;

  @Version
  @Column(name = "OCE_VERSAO")
  private @Nullable Long versao;

  @NotNull
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "AGD_ID")
  private AgendamentoJpa agendamento;

  @Column(name = "OCE_NUMERO")
  private int numero;

  @NotNull
  @Size(max = 36)
  @Column(name = "OCE_REFERENCIA", unique = true)
  private String referencia;

  @NotNull
  @Column(name = "OCE_NOMINAL")
  private LocalDate nominal;

  @NotNull
  @Column(name = "OCE_EXECUCAO")
  private LocalDate execucao;

  @NotNull
  @Size(max = 20)
  @Column(name = "OCE_TIPO")
  private String tipo;

  @NotNull
  @Size(max = 500)
  @Column(name = "OCE_DESTINO")
  private String destino;

  @NotNull
  @Column(name = "OCE_VALOR", precision = 17, scale = 2)
  private BigDecimal valor;

  @NotNull
  @Size(max = 20)
  @Column(name = "OCE_SITUACAO")
  private String situacao;

  @NotNull
  @Column(name = "OCE_PROXIMA")
  private Instant proxima;

  @Column(name = "OCE_TRANSACAO", columnDefinition = "text")
  private @Nullable String transacao;

  @Column(name = "OCE_AVISO")
  private boolean aviso;

  @ElementCollection
  @CollectionTable(name = "OCT_TENTATIVA", joinColumns = @JoinColumn(name = "OCE_ID"))
  @OrderColumn(name = "OCT_INDICE")
  private List<TentativaDados> tentativas;

  @SuppressWarnings("NullAway.Init")
  protected OcorrenciaExecucaoJpa() {}

  public OcorrenciaExecucaoJpa(
      @Nullable Long identificador,
      AgendamentoJpa agendamento,
      int numero,
      String referencia,
      LocalDate nominal,
      LocalDate execucao,
      String tipo,
      String destino,
      BigDecimal valor,
      String situacao,
      Instant proxima,
      @Nullable String transacao,
      boolean aviso,
      List<TentativaDados> tentativas) {
    this.identificador = identificador;
    this.agendamento = agendamento;
    this.numero = numero;
    this.referencia = referencia;
    this.nominal = nominal;
    this.execucao = execucao;
    this.tipo = tipo;
    this.destino = destino;
    this.valor = valor;
    this.situacao = situacao;
    this.proxima = proxima;
    this.transacao = transacao;
    this.aviso = aviso;
    this.tentativas = new ArrayList<>(tentativas);
  }

  public static OcorrenciaExecucaoJpa de(OcorrenciaExecucao o, AgendamentoJpa serie) {
    return new OcorrenciaExecucaoJpa(
        o.getIdentificador().map(i -> Long.valueOf(i.toString())).orElse(null),
        serie,
        o.getNumero(),
        o.getReferencia(),
        o.getNominal(),
        o.getExecucao(),
        o.getPagamento().tipo().name(),
        o.getPagamento().destino(),
        o.getPagamento().valor(),
        o.getSituacao().name(),
        o.getProximaTentativa(),
        o.getTransacao().orElse(null),
        o.isAvisoConfirmado(),
        o.getTentativas().stream().map(t -> new TentativaDados(t.instante(), t.motivo())).toList());
  }

  public OcorrenciaExecucao paraDominio() {
    return new OcorrenciaExecucao(
        Optional.ofNullable(identificador)
            .map(i -> new OcorrenciaExecucaoIdentificador(i.toString())),
        new AgendamentoIdentificador(
            Objects.requireNonNull(agendamento.getIdentificador()).toString()),
        numero,
        referencia,
        nominal,
        execucao,
        new DadosPagamento(TipoPagamento.valueOf(tipo), destino, valor),
        SituacaoOcorrencia.valueOf(situacao),
        tentativas.stream()
            .map(t -> new TentativaExecucao(t.getInstante(), t.getMotivo()))
            .toList(),
        proxima,
        Optional.ofNullable(transacao),
        aviso);
  }

  public @Nullable Long getVersao() {
    return versao;
  }

  public void definirVersao(@Nullable Long valor) {
    versao = valor;
  }
}
