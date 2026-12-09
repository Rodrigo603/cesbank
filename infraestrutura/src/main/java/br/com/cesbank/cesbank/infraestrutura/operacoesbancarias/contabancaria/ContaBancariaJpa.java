package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(
    name = "CBA_CONTA_BANCARIA",
    uniqueConstraints =
        @UniqueConstraint(columnNames = {"CBA_INSTITUICAO", "CBA_AGENCIA", "CBA_NUMERO"}),
    indexes = @Index(columnList = "CBA_CLIENTE"))
public class ContaBancariaJpa implements IAgregadoJpa<ContaBancaria> {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "CBA_ID")
  private @Nullable Long identificador;

  @Version
  @Column(name = "CBA_VERSAO")
  private @Nullable Long versao;

  @NotNull
  @Column(name = "CBA_CLIENTE", columnDefinition = "text")
  private String cliente;

  @NotNull
  @Size(max = DadosBancarios.TAMANHO_INSTITUICAO)
  @Column(name = "CBA_INSTITUICAO")
  private String instituicao;

  @NotNull
  @Size(max = DadosBancarios.TAMANHO_AGENCIA)
  @Column(name = "CBA_AGENCIA")
  private String agencia;

  @NotNull
  @Size(max = DadosBancarios.TAMANHO_NUMERO)
  @Column(name = "CBA_NUMERO")
  private String numero;

  @NotNull
  @Enumerated(EnumType.STRING)
  @Column(name = "CBA_TIPO_CONTA", length = 4)
  private TipoConta tipoConta;

  @Column(name = "CBA_SUBTIPO")
  private @Nullable String subtipo;

  @ElementCollection
  @CollectionTable(
      name = "CTB_COTITULAR_BANCARIO",
      joinColumns = @JoinColumn(name = "CBA_ID"),
      uniqueConstraints = {
        @UniqueConstraint(columnNames = {"CBA_ID", "CTB_CLIENTE"}),
        @UniqueConstraint(columnNames = {"CBA_ID", "CTB_DOCUMENTO"})
      })
  @OrderColumn(name = "CTB_INDICE")
  private List<TitularContaDados> titulares = new ArrayList<>();

  @Embeddable
  public static class TitularContaDados {
    @NotNull
    @Column(name = "CTB_CLIENTE")
    private String cliente;

    @NotNull
    @Column(name = "CTB_NOME")
    private String nome;

    @NotNull
    @Column(name = "CTB_DOCUMENTO")
    private String documento;

    @SuppressWarnings("NullAway.Init")
    protected TitularContaDados() {}

    TitularContaDados(TitularConta t) {
      cliente = t.cliente();
      nome = t.titular().nome();
      documento = t.titular().documento();
    }

    TitularConta paraDominio() {
      return new TitularConta(cliente, new Titular(nome, documento));
    }
  }

  @NotNull
  @Size(max = Titular.TAMANHO_NOME)
  @Column(name = "CBA_TITULAR_NOME")
  private String titularNome;

  @NotNull
  @Size(max = Titular.TAMANHO_DOCUMENTO)
  @Column(name = "CBA_TITULAR_DOCUMENTO")
  private String titularDocumento;

  @Column(name = "CBA_ATIVA")
  private boolean ativa;

  @NotNull
  @Size(max = 3)
  @Column(name = "CBA_MOEDA", columnDefinition = "char(3)")
  private String moeda;

  @NotNull
  @Column(name = "CBA_SALDO", precision = 17, scale = 2)
  private BigDecimal saldo;

  @NotNull
  @Column(name = "CBA_BLOQUEADO", precision = 17, scale = 2)
  private BigDecimal bloqueado;

  @NotNull
  @Column(name = "CBA_LIMITE_DIARIO", precision = 17, scale = 2)
  private BigDecimal limiteDiario;

  @NotNull
  @Column(name = "CBA_LIMITE_POR_TRANSACAO", precision = 17, scale = 2)
  private BigDecimal limitePorTransacao;

  @NotNull
  @Column(name = "CBA_LIMITE_NOTURNO", precision = 17, scale = 2)
  private BigDecimal limiteNoturno;

  @Size(max = ContaBancaria.TAMANHO_REFERENCIA_ABERTURA)
  @Column(name = "CBA_REFERENCIA_ABERTURA", unique = true, updatable = false)
  private @Nullable String referenciaAbertura;

  @SuppressWarnings("NullAway.Init")
  protected ContaBancariaJpa() {}

  public static ContaBancariaJpa de(ContaBancaria c) {
    Objects.requireNonNull(c);
    var j = new ContaBancariaJpa();
    j.identificador = c.getIdentificador().map(i -> Long.valueOf(i.toString())).orElse(null);
    j.cliente = c.getCliente();
    j.subtipo = c.getSubtipo().name();
    j.titulares = new ArrayList<>(c.getTitulares().stream().map(TitularContaDados::new).toList());
    j.instituicao = c.getDadosBancarios().instituicao();
    j.agencia = c.getDadosBancarios().agencia();
    j.numero = c.getDadosBancarios().numero();
    j.tipoConta = c.getTipoConta();
    j.titularNome = c.getTitular().nome();
    j.titularDocumento = c.getTitular().documento();
    j.ativa = c.isAtiva();
    j.moeda = c.getSaldo().moeda();
    j.saldo = c.getSaldo().valor();
    j.bloqueado = c.getBloqueado().valor();
    j.limiteDiario = c.getLimites().diario().valor();
    j.limitePorTransacao = c.getLimites().porTransacao().valor();
    j.limiteNoturno = c.getLimites().noturno().valor();
    j.referenciaAbertura = c.getReferenciaAbertura().orElse(null);
    return j;
  }

  public ContaBancaria paraDominio() {
    return new ContaBancaria(
        Optional.ofNullable(identificador).map(i -> new ContaBancariaIdentificador(i.toString())),
        cliente,
        new DadosBancarios(instituicao, agencia, numero),
        tipoConta,
        new Titular(titularNome, titularDocumento),
        ativa,
        new Dinheiro(saldo, moeda),
        new Dinheiro(bloqueado, moeda),
        new LimitesTransferencia(
            new Dinheiro(limiteDiario, moeda),
            new Dinheiro(limitePorTransacao, moeda),
            new Dinheiro(limiteNoturno, moeda)),
        Optional.ofNullable(referenciaAbertura),
        subtipo == null ? SubtipoConta.INDIVIDUAL : SubtipoConta.valueOf(subtipo),
        titulares.isEmpty()
            ? List.of(new TitularConta(cliente, new Titular(titularNome, titularDocumento)))
            : titulares.stream()
                .map(TitularContaDados::paraDominio)
                .map(t ->
                    t.cliente().equals(cliente)
                        ? new TitularConta(cliente, new Titular(titularNome, titularDocumento))
                        : t)
                .toList());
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
