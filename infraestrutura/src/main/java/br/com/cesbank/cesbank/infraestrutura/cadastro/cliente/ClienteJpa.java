package br.com.cesbank.cesbank.infraestrutura.cadastro.cliente;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "CLI_CLIENTE")
public class ClienteJpa implements IAgregadoJpa<Cliente> {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "CLI_ID")
  private @Nullable Long identificador;

  @Version
  @Column(name = "CLI_VERSAO")
  private @Nullable Long versao;

  @NotNull
  @Size(max = 11)
  @Column(unique = true, name = "CLI_CPF")
  private String cpf;

  @NotNull
  @Size(max = 70)
  @Column(name = "CLI_NOMECIVIL")
  private String nomeCivil;

  @Size(max = 70)
  @Column(name = "CLI_NOMESOCIAL")
  private @Nullable String nomeSocial;

  @NotNull
  @Column(name = "CLI_NASCIMENTO")
  private LocalDate nascimento;

  @NotNull
  @Column(name = "CLI_DATACADASTRO")
  private LocalDate dataCadastro;

  @Embedded private EnderecoDados endereco;

  @ElementCollection
  @CollectionTable(name = "CLC_CONTATO", joinColumns = @JoinColumn(name = "CLI_ID"))
  @OrderColumn(name = "CLC_INDICE")
  private List<ContatoDados> contatos;

  @Embedded private QualificacaoClienteDados qualificacao;

  @SuppressWarnings("NullAway.Init")
  protected ClienteJpa() {}

  public ClienteJpa(
      @Nullable Long identificador,
      String cpf,
      String nomeCivil,
      @Nullable String nomeSocial,
      LocalDate nascimento,
      LocalDate dataCadastro,
      EnderecoDados endereco,
      List<ContatoDados> contatos,
      QualificacaoClienteDados qualificacao) {
    this.identificador = identificador;
    this.cpf = cpf;
    this.nomeCivil = nomeCivil;
    this.nomeSocial = nomeSocial;
    this.nascimento = nascimento;
    this.dataCadastro = dataCadastro;
    this.endereco = endereco;
    this.contatos = new ArrayList<>(contatos);
    this.qualificacao = qualificacao;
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

  public static ClienteJpa de(Cliente c) {
    return new ClienteJpa(
        c.getIdentificador().map(x -> Long.valueOf(x.toString())).orElse(null),
        c.getCpf().toString(),
        c.getNomeCivil(),
        c.getNomeSocial().orElse(null),
        c.getNascimento(),
        c.getDataCadastro(),
        EnderecoDados.de(c.getEndereco()),
        c.getContatos().stream().map(ContatoDados::de).toList(),
        QualificacaoClienteDados.de(c.getQualificacao()));
  }

  public Cliente paraDominio() {
    return new Cliente(
        Optional.of(new ClienteIdentificador(Objects.requireNonNull(identificador).toString())),
        new Cpf(cpf),
        nomeCivil,
        Optional.ofNullable(nomeSocial),
        nascimento,
        dataCadastro,
        endereco.paraDominio(),
        contatos.stream().map(ContatoDados::paraDominio).toList(),
        qualificacao.paraDominio());
  }

  @Embeddable
  public static class EnderecoDados {
    @NotNull
    @Column(name = "CLI_ENDERECO_LOGRADOURO", columnDefinition = "text")
    private String logradouro;

    @NotNull
    @Column(name = "CLI_ENDERECO_BAIRRO", columnDefinition = "text")
    private String bairro;

    @NotNull
    @Column(name = "CLI_ENDERECO_MUNICIPIO", columnDefinition = "text")
    private String municipio;

    @NotNull
    @Size(max = 2)
    @Column(name = "CLI_ENDERECO_UF")
    private String uf;

    @NotNull
    @Size(max = 8)
    @Column(name = "CLI_ENDERECO_CEP")
    private String cep;

    @NotNull
    @Size(max = 7)
    @Column(name = "CLI_ENDERECO_CODIGOIBGE")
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
    @Column(name = "CLC_CATEGORIA", columnDefinition = "text")
    private String categoria;

    @NotNull
    @Column(name = "CLC_TIPO", columnDefinition = "text")
    private String tipo;

    @NotNull
    @Column(name = "CLC_DDD", columnDefinition = "text")
    private String ddd;

    @NotNull
    @Column(name = "CLC_VALOR", columnDefinition = "text")
    private String valor;

    @NotNull
    @Column(name = "CLC_PRINCIPAL")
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
    @Column(name = "CLI_QUALIFICACAO_RENDA_VALOR", precision = 17, scale = 2)
    private BigDecimal valor;

    @NotNull
    @Column(name = "CLI_QUALIFICACAO_RENDA_PERIODICIDADE", columnDefinition = "text")
    private String periodicidade;

    @NotNull
    @Column(name = "CLI_QUALIFICACAO_RENDA_REFERENCIA")
    private LocalDate referencia;

    @Column(name = "CLI_QUALIFICACAO_RENDA_DESCRICAO", columnDefinition = "text")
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
    @Column(name = "CLI_QUALIFICACAO_OCUPACAO", columnDefinition = "text")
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
}
