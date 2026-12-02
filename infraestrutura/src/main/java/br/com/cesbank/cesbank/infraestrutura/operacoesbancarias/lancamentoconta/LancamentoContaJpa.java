package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.ContaBancariaJpa;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(
    name = "LAN_LANCAMENTO_CONTA",
    indexes = {
      @Index(columnList = "CBA_ID, LAN_INSTANTE"),
      @Index(columnList = "CBA_ID, LAN_NATUREZA, LAN_REFERENCIA")
    })
public class LancamentoContaJpa implements IAgregadoJpa<LancamentoConta> {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "LAN_ID")
  private @Nullable Long identificador;

  @NotNull
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "CBA_ID", updatable = false)
  private ContaBancariaJpa conta;

  @NotNull
  @Enumerated(EnumType.STRING)
  @Column(name = "LAN_NATUREZA", length = 7, updatable = false)
  private NaturezaLancamento natureza;

  @NotNull
  @Enumerated(EnumType.STRING)
  @Column(name = "LAN_TIPO", length = 40, updatable = false)
  private TipoLancamento tipo;

  @NotNull
  @Column(name = "LAN_VALOR", precision = 17, scale = 2, updatable = false)
  private BigDecimal valor;

  @NotNull
  @Size(max = 3)
  @Column(name = "LAN_MOEDA", columnDefinition = "char(3)", updatable = false)
  private String moeda;

  @NotNull
  @Column(name = "LAN_INSTANTE", updatable = false)
  private Instant instante;

  @NotNull
  @Size(max = LancamentoConta.TAMANHO_REFERENCIA)
  @Column(name = "LAN_REFERENCIA", updatable = false)
  private String referencia;

  @NotNull
  @Size(max = LancamentoConta.TAMANHO_DESCRICAO)
  @Column(name = "LAN_DESCRICAO", updatable = false)
  private String descricao;

  @SuppressWarnings("NullAway.Init")
  protected LancamentoContaJpa() {}

  public static LancamentoContaJpa de(LancamentoConta l, ContaBancariaJpa conta) {
    Objects.requireNonNull(l);
    var j = new LancamentoContaJpa();
    j.identificador = l.getIdentificador().map(i -> Long.valueOf(i.toString())).orElse(null);
    j.conta = Objects.requireNonNull(conta);
    j.natureza = l.getNatureza();
    j.tipo = l.getTipo();
    j.valor = l.getValor().valor();
    j.moeda = l.getValor().moeda();
    j.instante = l.getInstante();
    j.referencia = l.getReferencia();
    j.descricao = l.getDescricao();
    return j;
  }

  public LancamentoConta paraDominio() {
    return new LancamentoConta(
        Optional.ofNullable(identificador).map(i -> new LancamentoContaIdentificador(i.toString())),
        new ContaBancariaIdentificador(Objects.requireNonNull(conta.getIdentificador()).toString()),
        natureza,
        tipo,
        new Dinheiro(valor, moeda),
        instante,
        referencia,
        descricao);
  }
}
