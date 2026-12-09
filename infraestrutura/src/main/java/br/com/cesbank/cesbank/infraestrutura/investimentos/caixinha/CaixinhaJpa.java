package br.com.cesbank.cesbank.infraestrutura.investimentos.caixinha;

import br.com.cesbank.cesbank.dominio.investimentos.caixinha.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.ContaBancariaJpa;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "CXN_CAIXINHA", indexes = @Index(columnList = "CXN_CLIENTE, CXN_ENCERRADA"))
public class CaixinhaJpa implements IAgregadoJpa<Caixinha> {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "CXN_ID")
  private @Nullable Long identificador;

  @Version
  @Column(name = "CXN_VERSAO")
  private @Nullable Long versao;

  @NotNull
  @Column(name = "CXN_CLIENTE", columnDefinition = "text", updatable = false)
  private String cliente;

  @NotNull
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "CBA_ID", updatable = false)
  private ContaBancariaJpa conta;

  @NotNull
  @Column(name = "CXN_NOME", length = 40)
  private String nome;

  @Column(name = "CXN_META", precision = 17, scale = 2)
  private @Nullable BigDecimal meta;

  @NotNull
  @Column(name = "CXN_CRIADA_EM", updatable = false)
  private LocalDate criadaEm;

  @NotNull
  @Column(name = "CXN_SALDO", precision = 34, scale = 16)
  private BigDecimal saldo;

  @NotNull
  @Column(name = "CXN_RENDIMENTO", precision = 34, scale = 16)
  private BigDecimal rendimento;

  @NotNull
  @Column(name = "CXN_APURADO_ATE")
  private LocalDate apuradoAte;

  @Column(name = "CXN_ENCERRADA")
  private boolean encerrada;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "CXM_MOVIMENTO_CAIXINHA", joinColumns = @JoinColumn(name = "CXN_ID"))
  @OrderColumn(name = "CXM_INDICE")
  private List<MovimentoCaixinhaJpa> movimentos = new ArrayList<>();

  @SuppressWarnings("NullAway.Init")
  protected CaixinhaJpa() {}

  public static CaixinhaJpa de(Caixinha c, ContaBancariaJpa conta) {
    Objects.requireNonNull(c);
    var j = new CaixinhaJpa();
    j.identificador = c.getIdentificador().map(i -> Long.valueOf(i.toString())).orElse(null);
    j.cliente = c.getCliente();
    j.conta = Objects.requireNonNull(conta);
    j.nome = c.getNome();
    j.meta = c.getMeta().map(Dinheiro::valor).orElse(null);
    j.criadaEm = c.getCriadaEm();
    j.saldo = c.getSaldoExato();
    j.rendimento = c.getRendimentoExato();
    j.apuradoAte = c.getApuradoAte();
    j.encerrada = c.isEncerrada();
    j.movimentos = new ArrayList<>(c.getMovimentos().stream().map(MovimentoCaixinhaJpa::de).toList());
    return j;
  }

  public Caixinha paraDominio() {
    return new Caixinha(
        Optional.ofNullable(identificador).map(i -> new CaixinhaIdentificador(i.toString())),
        cliente,
        new ContaBancariaIdentificador(Objects.requireNonNull(conta.getIdentificador()).toString()),
        nome,
        Optional.ofNullable(meta).map(m -> new Dinheiro(m, Dinheiro.REAL)),
        criadaEm,
        saldo,
        rendimento,
        apuradoAte,
        encerrada,
        movimentos.stream().map(MovimentoCaixinhaJpa::paraDominio).toList());
  }

  public @Nullable Long getVersao() {
    return versao;
  }

  public void definirVersao(@Nullable Long versao) {
    this.versao = versao;
  }
}
