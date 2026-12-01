package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.*;
import br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.arquivogerado.ArquivoGeradoJpa;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(
    name = "SEM_SOLICITACAO_EMISSAO",
    indexes = @Index(name = "SEM_EXPIRACAO", columnList = "SEM_SITUACAO,SEM_EXPIRA"))
public class SolicitacaoEmissaoJpa implements IAgregadoJpa<SolicitacaoEmissao> {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "SEM_ID")
  private @Nullable Long identificador;

  @Version
  @Column(name = "SEM_VERSAO")
  private @Nullable Long versao;

  @NotNull
  @Size(max = 36)
  @Column(name = "SEM_PROTOCOLO", unique = true)
  private String protocolo;

  @NotNull
  @Column(name = "SEM_CLIENTE", columnDefinition = "text")
  private String cliente;

  @NotNull
  @Column(name = "SEM_CONTA", columnDefinition = "text")
  private String conta;

  @NotNull
  @Size(max = 20)
  @Column(name = "SEM_TIPO")
  private String tipo;

  @NotNull
  @Size(max = 10)
  @Column(name = "SEM_FORMATO")
  private String formato;

  @Column(name = "SEM_INICIO")
  private @Nullable LocalDate inicio;

  @Column(name = "SEM_FIM")
  private @Nullable LocalDate fim;

  @ElementCollection
  @CollectionTable(
      name = "STE_TIPO_EMISSAO",
      joinColumns = @JoinColumn(name = "SEM_ID"),
      uniqueConstraints = @UniqueConstraint(columnNames = {"SEM_ID", "STE_TIPO"}))
  @Column(name = "STE_TIPO")
  private Set<@NotNull @Size(max = 100) String> tipos;

  @Size(max = 10)
  @Column(name = "SEM_NATUREZA")
  private @Nullable String natureza;

  @Column(name = "SEM_TRANSACAO", columnDefinition = "text")
  private @Nullable String transacao;

  @NotNull
  @Column(name = "SEM_SOLICITADO")
  private Instant solicitado;

  @NotNull
  @Column(name = "SEM_EXPIRA")
  private Instant expira;

  @NotNull
  @Size(max = 20)
  @Column(name = "SEM_SITUACAO")
  private String situacao;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "AQR_ID", unique = true)
  private @Nullable ArquivoGeradoJpa arquivo;

  @Column(name = "SEM_FALHA", columnDefinition = "text")
  private @Nullable String falha;

  @SuppressWarnings("NullAway.Init")
  protected SolicitacaoEmissaoJpa() {}

  public SolicitacaoEmissaoJpa(
      @Nullable Long identificador,
      String protocolo,
      String cliente,
      String conta,
      String tipo,
      String formato,
      @Nullable LocalDate inicio,
      @Nullable LocalDate fim,
      Set<String> tipos,
      @Nullable String natureza,
      @Nullable String transacao,
      Instant solicitado,
      Instant expira,
      String situacao,
      @Nullable ArquivoGeradoJpa arquivo,
      @Nullable String falha) {
    this.identificador = identificador;
    this.protocolo = protocolo;
    this.cliente = cliente;
    this.conta = conta;
    this.tipo = tipo;
    this.formato = formato;
    this.inicio = inicio;
    this.fim = fim;
    this.tipos = new HashSet<>(tipos);
    this.natureza = natureza;
    this.transacao = transacao;
    this.solicitado = solicitado;
    this.expira = expira;
    this.situacao = situacao;
    this.arquivo = arquivo;
    this.falha = falha;
  }

  public static SolicitacaoEmissaoJpa de(SolicitacaoEmissao s, @Nullable ArquivoGeradoJpa arquivo) {
    return new SolicitacaoEmissaoJpa(
        s.getIdentificador().map(i -> Long.valueOf(i.toString())).orElse(null),
        s.getProtocolo(),
        s.getCliente(),
        s.getConta(),
        s.getTipo().name(),
        s.getFormato().name(),
        s.getFiltro().map(f -> f.periodo().inicio()).orElse(null),
        s.getFiltro().map(f -> f.periodo().fim()).orElse(null),
        s.getFiltro().map(FiltroExtrato::tipos).orElse(Set.of()),
        s.getFiltro().flatMap(FiltroExtrato::natureza).map(Enum::name).orElse(null),
        s.getTransacao().orElse(null),
        s.getSolicitadoEm(),
        s.getExpiraEm(),
        s.getSituacao().name(),
        arquivo,
        s.getFalha().orElse(null));
  }

  public SolicitacaoEmissao paraDominio() {
    var filtro =
        inicio == null
            ? Optional.<FiltroExtrato>empty()
            : Optional.of(
                new FiltroExtrato(
                    new PeriodoExtrato(inicio, Objects.requireNonNull(fim)),
                    tipos,
                    Optional.ofNullable(natureza).map(NaturezaLancamento::valueOf)));
    var idArquivo =
        Optional.ofNullable(arquivo)
            .map(
                a ->
                    new ArquivoGeradoIdentificador(
                        Objects.requireNonNull(a.getIdentificador()).toString()));
    return new SolicitacaoEmissao(
        Optional.ofNullable(identificador)
            .map(i -> new SolicitacaoEmissaoIdentificador(i.toString())),
        protocolo,
        cliente,
        conta,
        TipoEmissao.valueOf(tipo),
        FormatoArquivo.valueOf(formato),
        filtro,
        Optional.ofNullable(transacao),
        solicitado,
        expira,
        SituacaoEmissao.valueOf(situacao),
        idArquivo,
        Optional.ofNullable(falha));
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
