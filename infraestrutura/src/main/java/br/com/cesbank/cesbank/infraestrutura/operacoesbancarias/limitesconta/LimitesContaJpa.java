package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.limitesconta;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.*;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.ContaBancariaJpa;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "LMC_LIMITES_CONTA")
public class LimitesContaJpa implements IAgregadoJpa<LimitesConta> {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "LMC_ID") private @Nullable Long identificador;
  @Version @Column(name = "LMC_VERSAO") private @Nullable Long versao;
  @NotNull @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "CBA_ID", nullable = false, unique = true)
  private ContaBancariaJpa conta;
  @NotNull @Column(name = "LMC_CLIENTE", columnDefinition = "text", nullable = false)
  private String cliente;
  @NotNull @Column(name = "LMC_DIARIO", precision = 17, scale = 2, nullable = false)
  private BigDecimal diario;
  @NotNull @Column(name = "LMC_POR_TRANSACAO", precision = 17, scale = 2, nullable = false)
  private BigDecimal porTransacao;
  @NotNull @Column(name = "LMC_NOTURNO", precision = 17, scale = 2, nullable = false)
  private BigDecimal noturno;
  @NotNull @Column(name = "LMC_SAQUE", precision = 17, scale = 2, nullable = false)
  private BigDecimal saque;
  @NotNull @Column(name = "LMC_MOEDA", length = 3, nullable = false)
  private String moeda;
  @ElementCollection
  @CollectionTable(name = "LMA_ALTERACAO_LIMITES", joinColumns = @JoinColumn(name = "LMC_ID"))
  @OrderColumn(name = "LMA_INDICE")
  private List<AlteracaoLimitesJpa> alteracoes = new ArrayList<>();

  @SuppressWarnings("NullAway.Init") protected LimitesContaJpa() {}

  static LimitesContaJpa de(LimitesConta agregado, ContaBancariaJpa conta) {
    var j = new LimitesContaJpa();
    j.identificador = agregado.getIdentificador().map(i -> Long.valueOf(i.toString())).orElse(null);
    j.conta = Objects.requireNonNull(conta);
    j.cliente = agregado.getCliente().identificador();
    var v = agregado.getValoresVigentes();
    j.diario = v.diario().valor(); j.porTransacao = v.porTransacao().valor();
    j.noturno = v.noturno().valor(); j.saque = v.saque().valor(); j.moeda = v.diario().moeda();
    j.alteracoes = agregado.getAlteracoes().stream().map(AlteracaoLimitesJpa::de).toList();
    return j;
  }

  LimitesConta paraDominio() {
    var idConta = Objects.requireNonNull(conta.getIdentificador()).toString();
    return new LimitesConta(
        Optional.ofNullable(identificador).map(i -> new LimitesContaIdentificador(i.toString())),
        new ContaBancariaIdentificador(idConta), new ClienteLimites(cliente),
        new ValoresLimites(new Dinheiro(diario, moeda), new Dinheiro(porTransacao, moeda),
            new Dinheiro(noturno, moeda), new Dinheiro(saque, moeda)),
        alteracoes.stream().map(a -> a.paraDominio(moeda)).toList());
  }
  public @Nullable Long getIdentificador() { return identificador; }
  public @Nullable Long getVersao() { return versao; }
  public void definirVersao(@Nullable Long versao) { this.versao = versao; }
}
