package br.com.cesbank.cesbank.infraestrutura.cadastro.solicitacaoaberturaconta;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "SAC_SOLICITACAO")
public class SolicitacaoAberturaContaJpa implements IAgregadoJpa<SolicitacaoAberturaConta> {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "SAC_ID")
  private @Nullable Long identificador;

  @Version
  @Column(name = "SAC_VERSAO")
  private @Nullable Long versao;

  @NotNull
  @Size(max = 36)
  @Column(unique = true, name = "SAC_REQUISICAO")
  private String requisicao;

  @NotNull
  @Size(max = 11)
  @Column(name = "SAC_CPF")
  private String cpf;

  @NotNull
  @Size(max = 70)
  @Column(name = "SAC_NOMECIVIL")
  private String nomeCivil;

  @Size(max = 70)
  @Column(name = "SAC_NOMESOCIAL")
  private @Nullable String nomeSocial;

  @NotNull
  @Column(name = "SAC_NASCIMENTO")
  private LocalDate nascimento;

  @NotNull
  @Column(name = "SAC_DATACADASTRO")
  private LocalDate dataCadastro;

  @Embedded private EnderecoDados endereco;

  @ElementCollection
  @CollectionTable(name = "SCC_CONTATO", joinColumns = @JoinColumn(name = "SAC_ID"))
  @OrderColumn(name = "SCC_INDICE")
  private List<ContatoDados> contatos;

  @Embedded private QualificacaoClienteDados qualificacao;

  @ElementCollection
  @CollectionTable(name = "SCD_DOCUMENTO", joinColumns = @JoinColumn(name = "SAC_ID"))
  @OrderColumn(name = "SCD_INDICE")
  private List<DocumentoCadastralDados> documentos;

  @Embedded private AceiteTermosDados aceite;

  @ElementCollection
  @CollectionTable(name = "CPS_COTITULAR_SOLICITADO", joinColumns = @JoinColumn(name = "SAC_ID"))
  @OrderColumn(name = "CPS_INDICE")
  @Column(name = "CPS_CPF")
  private List<String> cpfsCotitulares = new ArrayList<>();

  @ElementCollection
  @CollectionTable(name = "ACT_ACEITE_COTITULAR", joinColumns = @JoinColumn(name = "SAC_ID"))
  @OrderColumn(name = "ACT_INDICE")
  private List<AceiteCotitularDados> aceitesCotitulares = new ArrayList<>();

  @Embeddable
  public static class AceiteCotitularDados {
    @Column(name = "ACT_CPF")
    private String cpf;

    @Column(name = "ACT_CLIENTE")
    private String cliente;

    @Column(name = "ACT_USUARIO")
    private String usuario;

    @Column(name = "ACT_INSTANTE")
    private Instant instante;

    @Column(name = "ACT_TERMOS")
    private String termos;

    @Column(name = "ACT_PRIVACIDADE")
    private String privacidade;

    @SuppressWarnings("NullAway.Init")
    protected AceiteCotitularDados() {}

    AceiteCotitularDados(AceiteCotitular a) {
      cpf = a.cpf();
      cliente = a.cliente();
      usuario = a.usuario();
      instante = a.instante();
      termos = a.versaoTermos();
      privacidade = a.versaoPrivacidade();
    }

    AceiteCotitular paraDominio() {
      return new AceiteCotitular(cpf, cliente, usuario, instante, termos, privacidade);
    }
  }

  @NotNull
  @Column(name = "SAC_TIPOCONTA", columnDefinition = "text")
  private String tipoConta;

  @NotNull
  @Column(name = "SAC_SUBTIPOCONTA", columnDefinition = "text")
  private String subtipoConta;

  @NotNull
  @Column(name = "SAC_SITUACAO", columnDefinition = "text")
  private String situacao;

  @Embedded private @Nullable DecisaoCadastroDados decisao;

  @Column(name = "SAC_CONTACRIADA", columnDefinition = "text")
  private @Nullable String contaCriada;

  @SuppressWarnings("NullAway.Init")
  protected SolicitacaoAberturaContaJpa() {}

  public SolicitacaoAberturaContaJpa(
      @Nullable Long identificador,
      String requisicao,
      String cpf,
      String nomeCivil,
      @Nullable String nomeSocial,
      LocalDate nascimento,
      LocalDate dataCadastro,
      EnderecoDados endereco,
      List<ContatoDados> contatos,
      QualificacaoClienteDados qualificacao,
      List<DocumentoCadastralDados> documentos,
      AceiteTermosDados aceite,
      String tipoConta,
      String subtipoConta,
      String situacao,
      @Nullable DecisaoCadastroDados decisao,
      @Nullable String contaCriada) {
    this.identificador = identificador;
    this.requisicao = requisicao;
    this.cpf = cpf;
    this.nomeCivil = nomeCivil;
    this.nomeSocial = nomeSocial;
    this.nascimento = nascimento;
    this.dataCadastro = dataCadastro;
    this.endereco = endereco;
    this.contatos = new ArrayList<>(contatos);
    this.qualificacao = qualificacao;
    this.documentos = new ArrayList<>(documentos);
    this.aceite = aceite;
    this.tipoConta = tipoConta;
    this.subtipoConta = subtipoConta;
    this.situacao = situacao;
    this.decisao = decisao;
    this.contaCriada = contaCriada;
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

  public static SolicitacaoAberturaContaJpa de(SolicitacaoAberturaConta c) {
    var entidade =
        new SolicitacaoAberturaContaJpa(
            c.getIdentificador().map(x -> Long.valueOf(x.toString())).orElse(null),
            c.getRequisicao(),
            c.criarCliente().getCpf().toString(),
            c.criarCliente().getNomeCivil(),
            c.criarCliente().getNomeSocial().orElse(null),
            c.criarCliente().getNascimento(),
            c.criarCliente().getDataCadastro(),
            EnderecoDados.de(c.criarCliente().getEndereco()),
            c.criarCliente().getContatos().stream().map(ContatoDados::de).toList(),
            QualificacaoClienteDados.de(c.criarCliente().getQualificacao()),
            c.getDocumentos().stream().map(DocumentoCadastralDados::de).toList(),
            AceiteTermosDados.de(c.getAceite()),
            c.getTipoConta().name(),
            c.getSubtipoConta().name(),
            c.getSituacao().name(),
            c.getDecisao().map(DecisaoCadastroDados::de).orElse(null),
            c.getContaCriada().orElse(null));
    entidade.cpfsCotitulares = new ArrayList<>(c.getCpfsCotitulares());
    entidade.aceitesCotitulares =
        new ArrayList<>(c.getAceitesCotitulares().stream().map(AceiteCotitularDados::new).toList());
    return entidade;
  }

  public SolicitacaoAberturaConta paraDominio() {
    return new SolicitacaoAberturaConta(
        Optional.of(
            new SolicitacaoAberturaContaIdentificador(
                Objects.requireNonNull(identificador).toString())),
        requisicao,
        new Cliente(
            Optional.empty(),
            new Cpf(cpf),
            nomeCivil,
            Optional.ofNullable(nomeSocial),
            nascimento,
            dataCadastro,
            endereco.paraDominio(),
            contatos.stream().map(ContatoDados::paraDominio).toList(),
            qualificacao.paraDominio()),
        documentos.stream().map(DocumentoCadastralDados::paraDominio).toList(),
        aceite.paraDominio(),
        TipoContaSolicitada.valueOf(tipoConta),
        SubtipoContaSolicitada.valueOf(subtipoConta),
        SituacaoSolicitacao.valueOf(situacao),
        Optional.ofNullable(decisao).map(DecisaoCadastroDados::paraDominio),
        Optional.ofNullable(contaCriada),
        cpfsCotitulares,
        aceitesCotitulares.stream().map(AceiteCotitularDados::paraDominio).toList());
  }

  @Embeddable
  public static class EnderecoDados {
    @NotNull
    @Column(name = "SAC_ENDERECO_LOGRADOURO", columnDefinition = "text")
    private String logradouro;

    @NotNull
    @Column(name = "SAC_ENDERECO_BAIRRO", columnDefinition = "text")
    private String bairro;

    @NotNull
    @Column(name = "SAC_ENDERECO_MUNICIPIO", columnDefinition = "text")
    private String municipio;

    @NotNull
    @Size(max = 2)
    @Column(name = "SAC_ENDERECO_UF")
    private String uf;

    @NotNull
    @Size(max = 8)
    @Column(name = "SAC_ENDERECO_CEP")
    private String cep;

    @NotNull
    @Size(max = 7)
    @Column(name = "SAC_ENDERECO_CODIGOIBGE")
    private String codigoIbge;

    @SuppressWarnings("NullAway.Init")
    protected EnderecoDados() {}

    public EnderecoDados(
        String logradouro,
        String bairro,
        String municipio,
        String uf,
        String cep,
        String codigoIbge) {
      this.logradouro = logradouro;
      this.bairro = bairro;
      this.municipio = municipio;
      this.uf = uf;
      this.cep = cep;
      this.codigoIbge = codigoIbge;
    }

    public static EnderecoDados de(Endereco d) {
      return new EnderecoDados(
          d.logradouro(), d.bairro(), d.municipio(), d.uf(), d.cep(), d.codigoIbge());
    }

    public Endereco paraDominio() {
      return new Endereco(logradouro, bairro, municipio, uf, cep, codigoIbge);
    }
  }

  @Embeddable
  public static class ContatoDados {
    @NotNull
    @Column(name = "SCC_CATEGORIA", columnDefinition = "text")
    private String categoria;

    @NotNull
    @Column(name = "SCC_TIPO", columnDefinition = "text")
    private String tipo;

    @NotNull
    @Column(name = "SCC_DDD", columnDefinition = "text")
    private String ddd;

    @NotNull
    @Column(name = "SCC_VALOR", columnDefinition = "text")
    private String valor;

    @NotNull
    @Column(name = "SCC_PRINCIPAL")
    private boolean principal;

    @SuppressWarnings("NullAway.Init")
    protected ContatoDados() {}

    public ContatoDados(
        String categoria, String tipo, String ddd, String valor, boolean principal) {
      this.categoria = categoria;
      this.tipo = tipo;
      this.ddd = ddd;
      this.valor = valor;
      this.principal = principal;
    }

    public static ContatoDados de(Contato d) {
      return new ContatoDados(d.categoria(), d.tipo(), d.ddd(), d.valor(), d.principal());
    }

    public Contato paraDominio() {
      return new Contato(categoria, tipo, ddd, valor, principal);
    }
  }

  @Embeddable
  public static class RendaInformadaDados {
    @NotNull
    @Column(name = "SAC_QUALIFICACAO_RENDA_VALOR", precision = 17, scale = 2)
    private BigDecimal valor;

    @NotNull
    @Column(name = "SAC_QUALIFICACAO_RENDA_PERIODICIDADE", columnDefinition = "text")
    private String periodicidade;

    @NotNull
    @Column(name = "SAC_QUALIFICACAO_RENDA_REFERENCIA")
    private LocalDate referencia;

    @Column(name = "SAC_QUALIFICACAO_RENDA_DESCRICAO", columnDefinition = "text")
    private @Nullable String descricao;

    @SuppressWarnings("NullAway.Init")
    protected RendaInformadaDados() {}

    public RendaInformadaDados(
        BigDecimal valor, String periodicidade, LocalDate referencia, @Nullable String descricao) {
      this.valor = valor;
      this.periodicidade = periodicidade;
      this.referencia = referencia;
      this.descricao = descricao;
    }

    public static RendaInformadaDados de(RendaInformada d) {
      return new RendaInformadaDados(
          d.valor(), d.periodicidade(), d.referencia(), d.descricao().orElse(null));
    }

    public RendaInformada paraDominio() {
      return new RendaInformada(valor, periodicidade, referencia, Optional.ofNullable(descricao));
    }
  }

  @Embeddable
  public static class QualificacaoClienteDados {
    @NotNull
    @Column(name = "SAC_QUALIFICACAO_OCUPACAO", columnDefinition = "text")
    private String ocupacao;

    @Embedded private RendaInformadaDados renda;

    @SuppressWarnings("NullAway.Init")
    protected QualificacaoClienteDados() {}

    public QualificacaoClienteDados(String ocupacao, RendaInformadaDados renda) {
      this.ocupacao = ocupacao;
      this.renda = renda;
    }

    public static QualificacaoClienteDados de(QualificacaoCliente d) {
      return new QualificacaoClienteDados(d.ocupacao(), RendaInformadaDados.de(d.renda()));
    }

    public QualificacaoCliente paraDominio() {
      return new QualificacaoCliente(ocupacao, renda.paraDominio());
    }
  }

  @Embeddable
  public static class DocumentoCadastralDados {
    @NotNull
    @Column(name = "SCD_TIPO", columnDefinition = "text")
    private String tipo;

    @NotNull
    @Column(name = "SCD_NUMERO", columnDefinition = "text")
    private String numero;

    @NotNull
    @Size(max = 11)
    @Column(name = "SCD_CPF")
    private String cpf;

    @NotNull
    @Column(name = "SCD_VALIDADE")
    private LocalDate validade;

    @NotNull
    @Column(name = "SCD_NOMEARQUIVO", columnDefinition = "text")
    private String nomeArquivo;

    @NotNull
    @Column(name = "SCD_CONTEUDOBASE64", columnDefinition = "text")
    private String conteudoBase64;

    @SuppressWarnings("NullAway.Init")
    protected DocumentoCadastralDados() {}

    public DocumentoCadastralDados(
        String tipo,
        String numero,
        String cpf,
        LocalDate validade,
        String nomeArquivo,
        String conteudoBase64) {
      this.tipo = tipo;
      this.numero = numero;
      this.cpf = cpf;
      this.validade = validade;
      this.nomeArquivo = nomeArquivo;
      this.conteudoBase64 = conteudoBase64;
    }

    public static DocumentoCadastralDados de(DocumentoCadastral d) {
      return new DocumentoCadastralDados(
          d.tipo(), d.numero(), d.cpf(), d.validade(), d.nomeArquivo(), d.conteudoBase64());
    }

    public DocumentoCadastral paraDominio() {
      return new DocumentoCadastral(tipo, numero, cpf, validade, nomeArquivo, conteudoBase64);
    }
  }

  @Embeddable
  public static class AceiteTermosDados {
    @NotNull
    @Column(name = "SAC_ACEITE_VERSAOTERMOS", columnDefinition = "text")
    private String versaoTermos;

    @NotNull
    @Column(name = "SAC_ACEITE_VERSAOPRIVACIDADE", columnDefinition = "text")
    private String versaoPrivacidade;

    @NotNull
    @Column(name = "SAC_ACEITE_INSTANTE")
    private Instant instante;

    @NotNull
    @Column(name = "SAC_ACEITE_ORIGEM", columnDefinition = "text")
    private String origem;

    @SuppressWarnings("NullAway.Init")
    protected AceiteTermosDados() {}

    public AceiteTermosDados(
        String versaoTermos, String versaoPrivacidade, Instant instante, String origem) {
      this.versaoTermos = versaoTermos;
      this.versaoPrivacidade = versaoPrivacidade;
      this.instante = instante;
      this.origem = origem;
    }

    public static AceiteTermosDados de(AceiteTermos d) {
      return new AceiteTermosDados(
          d.versaoTermos(), d.versaoPrivacidade(), d.instante(), d.origem());
    }

    public AceiteTermos paraDominio() {
      return new AceiteTermos(versaoTermos, versaoPrivacidade, instante, origem);
    }
  }

  @Embeddable
  public static class DecisaoCadastroDados {
    @Column(name = "SAC_DECISAO_APROVADA")
    private @Nullable Boolean aprovada;

    @Column(name = "SAC_DECISAO_MOTIVO", columnDefinition = "text")
    private @Nullable String motivo;

    @Column(name = "SAC_DECISAO_CRITERIO", columnDefinition = "text")
    private @Nullable String criterio;

    @Column(name = "SAC_DECISAO_INSTANTE")
    private @Nullable Instant instante;

    @SuppressWarnings("NullAway.Init")
    protected DecisaoCadastroDados() {}

    public DecisaoCadastroDados(
        @Nullable Boolean aprovada,
        @Nullable String motivo,
        @Nullable String criterio,
        @Nullable Instant instante) {
      this.aprovada = aprovada;
      this.motivo = motivo;
      this.criterio = criterio;
      this.instante = instante;
    }

    public static DecisaoCadastroDados de(DecisaoCadastro d) {
      return new DecisaoCadastroDados(d.aprovada(), d.motivo(), d.criterio(), d.instante());
    }

    public DecisaoCadastro paraDominio() {
      return new DecisaoCadastro(
          Objects.requireNonNull(aprovada),
          Objects.requireNonNull(motivo),
          Objects.requireNonNull(criterio),
          Objects.requireNonNull(instante));
    }
  }
}
